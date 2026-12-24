package com.fernandocorreia.loci.core.storage

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import java.io.IOException
import java.time.Clock
import java.time.Duration
import java.time.Instant
import kotlinx.coroutines.flow.first

/**
 * The code of an invite link opened on this phone, kept until the next sign-up sends it, so the server can record who
 * invited the new account. The link usually arrives signed out, and sign-up can come days later.
 *
 * It belongs to the phone, not to an account: it outlives a session on purpose. Losing one is never worth an error, so
 * nothing here throws when the disk fails.
 */
public interface PendingInvite {
    public suspend fun remember(code: String)

    /** Null when there is none, or it is over 30 days old. */
    public suspend fun code(): String?

    /** After any sign-in or sign-up, whether or not it used the code. */
    public suspend fun clear()

    public companion object {
        public const val MAX_LENGTH: Int = 64
    }
}

internal class DataStorePendingInvite(private val dataStore: DataStore<Preferences>, private val clock: Clock) :
    PendingInvite {
    override suspend fun remember(code: String) {
        if (code.isEmpty() || code.length > PendingInvite.MAX_LENGTH) return
        bestEffort {
            dataStore.edit {
                it[CODE] = code
                it[SAVED_AT] = clock.millis()
            }
        }
    }

    override suspend fun code(): String? = bestEffort {
        val stored = dataStore.data.first()
        val savedAt = Instant.ofEpochMilli(stored[SAVED_AT] ?: 0)
        if (Duration.between(savedAt, clock.instant()) > LIFETIME) {
            clear()
            null
        } else {
            stored[CODE]
        }
    }

    override suspend fun clear() {
        bestEffort { dataStore.edit { it.clear() } }
    }

    private suspend fun <T> bestEffort(step: suspend () -> T): T? =
        try {
            step()
        } catch (expected: IOException) {
            null
        }

    private companion object {
        val LIFETIME: Duration = Duration.ofDays(30)
        val CODE = stringPreferencesKey("code")
        val SAVED_AT = longPreferencesKey("savedAt")
    }
}
