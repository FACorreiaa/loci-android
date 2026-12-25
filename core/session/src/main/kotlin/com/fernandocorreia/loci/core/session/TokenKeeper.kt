package com.fernandocorreia.loci.core.session

import com.fernandocorreia.loci.core.domain.ApplicationScope
import com.fernandocorreia.loci.core.domain.JwtInspector
import com.fernandocorreia.loci.core.network.TokenSource
import com.fernandocorreia.loci.core.storage.SessionStore
import com.fernandocorreia.loci.core.storage.StoredSession
import java.io.IOException
import java.time.Clock
import java.time.Duration
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/**
 * The only source of access tokens. Refreshing rotates the refresh token, so one refresh runs at a time and everyone
 * who needs it waits for that one. It runs in the application scope: a screen that closes must not cancel a refresh the
 * server has already carried out.
 */
// AccountStateNeedsCleaner: what it holds is the refresh under way, which checks whose session it is before it stores.
@Suppress("AccountStateNeedsCleaner")
@Singleton
internal class TokenKeeper
@Inject
constructor(
    private val store: SessionStore,
    private val server: SessionServer,
    private val clock: Clock,
    @ApplicationScope private val scope: CoroutineScope,
) : TokenSource {
    private val lock = Mutex()
    private var running: Deferred<String?>? = null
    private val ended = Channel<StoredSession>(Channel.UNLIMITED)

    /** Sessions whose refresh token the server refused. For [SessionManager] alone. */
    val rejected: Flow<StoredSession> = ended.receiveAsFlow()

    override suspend fun accessToken(): String? {
        val token = stored()?.accessToken
        return if (token != null && isExpired(token)) replacementFor(token) else token
    }

    override suspend fun replacementFor(rejected: String): String? =
        lock
            .withLock {
                running?.takeIf { it.isActive } ?: scope.async { refresh(rejected) }.also { running = it }
            }
            .await()

    /**
     * Runs [call] with a good access token and the refresh token that belongs to it. No refresh starts until it is
     * done: that would replace the refresh token the server is about to look for. Null without a session or a good
     * token.
     */
    suspend fun <T> hold(call: suspend (StoredSession) -> T): T? {
        accessToken() ?: return null
        return lock.withLock {
            running?.join()
            stored()?.let { call(it) }
        }
    }

    private suspend fun refresh(rejected: String): String? {
        val session = stored()
        // Another call may have replaced the refused token while this one was on its way.
        val isReplaced = session != null && session.accessToken != rejected && !isExpired(session.accessToken)
        return if (session == null || isReplaced) session?.accessToken else refresh(session)
    }

    private suspend fun refresh(session: StoredSession): String? {
        val result =
            if (session.refreshToken.isEmpty()) TokenRefreshResult.Rejected else server.refresh(session.refreshToken)
        return when (result) {
            is TokenRefreshResult.Refreshed -> keep(session, result)
            TokenRefreshResult.Rejected -> {
                ended.send(session)
                null
            }
            TokenRefreshResult.Unavailable -> null
        }
    }

    /** Stores the new tokens, unless the session they belong to ended or was replaced meanwhile. */
    private suspend fun keep(refreshed: StoredSession, result: TokenRefreshResult.Refreshed): String? {
        val kept =
            try {
                store.update { current ->
                    if (current?.refreshToken != refreshed.refreshToken) current
                    else
                        current.copy(
                            accessToken = result.accessToken,
                            refreshToken = result.refreshToken.ifEmpty { current.refreshToken },
                        )
                }
            } catch (expected: IOException) {
                null
            }
        return kept?.accessToken?.takeIf { it == result.accessToken }
    }

    private suspend fun stored(): StoredSession? =
        try {
            store.read()
        } catch (expected: IOException) {
            null
        }

    private fun isExpired(token: String): Boolean {
        val expiry = JwtInspector.expiresAt(token) ?: return false
        return !expiry.minus(EARLY).isAfter(clock.instant())
    }

    private companion object {
        /** So that a request does not leave with a token that dies on the way. */
        val EARLY: Duration = Duration.ofSeconds(30)
    }
}
