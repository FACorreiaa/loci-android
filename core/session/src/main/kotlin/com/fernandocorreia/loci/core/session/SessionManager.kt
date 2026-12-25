package com.fernandocorreia.loci.core.session

import com.fernandocorreia.loci.core.domain.ApplicationScope
import com.fernandocorreia.loci.core.domain.SessionEndCleaner
import com.fernandocorreia.loci.core.storage.SessionStore
import com.fernandocorreia.loci.core.storage.StoredSession
import java.io.IOException
import javax.inject.Inject
import javax.inject.Provider
import javax.inject.Singleton
import kotlin.coroutines.cancellation.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Owns the phase the app shows. Every change runs under one lock in the application scope, so a session ends once, and
 * a screen that closes on the way leaves nothing half done.
 */
// AccountStateNeedsCleaner: this is the session itself, and it runs the cleaners.
@Suppress("AccountStateNeedsCleaner")
@Singleton
internal class SessionManager
@Inject
constructor(
    private val store: SessionStore,
    private val tokens: TokenKeeper,
    private val server: SessionServer,
    // A Provider: cleaners call the API, whose client asks the token keeper, so they cannot exist before this does.
    private val cleaners: Provider<Set<@JvmSuppressWildcards SessionEndCleaner>>,
    @ApplicationScope private val scope: CoroutineScope,
) : Sessions {
    private val lock = Mutex()
    private val current = MutableStateFlow<SessionPhase>(SessionPhase.Launching)

    override val phase: StateFlow<SessionPhase> = current.asStateFlow()

    init {
        scope.launch(start = CoroutineStart.UNDISPATCHED) { tokens.rejected.collect { end(it) } }
    }

    override suspend fun start(): Unit = change {
        if (current.value == SessionPhase.Launching) {
            val session = stored()
            current.value =
                if (session == null) SessionPhase.SignedOut()
                else SessionPhase.SignedIn(session.userId, session.username)
        }
    }

    override suspend fun signedIn(session: StoredSession, isNewUser: Boolean): Boolean = change {
        val kept =
            try {
                store.replace(session)
                true
            } catch (expected: IOException) {
                false
            }
        if (kept) current.value = SessionPhase.SignedIn(session.userId, session.username, isNewUser)
        kept
    }

    override suspend fun renamed(username: String): Unit = change {
        val session = current.value
        if (session is SessionPhase.SignedIn) {
            // If it cannot be stored now, the next launch shows the old name until the next sign-in.
            bestEffort { store.update { it?.copy(username = username) } }
            current.value = session.copy(username = username)
        }
    }

    override suspend fun signOut(reason: SignOutReason?): Unit = change {
        if (current.value is SessionPhase.SignedIn) {
            val hasAccount = reason != SignOutReason.AccountDeleted
            if (hasAccount) withTimeoutOrNull(SERVER_STEP_MS) { eachCleaner { it.beforeLogout() } }
            eachCleaner { it.clean() }
            if (hasAccount) withTimeoutOrNull(SERVER_STEP_MS) { bestEffort { logout() } }
            forget(reason)
        }
    }

    /** The server refused [rejected]'s refresh token. Nothing to do if that session is already gone. */
    private suspend fun end(rejected: StoredSession) = change {
        if (stored()?.refreshToken == rejected.refreshToken) forget()
    }

    private suspend fun logout() {
        // The access token first: getting a good one can replace the refresh token.
        val access = tokens.accessToken() ?: return
        val refresh = stored()?.refreshToken ?: return
        server.logout(access, refresh)
    }

    /** Clears after the phase too, for what a screen wrote while it was still showing. */
    private suspend fun forget(reason: SignOutReason? = null) {
        bestEffort { store.replace(null) }
        current.value = SessionPhase.SignedOut(reason)
        eachCleaner { it.clean() }
    }

    private suspend fun stored(): StoredSession? =
        try {
            store.read()
        } catch (expected: IOException) {
            null
        }

    private suspend fun <T> change(block: suspend () -> T): T = scope.async { lock.withLock { block() } }.await()

    private suspend fun eachCleaner(step: suspend (SessionEndCleaner) -> Unit) {
        cleaners.get().forEach { bestEffort { step(it) } }
    }

    private companion object {
        const val SERVER_STEP_MS = 3_000L
    }
}

/** One step that fails must not keep the rest of a sign-out from running. */
private suspend fun bestEffort(step: suspend () -> Unit) {
    try {
        step()
    } catch (e: CancellationException) {
        throw e
    } catch (@Suppress("TooGenericExceptionCaught") expected: Exception) {
        // The next step still has to run.
    }
}
