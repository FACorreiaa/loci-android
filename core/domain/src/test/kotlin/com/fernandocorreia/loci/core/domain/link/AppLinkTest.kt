package com.fernandocorreia.loci.core.domain.link

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.Arguments
import org.junit.jupiter.params.provider.Arguments.arguments
import org.junit.jupiter.params.provider.MethodSource
import org.junit.jupiter.params.provider.ValueSource

/** iOS: `AppLinkTests`. Its router cases are in `AppRouterTest`; `aFixLinkMakesItsPreselect` comes with trips. */
class AppLinkTest {
    @Test
    fun fixLinksParse() {
        assertEquals(AppLink.Trip("t1", fix = FixLinkReason.Rain), AppLink.parse("loci://trips/t1?fix=rain"))
        assertEquals(
            AppLink.Trip("t1", swapStopId = "s1", fix = FixLinkReason.Closed),
            AppLink.parse("https://lociai.fyi/trips/t1?swap=s1&fix=closed"),
        )
        assertEquals(AppLink.Trip("t1"), AppLink.parse("loci://trips/t1?fix=flood"))
    }

    @ParameterizedTest
    @MethodSource("routes")
    fun parsesEveryRoute(link: String, expected: AppLink) {
        assertEquals(expected, AppLink.parse(link))
    }

    @ParameterizedTest
    @ValueSource(
        strings =
            [
                "loci://lists",
                "loci://lists/",
                "loci://trips/t1/edit",
                "https://lociai.fyi/recap/year/abc",
                "https://lociai.fyi/recap/year/1999",
                "https://lociai.fyi/recap/year/20261",
                "https://lociai.fyi/recap/year",
                "https://lociai.fyi/recap/trip",
                "https://lociai.fyi/r",
                "loci://recents/extra",
                "loci://oauth2redirect/google?code=x",
                "loci://itinerary?sessionId=abc",
                "https://example.com/lists/l1",
                "https://lociai.fyi/lists",
                "https://lociai.fyi/packs/a/b",
                "https://lociai.fyi/pricing",
                "http://lociai.fyi/lists/l1",
                "https://lociai.fyi/t",
                "https://lociai.fyi/u/ana/trips",
                "https://lociai.fyi/friends/feed/t2",
                "mailto:hi@lociai.fyi",
                // Not in iOS's list.
                "",
                "loci://",
                "https:///lists/l1",
                "https://lociai.fyi",
                "https://lociai.fyi@example.com/lists/l1",
                "https://lociai.fyi.example.com/lists/l1",
                "https://api.lociai.fyi/trips/t1",
                "https://lociai.fyi/plan?q=Rome",
                "https://lociai.fyi/nearby",
                "https://lociai.fyi/auth/reset-password",
                "https://lociai.fyi/auth/reset-password?token=",
                "https://lociai.fyi/auth/reset-password?token=%20",
                "https://lociai.fyi/auth/other?token=t",
                "https://lociai.fyi/recap/year/٢٠٢٦",
            ]
    )
    fun rejectsIncompleteAndForeignLinks(link: String) {
        assertNull(AppLink.parse(link))
    }

    /** A result link must keep opening the session. */
    @Test
    fun sessionLinksAreNotAppLinks() {
        val link = "https://lociai.fyi/itinerary?sessionId=abc"
        assertNotNull(SessionLink.parse(link))
        assertNull(AppLink.parse(link))
    }

    @ParameterizedTest
    @MethodSource("owners")
    fun belongsToATab(link: AppLink, tab: AppTab) {
        assertEquals(tab, link.tab)
    }

    @Test
    fun onlyTheEmailLinksOpenSignedOut() {
        val edges = owners().map { it.get()[0] as AppLink }.filter { it.isAuthEdge }
        assertEquals(listOf(AppLink.ResetPassword("t"), AppLink.ConfirmEmail("t")), edges)
    }

    @Test
    fun aTokenIsNeverWrittenToALog() {
        assertFalse("secret" in AppLink.ResetPassword("secret").toString())
        assertFalse("secret" in AppLink.ConfirmEmail("secret").toString())
    }

