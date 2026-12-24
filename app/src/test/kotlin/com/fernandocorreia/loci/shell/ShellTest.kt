package com.fernandocorreia.loci.shell

import android.app.Application
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.StateRestorationTester
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.test.ext.junit.runners.AndroidJUnit4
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

    class Counter : ViewModel() {
        var made = 0

        init {
            made = ++count
        }

        override fun onCleared() {
            cleared++
        }

        companion object {
            var count = 0
            var cleared = 0
        }
    }

    /** Shows its route, how often it was tapped, and which view model it got. */
    @Composable
    private fun Probe(route: Route, counter: Counter = viewModel { Counter() }) {
        var taps by rememberSaveable { mutableIntStateOf(0) }
        Column {
            Text("page ${route.contentKey}")
            Text("model ${counter.made}")
            TextButton({ taps++ }) { Text("taps $taps") }
        }
    }

    @Composable
    private fun Content() {
        state = rememberShellState()
        LociTheme(false) { Shell(state) { Probe(it) } }
    }

    @Test
    fun aTabKeepsItsStateAndAPageThatLeavesLosesIt() {
        Counter.count = 0
        Counter.cleared = 0
        val restoration = StateRestorationTester(compose)
        restoration.setContent { Content() }
        open("loci://trips/t1")
        compose.onNodeWithText("page page-1").assertExists()
        compose.onNodeWithText("taps 0").performClick()
        val model = Counter.count
        compose.onNodeWithText("Saved").performClick()
        compose.onNodeWithText("page root-Saved").assertExists()
        compose.onNodeWithText("Calendar").performClick()
        compose.onNodeWithText("taps 1").assertExists()
        compose.onNodeWithText("model $model").assertExists()

        restoration.emulateSavedInstanceStateRestore()
        compose.onNodeWithText("page page-1").assertExists()
        compose.onNodeWithText("taps 1").assertExists()

        val cleared = Counter.cleared
        open("loci://trips/t1")
        compose.onNodeWithText("page page-2").assertExists()
        compose.onNodeWithText("taps 0").assertExists()
        assertEquals("the page it replaced is gone", cleared + 1, Counter.cleared)
    }

    @Test
    fun tabs() {
        val harness = ScreenshotHarness(compose)
        harness.show {
            state = rememberShellState()
            Shell(state) { ShellPage(it, "ana", onBack = state::back, onSignOut = {}) }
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
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun tablet() {
        val harness = ScreenshotHarness(compose)
        harness.show { Shell(rememberShellState()) { ShellPage(it, "ana", onBack = {}, onSignOut = {}) } }
        harness.capture("tabs_tablet")
    }

    private fun open(link: String) {
        compose.runOnIdle { state.open(requireNotNull(OpenedLink.parse(link))) }
        compose.waitForIdle()
    }
}
