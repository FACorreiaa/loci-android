package com.fernandocorreia.loci.feature.settings.personal

import android.app.Application
import androidx.compose.runtime.Composable
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fernandocorreia.loci.core.data.learning.ActionKind
import com.fernandocorreia.loci.core.data.learning.Memory
import com.fernandocorreia.loci.core.data.learning.Personalisation
import com.fernandocorreia.loci.core.data.learning.RememberedAction
import com.fernandocorreia.loci.core.data.learning.Taste
import com.fernandocorreia.loci.core.screenshot.ScreenshotHarness
import java.time.LocalDateTime
import java.time.ZoneOffset
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w360dp-h800dp-xhdpi")
class PersonalScreensTest {
    @get:Rule val compose = createComposeRule()
    private val harness by lazy { ScreenshotHarness(compose) }
    private val done = mutableListOf<Any?>()
    private val taste = TasteState(Personalisation(isOn = true, contributes = false), LEARNED)
    private val memory = MemoryState(Memory(isLearning = true, listOf(MUSEUM, NIGHTCLUB)))
    private val tasks =
        StandingTasksState(
            listOf(
                StandingTaskRow(RAIN, NextRun.At(LocalDateTime.of(2026, 12, 31, 8, 0))),
                StandingTaskRow(STRIKES, NextRun.Paused),
                StandingTaskRow(RAIN.copy(id = "w3", title = "Late openings", spec = ""), NextRun.Due),
            )
        )

    @Test fun taste() = captureAll("taste") { Taste(taste) }

    @Test
    fun aSwitchSendsBoth() {
        harness.show { Taste(taste) }
        compose.onNodeWithText("Personalise my results").assertIsOn()
        compose.onNodeWithText("Contribute anonymously to city trends").assertIsOff().performClick()
        compose.onNodeWithText("Personalise my results").performClick()
        val both = Personalisation(isOn = true, contributes = true)
        assertEquals(listOf<Any?>(both, Personalisation(isOn = false, contributes = false)), done)
    }

    @Test
    fun nothingLearned() {
        harness.show { Taste(taste.copy(taste = Taste())) }
        compose.onNodeWithText("Nothing yet. Save or skip a few places and this fills in.").assertIsDisplayed()
        compose.onAllNodesWithText("Based on 0 signals").assertCountEquals(0)
        harness.capture("taste_empty_light")
    }

    @Test
    fun aResetAsksFirst() {
        harness.show { Taste(taste.copy(asksToReset = true)) }
        harness.captureScreen("taste_reset_light")
        compose.onNodeWithText("Reset").performClick()
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(listOf<Any?>("reset", "cancel"), done)
    }

