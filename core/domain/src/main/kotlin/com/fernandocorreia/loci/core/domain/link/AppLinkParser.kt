package com.fernandocorreia.loci.core.domain.link

internal object AppLinkParser {
    private val YEARS = 2024..2100
    private val FOUR_DIGITS = Regex("[0-9]{4}")

    fun parse(uri: LinkUri): AppLink? {
        val segments = segments(uri)
        val route = segments.firstOrNull()?.lowercase()
        val rest = segments.drop(1)
        return when (rest.size) {
            0 -> page(route, uri)
            1 -> pageOf(route, rest.single(), uri)
            2 -> pageUnder("$route/${rest.first().lowercase()}", rest.last())
            else -> null
        }
    }

    /** In `loci://lists/abc` the host is the route. */
    private fun segments(uri: LinkUri): List<String> =
        when {
            uri.scheme == "loci" -> listOf(uri.host) + uri.segments
            uri.scheme != "https" -> emptyList()
            uri.host in LinkHosts.WEB -> uri.segments
            uri.host in LinkHosts.API && uri.segments.firstOrNull()?.lowercase() == "share" -> uri.segments
            else -> emptyList()
        }

    private fun page(route: String?, uri: LinkUri): AppLink? =
        when (route) {
            "recents" -> AppLink.Recents
            "contribute" -> AppLink.Contribute
            "friends" -> friends(uri.value("tab"))
            "achievements" -> AppLink.Achievements
            // A cheer on a city or a trip opens it, and Your progress is the nearest page here.
            "profile" -> AppLink.Progress
            else -> if (uri.scheme == "loci") appOnly(route, uri) else null
        }

    /** The web has no such pages. */
    private fun appOnly(route: String?, uri: LinkUri): AppLink? =
        when (route) {
            "plan" -> AppLink.Plan(uri.value("q").orEmpty().trim())
            "nearby" -> AppLink.Nearby
            else -> null
        }

    private fun friends(tab: String?): AppLink =
        when (tab) {
            "leaderboard" -> AppLink.Leaderboard
            "progress" -> AppLink.Progress
            "requests" -> AppLink.FollowRequests
            else -> AppLink.Friends
        }

    private fun pageOf(route: String?, id: String, uri: LinkUri): AppLink? =
        when (route) {
            "lists" -> AppLink.PlaceList(id)
            "packs" -> AppLink.Pack(id)
            "trips" -> trip(id, uri)
            "t" -> AppLink.SharedTrip(id)
            "invite" -> AppLink.Invite(id)
            "j" -> AppLink.TripInvite(id)
            "u" -> AppLink.User(id)
            "r" -> AppLink.SharedRecap(id)
            "share" -> AppLink.Shared(id)
            "auth" -> auth(id, uri.value("token")?.trim().orEmpty())
            else -> null
        }

    private fun pageUnder(route: String, id: String): AppLink? =
        when (route) {
            "friends/trips" -> AppLink.FriendTrip(id)
            "recap/trip" -> AppLink.TripRecap(id)
            "recap/year" -> id.takeIf(FOUR_DIGITS::matches)?.toInt()?.takeIf { it in YEARS }?.let(AppLink::YearRecap)
            else -> null
        }

    private fun trip(id: String, uri: LinkUri) =
        AppLink.Trip(
            id,
            swapStopId = uri.value("swap"),
            showsOverview = uri.value("view") == "overview",
            fix = FixLinkReason.entries.firstOrNull { it.value == uri.value("fix") },
        )

    private fun auth(page: String, token: String): AppLink? =
        when (page.lowercase().takeIf { token.isNotEmpty() }) {
            "reset-password" -> AppLink.ResetPassword(token)
            "confirm-email-change" -> AppLink.ConfirmEmail(token)
            else -> null
        }
}
