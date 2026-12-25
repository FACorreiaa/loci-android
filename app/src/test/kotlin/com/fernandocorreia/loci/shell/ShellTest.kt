package com.fernandocorreia.loci.shell

import android.app.Application
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.requiredWidth
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.unit.dp
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fernandocorreia.loci.R
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.link.AppTab
import com.fernandocorreia.loci.core.domain.link.OpenedLink
import com.fernandocorreia.loci.core.screenshot.ScreenshotHarness
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w360dp-h800dp-xhdpi")
class ShellTest {
    @get:Rule val compose = createComposeRule()
    private lateinit var state: ShellState

    private var width by mutableStateOf(360.dp)

    /** [dies] gives view models a store that a restoration does not keep, as when the system closed the app. */
    @Composable
    private fun Content(dies: Boolean) {
        val lost = remember {
            object : ViewModelStoreOwner {
                override val viewModelStore = ViewModelStore()
            }
        }
        val owner = if (dies) lost else checkNotNull(LocalViewModelStoreOwner.current)
        CompositionLocalProvider(LocalViewModelStoreOwner provides owner) {
            state = rememberShellState()
            LociTheme(false) { Box(Modifier.requiredWidth(width)) { Shell(state) { Probe(it) } } }
        }
    }

    private fun restoration(dies: Boolean) =
        StateRestorationTester(compose).also { tester -> tester.setContent { Content(dies) } }

    @Test
    fun aTabKeepsItsStateAndAPageThatLeavesLosesIt() {
        restoration(dies = false)
        open("loci://trips/t1")
        compose.onNodeWithText("page page-1").assertExists()
        compose.onNodeWithText("taps 0").performClick()
        val model = Counter.count
        compose.onNodeWithText("Saved").performClick()
        compose.onNodeWithText("page root-Saved").assertExists()
        compose.onNodeWithText("Calendar").performClick()
        compose.onNodeWithText("taps 1").assertExists()
        compose.onNodeWithText("model $model").assertExists()

        val cleared = Counter.cleared
        open("loci://trips/t1")
        compose.onNodeWithText("page page-2").assertExists()
        compose.onNodeWithText("taps 0").assertExists()
        assertEquals("the page it replaced is gone", cleared + 1, Counter.cleared)
    }

    @Test
    fun tabsMovingToTheSideOfAResizedWindowLoseNothing() {
        restoration(dies = false)
        open("loci://auth/reset-password?token=secret")
        compose.onNodeWithText("taps 0").performClick()
        val model = Counter.count
        compose.runOnIdle { width = 700.dp }
        compose.onNodeWithText("taps 1").assertExists()
        compose.onNodeWithText("model $model").assertExists()
    }

    @Test
    fun afterTheSystemClosedTheAppOnlyAnEmailLinksPageIsGone() {
        val restoration = restoration(dies = true)
        open("loci://trips/t1")
        compose.onNodeWithText("taps 0").performClick()
        open("loci://auth/reset-password?token=secret")
        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("page root-Profile").assertExists()
        compose.onNodeWithText("Calendar").performClick()
        compose.onNodeWithText("page page-1").assertExists()
        compose.onNodeWithText("taps 1").assertExists()
    }

    @Test
    fun tabs() {
        val harness = ScreenshotHarness(compose)
        harness.show {
            state = rememberShellState()
            Shell(state) { ShellPage(it, state) { ComingSoon(R.string.tab_profile) } }
        }
        harness.capture("tabs_light")
        compose.runOnIdle { state.select(AppTab.Profile) }
        harness.dark = true
        harness.capture("tabs_profile_dark")
        harness.fontScale = 2f
        harness.capture("tabs_profile_dark_x2")
        harness.fontScale = 1f
        open("loci://trips/t1")
        harness.capture("tabs_linked_page_dark")
    }

    @Test
    @Config(qualifiers = "w640dp-h320dp-land-xhdpi")
    fun smallPhoneOnItsSide() {
        val harness = ScreenshotHarness(compose)
        harness.show {
            state = rememberShellState()
            Shell(state) { ShellPage(it, state) {} }
        }
        harness.capture("tabs_small_landscape")
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun tablet() {
        val harness = ScreenshotHarness(compose)
        harness.show {
            state = rememberShellState()
            Shell(state) { ShellPage(it, state) {} }
        }
        harness.capture("tabs_tablet")
    }

    private fun open(link: String) {
        compose.runOnIdle { state.open(requireNotNull(OpenedLink.parse(link))) }
        compose.waitForIdle()
    }
}
