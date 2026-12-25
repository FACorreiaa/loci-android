package com.fernandocorreia.loci.core.domain.link

import kotlinx.serialization.Serializable

@Serializable
public enum class AppTab {
    Discover,
    Calendar,
    Assistant,
    Saved,
    Profile,
}

/** Why a trip brief offers to fix today: the only two values the server sends. */
@Serializable
public enum class FixLinkReason(internal val value: String) {
    Rain("rain"),
    Closed("closed"),
}

/** A page to open from a link, in the tab that owns it. Parsed after [SessionLink], so a result keeps its meaning. */
@Serializable
public sealed interface AppLink {
    @Serializable public data class PlaceList(val id: String) : AppLink

    @Serializable public data class Pack(val slug: String) : AppLink

    /**
     * [swapStopId] opens the swap picker on a closed stop; [fix] opens today with that Fix my day choice made. A link
     * never sends a fix by itself.
     */
    @Serializable
    public data class Trip(
        val id: String,
        val swapStopId: String? = null,
        val showsOverview: Boolean = false,
        val fix: FixLinkReason? = null,
    ) : AppLink

    /** A trip on one of its days, for a walk brought back. The app's own: no URL is one. */
    @Serializable public data class TripDay(val id: String, val dayId: String) : AppLink

    @Serializable public data object Recents : AppLink

    @Serializable public data object Contribute : AppLink

    @Serializable public data class SharedTrip(val code: String) : AppLink

    @Serializable public data class Invite(val code: String) : AppLink

    /** An invite onto someone's trip, to plan it with them. */
    @Serializable public data class TripInvite(val code: String) : AppLink

    @Serializable public data class User(val username: String) : AppLink

    @Serializable public data object Friends : AppLink

    @Serializable public data object FollowRequests : AppLink

    @Serializable public data class FriendTrip(val id: String) : AppLink

    @Serializable public data object Leaderboard : AppLink

    @Serializable public data object Progress : AppLink

    @Serializable public data object Achievements : AppLink

    @Serializable
    public data class ResetPassword(val token: String) : AppLink {
        override fun toString(): String = "ResetPassword"
    }

    @Serializable
    public data class ConfirmEmail(val token: String) : AppLink {
        override fun toString(): String = "ConfirmEmail"
    }

    @Serializable public data class Shared(val code: String) : AppLink

    @Serializable public data class TripRecap(val tripId: String) : AppLink

    @Serializable public data class YearRecap(val year: Int) : AppLink

    @Serializable public data class SharedRecap(val code: String) : AppLink

    /** `loci://plan?q=…`: Discover's composer, filled in. */
    @Serializable public data class Plan(val prompt: String) : AppLink

    @Serializable public data object Nearby : AppLink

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