    companion object {
        @JvmStatic
        fun routes(): List<Arguments> =
            listOf(
                arguments("loci://lists/l1", AppLink.PlaceList("l1")),
                arguments("loci://packs/lisbon-3-days", AppLink.Pack("lisbon-3-days")),
                arguments("loci://trips/t1", AppLink.Trip("t1")),
                arguments("loci://recents", AppLink.Recents),
                arguments("loci://contribute", AppLink.Contribute),
                arguments("https://lociai.fyi/lists/l1", AppLink.PlaceList("l1")),
                arguments("https://www.lociai.fyi/packs/lisbon-3-days", AppLink.Pack("lisbon-3-days")),
                arguments("https://lociai.fyi/trips/t1?tab=days", AppLink.Trip("t1")),
                arguments("https://lociai.fyi/trips/t1?swap=s9", AppLink.Trip("t1", swapStopId = "s9")),
                arguments("https://lociai.fyi/trips/t1?swap=", AppLink.Trip("t1")),
                arguments("https://lociai.fyi/recents", AppLink.Recents),
                arguments("https://LOCIAI.FYI/contribute/", AppLink.Contribute),
                arguments("https://lociai.fyi/t/abc123", AppLink.SharedTrip("abc123")),
                arguments("https://lociai.fyi/invite/inv1", AppLink.Invite("inv1")),
                arguments("https://lociai.fyi/j/tripinv1", AppLink.TripInvite("tripinv1")),
                arguments("https://lociai.fyi/u/ana", AppLink.User("ana")),
                arguments("https://lociai.fyi/friends", AppLink.Friends),
                arguments("https://lociai.fyi/friends?tab=add", AppLink.Friends),
                arguments("https://lociai.fyi/friends/trips/t2", AppLink.FriendTrip("t2")),
                arguments("https://lociai.fyi/friends?tab=requests", AppLink.FollowRequests),
                arguments("https://lociai.fyi/achievements", AppLink.Achievements),
                arguments("loci://achievements", AppLink.Achievements),
                arguments("https://lociai.fyi/profile", AppLink.Progress),
                arguments("loci://u/ana", AppLink.User("ana")),
                arguments("https://lociai.fyi/share/abc", AppLink.Shared("abc")),
                arguments("https://api.lociai.fyi/share/abc", AppLink.Shared("abc")),
                arguments("https://api.lugarly.com/share/abc", AppLink.Shared("abc")),
                arguments("https://lugarly.com/trips/t1", AppLink.Trip("t1")),
                arguments("https://www.lugarly.com/j/tripinv1", AppLink.TripInvite("tripinv1")),
                arguments("loci://share/abc", AppLink.Shared("abc")),
                arguments("https://lociai.fyi/recap/trip/t9", AppLink.TripRecap("t9")),
                arguments("loci://recap/trip/t9", AppLink.TripRecap("t9")),
                arguments("https://lociai.fyi/r/MpadNH462QzV", AppLink.SharedRecap("MpadNH462QzV")),
                arguments("https://lociai.fyi/recap/year/2026", AppLink.YearRecap(2026)),
                arguments("loci://recap/year/2026", AppLink.YearRecap(2026)),
                // Not in iOS's list.
                arguments("https://lociai.fyi/friends?tab=leaderboard", AppLink.Leaderboard),
                arguments("https://lociai.fyi/friends?tab=progress", AppLink.Progress),
                arguments("https://lociai.fyi/trips/t1?view=overview", AppLink.Trip("t1", showsOverview = true)),
                arguments("https://lociai.fyi/auth/reset-password?token=a.b-c", AppLink.ResetPassword("a.b-c")),
                arguments("https://lociai.fyi/auth/confirm-email-change?token=t", AppLink.ConfirmEmail("t")),
                arguments("loci://plan?q=%20Two days in Porto ", AppLink.Plan("Two days in Porto")),
                arguments("loci://plan", AppLink.Plan("")),
                arguments("loci://nearby", AppLink.Nearby),
                arguments("https://lociai.fyi:443/u/jo%C3%A3o#top", AppLink.User("joão")),
                arguments("https://lociai.fyi/u/100%", AppLink.User("100%")),
            )

        @JvmStatic
        fun owners(): List<Arguments> =
            listOf(
                arguments(AppLink.PlaceList("l1"), AppTab.Saved),
                arguments(AppLink.Pack("p"), AppTab.Discover),
                arguments(AppLink.Trip("t1"), AppTab.Calendar),
                arguments(AppLink.TripDay("t1", "d2"), AppTab.Calendar),
                arguments(AppLink.Recents, AppTab.Profile),
                arguments(AppLink.Contribute, AppTab.Profile),
                arguments(AppLink.SharedTrip("c"), AppTab.Profile),
                arguments(AppLink.Invite("c"), AppTab.Profile),
                arguments(AppLink.TripInvite("c"), AppTab.Calendar),
                arguments(AppLink.User("ana"), AppTab.Profile),
                arguments(AppLink.Friends, AppTab.Profile),
                arguments(AppLink.FriendTrip("t2"), AppTab.Profile),
                arguments(AppLink.FollowRequests, AppTab.Profile),
                arguments(AppLink.Achievements, AppTab.Profile),
                arguments(AppLink.ResetPassword("t"), AppTab.Profile),
                arguments(AppLink.ConfirmEmail("t"), AppTab.Profile),
                arguments(AppLink.Shared("abc"), AppTab.Discover),
            )
    }
}