    /** A dialog is a window of its own: it takes the text size from the system, not from the harness. */
    @Test
    @Config(fontScale = 2f)
    fun aResetAsksInLargeText() {
        harness.show { Taste(taste.copy(asksToReset = true)) }
        harness.dark = true
        harness.captureScreen("taste_reset_dark_x2")
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun tasteTablet() {
        harness.show { Taste(taste) }
        harness.capture("taste_tablet")
    }

    @Test fun memory() = captureAll("memory") { Memory(memory) }

    @Test
    fun forgetsATraitOrOneAction() {
        harness.show { Memory(memory) }
        compose.onNodeWithContentDescription("Forget Museum").performClick()
        compose.onNodeWithContentDescription("Forget MAAT").performScrollTo().performClick()
        assertEquals(listOf<Any?>(MUSEUM, "f2"), done)
    }

    @Test
    fun oneThingIsForgottenAtATime() {
        harness.show { Memory(memory.copy(isBusy = true)) }
        compose.onNodeWithContentDescription("Forget Museum").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Forget MAAT").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun aLongListShowsTheFirstFew() {
        val many = List(size = 8) { RememberedAction("f$it", ActionKind.Saved, "Place $it", "Porto", null) }
        val trait = MUSEUM.copy(count = 8, actions = many)
        harness.show { Memory(MemoryState(Memory(isLearning = true, listOf(trait)))) }
        compose.onAllNodesWithText("Place 5").assertCountEquals(0)
        harness.capture("memory_long_light")
        compose.onNodeWithText("Show all 8").tap()
        compose.onNodeWithText("Place 7").assertExists()
        compose.onAllNodesWithText("Show all 8").assertCountEquals(0)
    }

    /** The server can lose the actions and keep the trait. It must still be possible to get rid of it. */
    @Test
    fun aTraitWithoutActionsCanBeForgotten() {
        val bare = MUSEUM.copy(score = 0.0, actions = emptyList())
        harness.show { Memory(MemoryState(Memory(isLearning = false, listOf(bare)))) }
        harness.capture("memory_off_light")
        compose.onNodeWithText("The actions behind this are no longer on record.").assertIsDisplayed()
        compose.onNodeWithContentDescription("Forget Museum").performClick()
        assertEquals(listOf<Any?>(bare), done)
    }

    @Test
    fun anActionThisVersionDoesNotKnow() {
        val unknown = RememberedAction("f9", kind = null, place = "", city = "", at = null)
        harness.show { Memory(MemoryState(Memory(isLearning = true, listOf(MUSEUM.copy(actions = listOf(unknown)))))) }
        compose.onNodeWithText("A place").assertIsDisplayed()
    }

    @Test
    fun nothingRemembered() {
        harness.show { Memory(MemoryState(Memory(isLearning = true, emptyList()))) }
        harness.capture("memory_empty_light")
    }

    /** With learning off and nothing kept, both are said. */
    @Test
    fun nothingRememberedAndOff() {
        harness.show { Memory(MemoryState(Memory(isLearning = false, emptyList()))) }
        compose.onNodeWithText("Personalisation is off, so nothing new is being learned.").assertIsDisplayed()
        compose.onNodeWithText("Lugarly doesn't remember anything about you yet.").assertIsDisplayed()
    }

    @Test
    fun forgettingATraitAsksFirst() {
        harness.show { Memory(memory.copy(asksAbout = MUSEUM)) }
        harness.captureScreen("memory_forget_light")
        compose.onNodeWithText("Cancel").performClick()
        assertEquals(listOf<Any?>("cancel"), done)
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun memoryTablet() {
        harness.show { Memory(memory) }
        harness.capture("memory_tablet")
    }

    @Test fun standingTasks() = captureAll("standing_tasks") { Tasks(tasks) }

    @Test
    fun stopsATask() {
        harness.show { Tasks(tasks) }
        compose.onNodeWithContentDescription("Stop Rain in Lisbon").performClick()
        assertEquals(listOf<Any?>("w1"), done)
        compose.onNodeWithText("Paused", substring = true).assertExists()
        compose.onNodeWithText("Runs in a moment", substring = true).assertExists()
    }

    /** What it does each time can be a page long. */
    @Test
    fun aLongTaskIsCut() {
        val long = RAIN.copy(spec = "Look at the forecast and say if it will rain. ".repeat(n = 40))
        harness.show { Tasks(StandingTasksState(listOf(StandingTaskRow(long, NextRun.Paused)))) }
        compose.onNodeWithText("Paused").assertIsDisplayed()
        compose.onNodeWithText("Up to 10 at a time.").assertIsDisplayed()
    }

    @Test
    fun noStandingTasks() {
        harness.show { Tasks(StandingTasksState(emptyList())) }
        harness.capture("standing_tasks_empty_light")
        compose.onAllNodesWithContentDescription("Stop", substring = true).assertCountEquals(0)
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun standingTasksTablet() {
        harness.show { Tasks(tasks) }
        harness.capture("standing_tasks_tablet")
    }

    @Composable
    private fun Taste(state: TasteState) {
        val actions =
            TasteActions(
                onChoose = done::add,
                onAskToReset = { done += "ask" },
                onReset = { done += "reset" },
                onCancel = { done += "cancel" },
            )
        TasteContent(state, actions, onRetry = {}, onBack = {})
    }

    @Composable
    private fun Memory(state: MemoryState) {
        val actions =
            MemoryActions(
                onAsk = done::add,
                onForgetTrait = { done += "trait" },
                onCancel = { done += "cancel" },
                onForgetAction = done::add,
            )
        MemoryContent(state, ZoneOffset.UTC, actions, onRetry = {}, onBack = {})
    }

    @Composable
    private fun Tasks(state: StandingTasksState) {
        StandingTasksContent(state, onStop = done::add, onRetry = {}, onBack = {})
    }

    /** Without a touch, whose ripple would be in the picture. */
    private fun SemanticsNodeInteraction.tap() = performSemanticsAction(SemanticsActions.OnClick)

    private fun captureAll(name: String, content: @Composable () -> Unit) {
        harness.show(content)
        harness.capture("${name}_light")
        harness.dark = true
        harness.capture("${name}_dark")
        harness.fontScale = 2f
        harness.capture("${name}_dark_x2")
    }
}
