package com.fernandocorreia.loci.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.byteArrayPreferencesKey
import androidx.datastore.preferences.core.edit
import java.io.IOException
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.flow.first
import kotlinx.serialization.Serializable
import kotlinx.serialization.SerializationException
import kotlinx.serialization.json.Json

/** A new field needs a default: a session stored by an older build must still open. */
@Serializable
public data class StoredSession(
    val accessToken: String,
    val refreshToken: String,
    val userId: String,
    val username: String,
) {
    /** Never the tokens: this ends up in logs and crash reports. */
    override fun toString(): String = "StoredSession(userId=$userId)"
}

/** The signed-in session, sealed with a [TokenCipher]. */
public interface SessionStore {
    /**
     * Null when signed out. Throws [IOException] when the stored data cannot be opened right now, and leaves it in
     * place. Data whose key is gone for good reads as signed out.
     */
    public suspend fun read(): StoredSession?

    /** Stores [session] over whatever is there, readable or not; null clears it. */
    public suspend fun replace(session: StoredSession?)

    /**
     * Changes the stored session, with no other change in between, and gives what is now stored. Throws [IOException],
     * and changes nothing, when it cannot be opened right now.
     */
    public suspend fun update(change: (StoredSession?) -> StoredSession?): StoredSession?
}

internal class DataStoreSessionStore(private val dataStore: DataStore<Preferences>, private val cipher: TokenCipher) :
    SessionStore {
    override suspend fun read(): StoredSession? = dataStore.data.first()[KEY]?.let(::open)

    override suspend fun replace(session: StoredSession?) {
        dataStore.edit { it.store(session) }
    }

    override suspend fun update(change: (StoredSession?) -> StoredSession?): StoredSession? {
        var stored: StoredSession? = null
        dataStore.edit { preferences ->
            val current = preferences[KEY]?.let(::open)
            val next = change(current)
            stored = next
            if (next != current) preferences.store(next)
        }
        return stored
    }

    private fun MutablePreferences.store(session: StoredSession?) {
        if (session == null) remove(KEY) else set(KEY, seal(session))
    }

    private fun seal(session: StoredSession): ByteArray = attempt {
        cipher.encrypt(Json.encodeToString(session).encodeToByteArray())
    }

    private fun open(sealed: ByteArray): StoredSession? =
        try {
            Json.decodeFromString<StoredSession>(attempt { cipher.decrypt(sealed) }.decodeToString())
        } catch (expected: SealedDataLostException) {
            null
        } catch (expected: SerializationException) {
            null
        }

    /** The Keystore throws many kinds of exception, some of them unchecked: all of them mean "not right now". */
    private fun attempt(step: () -> ByteArray): ByteArray =
        try {
            step()
        } catch (e: SealedDataLostException) {
            throw e
        } catch (e: CancellationException) {
            throw e
        } catch (@Suppress("TooGenericExceptionCaught") e: Exception) {
            throw IOException("The session cannot be opened right now", e)
        }

    private companion object {
        val KEY = byteArrayPreferencesKey("session")
    }
}
