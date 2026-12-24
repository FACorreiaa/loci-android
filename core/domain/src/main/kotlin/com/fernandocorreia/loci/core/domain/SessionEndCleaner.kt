package com.fernandocorreia.loci.core.domain

/**
 * Implemented by whatever keeps something of the account: stores, controllers, notifications. Bind it into the set of
 * cleaners, and nothing of an account survives it, however its session ends.
 */
public interface SessionEndCleaner {
    /** Only when the person signs out: a call that still needs the session, such as forgetting the push token. */
    public suspend fun beforeLogout() {
        // Most have nothing to tell the server.
    }

    /** Forget the account. It runs twice when the person signs out, so it must be safe to repeat. */
    public suspend fun clean()
}
