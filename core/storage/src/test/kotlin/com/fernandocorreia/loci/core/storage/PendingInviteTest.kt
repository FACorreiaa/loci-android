package com.fernandocorreia.loci.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import java.io.File
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneOffset
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.io.TempDir

/** iOS: `PendingInviteTests`. */
class PendingInviteTest {
    @TempDir lateinit var folder: File
    private val then = Instant.ofEpochSecond(1_800_000_000)

    @Test
    fun keepsTheCodeUntilCleared() = runTest {
        val invite = invite(dataStore())
        invite.remember("Ab-_12cd34EF")
        assertEquals("Ab-_12cd34EF", invite.code())
        invite.clear()
        assertNull(invite.code())
    }

    @Test
    fun goesStaleAfterThirtyDays() = runTest {
        val dataStore = dataStore()
        invite(dataStore).remember("Ab-_12cd34EF")
        assertEquals("Ab-_12cd34EF", invite(dataStore, days = 29).code())
        assertNull(invite(dataStore, days = 31).code())
        assertNull(invite(dataStore).code(), "a stale code is removed")
    }

    @Test
    fun ignoresEmptyAndOversizedCodes() = runTest {
        val invite = invite(dataStore())
        invite.remember("")
        invite.remember("x".repeat(PendingInvite.MAX_LENGTH + 1))
        assertNull(invite.code())
    }

    @Test
    fun aBrokenDiskNeverStopsASignUp() = runTest {
        val invite = invite(BrokenDisk)
        invite.remember("Ab-_12cd34EF")
        assertNull(invite.code())
        invite.clear()
    }

    private fun invite(dataStore: DataStore<Preferences>, days: Long = 0) =
        DataStorePendingInvite(dataStore, Clock.fixed(then + Duration.ofDays(days), ZoneOffset.UTC))

    private fun TestScope.dataStore() =
        PreferenceDataStoreFactory.create(scope = backgroundScope) { File(folder, "invite.preferences_pb") }

    private object BrokenDisk : DataStore<Preferences> {
        override val data: Flow<Preferences> = flow { throw IOException("no disk") }

        override suspend fun updateData(transform: suspend (t: Preferences) -> Preferences): Preferences =
            throw IOException("no disk")
    }
}
