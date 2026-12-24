package com.fernandocorreia.loci.core.network

/** Where [AuthorizedClient] gets its access tokens. */
public interface TokenSource {
    /** A token that is good now, refreshed first if it had expired. Null when signed out or when that failed. */
    public suspend fun accessToken(): String?

    /** A token to use instead of [rejected], which the server just refused. Null when there is none. */
    public suspend fun replacementFor(rejected: String): String?
}
