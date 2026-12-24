package com.fernandocorreia.loci.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import java.io.File
import java.io.IOException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

class SessionStoreTest {
    @TempDir lateinit var folder: File
    private val cipher = FakeCipher()
    private val file by lazy { File(folder, "session.preferences_pb") }
    private val session = StoredSession("access-token", "refresh-token", "u1", "ana")

    @Test
    fun keepsTheSessionSealed() = runTest {
        val store = store(backgroundScope)
        assertNull(store.read())
        store.replace(session)
        assertEquals(session, store.read())
        assertFalse(file.readText(Charsets.ISO_8859_1).contains("access-token"), "the file must not hold the token")
        store.replace(null)
        assertNull(store.read())
    }

    @Test
    fun updateSeesTheStoredSessionAndCanLeaveItAlone() = runTest {
        val store = store(backgroundScope)
        store.replace(session)
        assertEquals("new", store.update { it?.copy(accessToken = "new") }?.accessToken)
        assertEquals("new", store.update { it }?.accessToken)
        assertNull(store.update { null })
        assertNull(store.read())
    }

    @Test
    fun aLostKeyReadsAsSignedOutAndCanBeWrittenOver() = runTest {
        val store = store(backgroundScope)
        store.replace(session)
        cipher.failure = SealedDataLostException()
        assertNull(store.read())
        cipher.failure = null
        store.replace(session.copy(userId = "u2"))
        assertEquals("u2", store.read()?.userId)
    }

    @Test
    fun aKeystoreThatFailsNowKeepsTheData() = runTest {
        val store = store(backgroundScope)
        store.replace(session)
        cipher.failure = IllegalStateException("busy")
        assertCannotOpen { store.read() }
        assertCannotOpen { store.update { null } }
        cipher.failure = null
        assertEquals(session, store.read())
    }

    @Test
    fun aDamagedFileReadsAsSignedOut() = runTest {
        file.writeText("not preferences")
        assertNull(store(backgroundScope).read())
    }

    @Test
    fun neverPrintsTheTokens() {
        assertFalse(session.toString().contains("token"))
    }

    /** Not `assertThrows` with `runBlocking`: that stops the thread the store needs to answer. */
    private suspend fun assertCannotOpen(step: suspend () -> Unit) {
        val thrown =
            try {
                step()
                null
            } catch (expected: IOException) {
                expected
            }
        assertNotNull(thrown)
    }

    private fun store(scope: CoroutineScope): SessionStore = DataStoreSessionStore(dataStore(scope), cipher)

    private fun dataStore(scope: CoroutineScope): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(ReplaceFileCorruptionHandler { emptyPreferences() }, scope = scope) { file }

    /** Flips every bit, and fails when told to. */
    private class FakeCipher : TokenCipher {
        var failure: Exception? = null

        override fun encrypt(plain: ByteArray): ByteArray = plain.map { (it.toInt() xor 0x7F).toByte() }.toByteArray()

        override fun decrypt(sealed: ByteArray): ByteArray = failure?.let { throw it } ?: encrypt(sealed)
    }
}
