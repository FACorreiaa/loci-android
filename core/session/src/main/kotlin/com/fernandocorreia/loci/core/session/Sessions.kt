package com.fernandocorreia.loci.core.session

import com.fernandocorreia.loci.core.storage.StoredSession
import kotlinx.coroutines.flow.StateFlow

/** Which root the app shows. */
public sealed interface SessionPhase {
    /** The stored session is being read. */
    public data object Launching : SessionPhase

    public data object SignedOut : SessionPhase

    /** [isNewUser] only straight after the account was made, for the first-run setup. */
    public data class SignedIn(val userId: String, val username: String, val isNewUser: Boolean = false) : SessionPhase
}

/** The one session of this phone. */
public interface Sessions {
    public val phase: StateFlow<SessionPhase>

    /** Reads the stored session. The app opens on it at once; the first call finds out whether it still holds. */
    public suspend fun start()

    /** Keeps a session the server just gave. False when this phone could not store it. */
    public suspend fun signedIn(session: StoredSession, isNewUser: Boolean): Boolean

    /** The person changed their username. Nothing happens without a session. */
    public suspend fun renamed(username: String)

    /** The person signs out. A server that does not answer holds it up for seconds at most. */
    public suspend fun signOut()
}
