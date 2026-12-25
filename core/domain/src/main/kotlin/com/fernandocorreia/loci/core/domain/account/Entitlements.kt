package com.fernandocorreia.loci.core.domain.account

/** The account's plan and its counters, to show. It gates nothing. A limit below zero means there is none. */
public data class Entitlements(
    val plan: String,
    val listsUsed: Int,
    val listsLimit: Int,
    val placesSaved: Int,
    val placesLimit: Int,
) {
    val isPro: Boolean
        get() = plan.lowercase() in PRO_PLANS

    /** Null when there is no limit; never below zero. */
    val listsRemaining: Int?
        get() = remaining(listsUsed, listsLimit)

    val placesRemaining: Int?
        get() = remaining(placesSaved, placesLimit)

    private fun remaining(used: Int, limit: Int): Int? = if (limit < 0) null else (limit - used).coerceAtLeast(0)

    private companion object {
        val PRO_PLANS = setOf("premium_monthly", "premium_annual", "premium", "pro", "paid", "explorer")
    }
}
