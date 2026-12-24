package com.fernandocorreia.loci.core.domain.link

public enum class AppTab {
    Discover,
    Calendar,
    Assistant,
    Saved,
    Profile,
}

/** Why a trip brief offers to fix today: the only two values the server sends. */
public enum class FixLinkReason(internal val value: String) {
    Rain("rain"),
    Closed("closed"),
}

/** A page to open from a link, in the tab that owns it. Parsed after [SessionLink], so a result keeps its meaning. */
public sealed interface AppLink {
    public data class PlaceList(val id: String) : AppLink

    public data class Pack(val slug: String) : AppLink

    /**
     * [swapStopId] opens the swap picker on a closed stop; [fix] opens today with that Fix my day choice made. A link
     * never sends a fix by itself.
     */
    public data class Trip(
        val id: String,
        val swapStopId: String? = null,
        val showsOverview: Boolean = false,
        val fix: FixLinkReason? = null,
    ) : AppLink

    /** A trip on one of its days, for a walk brought back. The app's own: no URL is one. */
    public data class TripDay(val id: String, val dayId: String) : AppLink

    public data object Recents : AppLink

    public data object Contribute : AppLink

    public data class SharedTrip(val code: String) : AppLink

    public data class Invite(val code: String) : AppLink

    /** An invite onto someone's trip, to plan it with them. */
    public data class TripInvite(val code: String) : AppLink

    public data class User(val username: String) : AppLink

    public data object Friends : AppLink

    public data object FollowRequests : AppLink

    public data class FriendTrip(val id: String) : AppLink

    public data object Leaderboard : AppLink

    public data object Progress : AppLink

    public data object Achievements : AppLink

    public data class ResetPassword(val token: String) : AppLink {
        override fun toString(): String = "ResetPassword"
    }

    public data class ConfirmEmail(val token: String) : AppLink {
        override fun toString(): String = "ConfirmEmail"
    }

    public data class Shared(val code: String) : AppLink

    public data class TripRecap(val tripId: String) : AppLink

    public data class YearRecap(val year: Int) : AppLink

    public data class SharedRecap(val code: String) : AppLink

    /** `loci://plan?q=…`: Discover's composer, filled in. */
    public data class Plan(val prompt: String) : AppLink

    public data object Nearby : AppLink

    /** Opens without a session: the two email links. */
    public val isAuthEdge: Boolean
        get() = this is ResetPassword || this is ConfirmEmail

    /** Trips hang off Calendar. Profile holds Friends and everything reached from it. */
    public val tab: AppTab
        get() =
            when (this) {
                is PlaceList -> AppTab.Saved
                is Pack,
                is Shared,
                is SharedRecap,
                is Plan,
                Nearby -> AppTab.Discover
                is Trip,
                is TripDay,
                is TripRecap,
                is TripInvite -> AppTab.Calendar
                Recents,
                Contribute,
                is SharedTrip,
                is Invite,
                is User,
                Friends,
                FollowRequests,
                is FriendTrip,
                Leaderboard,
                Progress,
                Achievements,
                is ResetPassword,
                is ConfirmEmail,
                is YearRecap -> AppTab.Profile
            }

    public companion object {
        /** Null for a foreign link, a missing id or extra segments, so the link stays in the browser. */
        public fun parse(link: String): AppLink? = LinkUri.parse(link)?.let(AppLinkParser::parse)
    }
}
