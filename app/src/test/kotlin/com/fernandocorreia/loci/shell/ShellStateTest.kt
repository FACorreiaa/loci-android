package com.fernandocorreia.loci.shell

import androidx.compose.runtime.saveable.SaverScope
import com.fernandocorreia.loci.core.domain.link.AppLink
import com.fernandocorreia.loci.core.domain.link.AppTab
import com.fernandocorreia.loci.core.domain.link.OpenedLink
import com.fernandocorreia.loci.core.domain.link.SearchDestination
import com.fernandocorreia.loci.core.domain.link.SessionLink
import com.fernandocorreia.loci.feature.settings.SecurityForm
import com.fernandocorreia.loci.feature.settings.SettingsPage
import com.fernandocorreia.loci.feature.settings.YouSection
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** iOS: the router cases of `AppLinkTests`. */
class ShellStateTest {
    private val state = ShellState()

    @Test
    fun aLinkOpensInTheTabThatOwnsIt() {
        val links =
            listOf(AppLink.PlaceList("l1"), AppLink.Pack("p"), AppLink.Trip("t1"), AppLink.Friends, AppLink.Shared("c"))
        for (link in links) {
            state.open(OpenedLink.Page(link))
            assertEquals(link.tab, state.selected)
            assertEquals(link, (state.stack(link.tab).last() as Route.Page).link)
            assertEquals(2, state.stack(link.tab).size, "one linked page a tab, as on iOS")
        }
        assertEquals(1, state.stack(AppTab.Assistant).size)
    }

    @Test
    fun aResultOpensInAssistant() {
        open("loci://hotels?sessionId=s1")
        assertEquals(AppTab.Assistant, state.selected)
        val page = state.stack(AppTab.Assistant).last() as Route.Results
        assertEquals(SessionLink(SearchDestination.Hotels, "s1"), page.link)
        open("https://lociai.fyi/trips/t9")
        assertEquals(AppTab.Calendar, state.selected)
        assertNull(OpenedLink.parse("https://lociai.fyi/pricing"))
    }

    @Test
    fun aPlanGoesToDiscoverAndPushesNothing() {
        open("loci://plan?q=Porto")
        assertEquals(AppTab.Discover, state.selected)
        assertEquals(listOf(Route.Root(AppTab.Discover)), state.stack(AppTab.Discover))
    }

    @Test
    fun theSameLinkTwiceIsTwoPages() {
        for (link in listOf("loci://trips/t1", "loci://auth/reset-password?token=one")) {
            open(link)
            val first = state.stack(state.selected).last().contentKey
            open(link)
            assertNotEquals(first, state.stack(state.selected).last().contentKey)
        }
    }

    @Test
    fun backGoesToTheFirstPageThenToDiscover() {
        open("loci://trips/t1")
        state.back()
        assertEquals(AppTab.Calendar to 1, state.selected to state.stack(AppTab.Calendar).size)
        state.back()
        assertEquals(AppTab.Discover, state.selected)
    }

    @Test
    fun aSecondTapWhileThePageOpensDoesNothing() {
        val hub = Route.Root(AppTab.Profile)
        val profile = Route.Setting(SettingsPage.Profile)
        state.select(AppTab.Profile)
        state.push(hub, Route.Settings)
        state.push(hub, Route.Settings)
        state.push(hub, Route.Section(YouSection.Boards))
        state.push(Route.Settings, profile)
        assertEquals(listOf(hub, Route.Settings, profile), state.stack(AppTab.Profile))
        state.close(profile)
        state.close(profile)
        assertEquals(listOf(hub, Route.Settings), state.stack(AppTab.Profile))
    }

    @Test
    fun everyPageOfTheHubSurvivesBeingSaved() {
        val forms = listOf("p1", null).map(Route::TravelProfile)
        val settings = SettingsPage.entries.map(Route::Setting) + SecurityForm.entries.map(Route::Security) + forms
        val pages = YouSection.entries.map(Route::Section) + Route.Settings + settings
        state.select(AppTab.Profile)
        for (page in pages) {
            state.push(state.stack(AppTab.Profile).last(), page)
        }
        val restored = ShellState.Saver.restore(save())?.stack(AppTab.Profile)
        assertEquals(state.stack(AppTab.Profile), restored)
        assertEquals(pages.size + 1, restored?.map { it.contentKey }?.distinct()?.size)
    }

    @Test
    fun aTabKeepsItsPageUntilItIsTappedAgain() {
        open("loci://trips/t1")
        state.select(AppTab.Saved)
        state.select(AppTab.Calendar)
        assertEquals(2, state.stack(AppTab.Calendar).size)
        state.select(AppTab.Calendar)
        assertEquals(1, state.stack(AppTab.Calendar).size)
    }

    @Test
    fun comesBackAfterTheProcessDiedWithoutTheSecrets() {
        open("loci://trips/t1?swap=s1&fix=closed")
        open("loci://recap/year/2026")
        open("loci://itinerary?sessionId=s1&cityName=Rome")
        open("loci://auth/reset-password?token=very-secret")
        val text = save()
        assertFalse("very-secret" in text)
        val restored = requireNotNull(ShellState.Saver.restore(text))
        assertEquals(AppTab.Profile, restored.selected)
        assertEquals(1, restored.stack(AppTab.Profile).size)
        assertEquals(state.stack(AppTab.Calendar), restored.stack(AppTab.Calendar))
        assertEquals(state.stack(AppTab.Assistant), restored.stack(AppTab.Assistant))
        val before = AppTab.entries.flatMap { restored.stack(it) }.map { it.contentKey }
        restored.open(OpenedLink.Page(AppLink.Recents))
        assertFalse(restored.stack(AppTab.Profile).last().contentKey in before, "no key is used twice")
    }

    @Test
    fun everyLinkSurvivesBeingSaved() {
        val links =
            listOf(
                AppLink.PlaceList("a"),
                AppLink.Pack("a"),
                AppLink.TripDay("a", "b"),
                AppLink.Recents,
                AppLink.Contribute,
                AppLink.SharedTrip("a"),
                AppLink.Invite("a"),
                AppLink.TripInvite("a"),
                AppLink.User("a"),
                AppLink.Friends,
                AppLink.FollowRequests,
                AppLink.FriendTrip("a"),
                AppLink.Leaderboard,
                AppLink.Progress,
                AppLink.Achievements,
                AppLink.Shared("a"),
                AppLink.TripRecap("a"),
                AppLink.YearRecap(2026),
                AppLink.SharedRecap("a"),
                AppLink.Nearby,
            )
        for (link in links) {
            state.open(OpenedLink.Page(link))
            assertEquals(state.stack(link.tab), ShellState.Saver.restore(save())?.stack(link.tab))
        }
    }

    @Test
    fun unreadableStateStartsAfresh() {
        assertNull(ShellState.Saver.restore("""{"selected":"Gone"}"""))
        assertNull(ShellState.Saver.restore("nonsense"))
    }

    private fun save(): String = with(ShellState.Saver) { requireNotNull(SaverScope { true }.save(state)) }

    private fun open(link: String) = state.open(requireNotNull(OpenedLink.parse(link)))
}
