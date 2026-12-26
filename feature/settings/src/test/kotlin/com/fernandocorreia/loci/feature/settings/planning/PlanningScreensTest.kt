package com.fernandocorreia.loci.feature.settings.planning

import android.app.Application
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.SemanticsNodeInteraction
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performSemanticsAction
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.fernandocorreia.loci.core.data.planning.LabelKind
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.planning.AccessDraft
import com.fernandocorreia.loci.core.domain.planning.AccessNeed
import com.fernandocorreia.loci.core.domain.planning.AccessNeeds
import com.fernandocorreia.loci.core.domain.planning.Mobility
import com.fernandocorreia.loci.core.domain.planning.Span
import com.fernandocorreia.loci.core.screenshot.ScreenshotHarness
import com.fernandocorreia.loci.feature.settings.R
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(AndroidJUnit4::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(application = Application::class, qualifiers = "w360dp-h800dp-xhdpi")
class PlanningScreensTest {
    @get:Rule val compose = createComposeRule()
    private val harness by lazy { ScreenshotHarness(compose) }
    private val done = mutableListOf<Any?>()
    private val listed = TravelProfilesState(listOf(EVERYDAY, WEEKEND))
    private val rowActions =
        TravelProfileActions(done::add, onMakeDefault = { done += "default $it" }, onDelete = { done += "delete $it" })
    private val wheelchair = AccessNeeds(Mobility.ManualWheelchair, 10, needs = setOf(AccessNeed.StepFree))

    /** The form, holding its own draft like the view model does. */
    private var form by
        mutableStateOf(
            TravelProfileState(
                EVERYDAY,
                EVERYDAY.draft.copy(search = EVERYDAY.draft.search.copy(interestIds = setOf("i1"))),
                interests = listOf(JAZZ, MUSEUMS),
                tags = listOf(SLOW),
            )
        )
    private val draft
        get() = requireNotNull(form.draft)

    @Test fun profiles() = captureAll("travel_profiles") { TravelProfilesContent(listed, rowActions, {}, onBack = {}) }

    @Test
    fun onlyAnotherThanTheDefaultHasAMenu() {
        harness.show { TravelProfilesContent(listed, rowActions, {}, onBack = {}) }
        compose.onNodeWithContentDescription("Options for Everyday").assertDoesNotExist()
        compose.onNodeWithContentDescription("Options for Weekend").performClick()
        compose.onNodeWithText("Make default").performClick()
        compose.onNodeWithContentDescription("Options for Weekend").performClick()
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Weekend").performClick()
        compose.onNodeWithContentDescription("New profile").performClick()
        assertEquals(listOf("default p2", "delete p2", "p2", null), done)
    }

    @Test
    fun noProfiles() {
        harness.show { TravelProfilesContent(TravelProfilesState(emptyList()), rowActions, {}, onBack = {}) }
        harness.capture("travel_profiles_empty_light")
        compose.onNodeWithText("Create a profile").performClick()
        assertEquals(listOf(null), done)
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun profilesTablet() {
        harness.show { TravelProfilesContent(listed, rowActions, {}, onBack = {}) }
        harness.capture("travel_profiles_tablet")
    }

    @Test fun form() = captureAll("travel_profile") { Form() }

    @Test
    fun theDefaultSwitchIsLockedOnTheDefault() {
        harness.show { Form() }
        compose.onNodeWithText("Default profile").assertIsNotEnabled().assertIsOn()
        form = form.copy(profile = WEEKEND)
        compose.onNodeWithText("Default profile").assertIsEnabled()
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun formTablet() {
        harness.show { Form() }
        harness.capture("travel_profile_tablet")
    }

    @Test
    fun tabs() {
        harness.show { Form() }
        for (tab in listOf("Hotels", "Dining", "Activities", "Planning", "Access")) {
            compose.onNodeWithText(tab).tap()
            harness.capture("travel_profile_${tab.lowercase()}_light")
        }
    }

    @Test
    fun aStepperStopsWhereTheOtherOneIs() {
        harness.show { Form() }
        compose.onNodeWithText("Hotels").performClick()
        repeat(times = 4) { compose.onNodeWithContentDescription("More: Stars from ${it + 1}").performClick() }
        assertEquals(Span(5.0, 5.0), draft.hotels.stars)
        compose.onNodeWithContentDescription("More: Stars from 5").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Less: Stars up to 5").assertIsNotEnabled()
        compose.onNodeWithContentDescription("Less: Up to 500 / night").performScrollTo().performClick()
        assertEquals(490.0, draft.hotels.nightlyPrice.to, 0.0)
        compose.onNodeWithText("Hostel").performScrollTo().performClick()
        assertEquals(setOf("hostel"), draft.hotels.types)
    }

    @Test
    fun aChoiceOpensItsList() {
        harness.show { Form() }
        compose.onNodeWithText("Pace").tap()
        harness.captureScreen("travel_profile_choice_light")
        compose.onNodeWithText("Relaxed").performClick()
        compose.onAllNodesWithText("Fast").assertCountEquals(0)
        compose.onNodeWithText("Relaxed").assertExists()
    }

    @Test
    fun needsAreLockedUntilThePersonAgrees() {
        harness.show { Form() }
        compose.onNodeWithText("Access").performScrollTo().performClick()
        compose.onNodeWithText("Blind").performScrollTo().assertIsNotEnabled()
        compose.onNodeWithText("Let Lugarly store my accessibility needs").performScrollTo().performClick()
        compose.onNodeWithText("Blind").performScrollTo().assertIsEnabled().performClick()
        assertEquals(AccessDraft(AccessNeeds(needs = setOf(AccessNeed.Blind)), hasConsent = true), draft.access)
        compose.onAllNodesWithText("Slopes").assertCountEquals(0)
        compose.onNodeWithText("Travelling with a stroller").performScrollTo().performClick()
        compose.onNodeWithText("Slopes").assertExists()
    }

    @Test
    fun storedNeedsCanBeDeleted() {
        form = form.copy(draft = draft.copy(access = AccessDraft.of(wheelchair)))
        harness.show { Form() }
        compose.onNodeWithText("Access").tap()
        compose.onAllNodesWithText("Let Lugarly store my accessibility needs").assertCountEquals(0)
        harness.capture("travel_profile_needs_light")
        compose.onNodeWithText("Delete my accessibility info").tap()
        assertTrue(draft.access.isDeleted)
        compose.onNodeWithText("Your accessibility needs will be deleted when you save.").assertIsDisplayed()
        harness.dark = true
        harness.fontScale = 2f
        compose.onNodeWithText("Your accessibility needs will be deleted when you save.").performScrollTo()
        harness.capture("travel_profile_needs_deleted_dark_x2")
    }

    @Test
    fun aRefusalShowsAboveTheForm() {
        form = form.copy(message = Message(UiText.Resource(R.string.profile_links_refused), isError = true))
        harness.show { Form() }
        harness.capture("travel_profile_refused_light")
    }

    @Test fun tags() = captureAll("tags") { Labels(LabelKind.Tag, LabelsState(listOf(SLOW, VEGAN))) }

    @Test fun interests() = captureAll("interests") { Labels(LabelKind.Interest, LabelsState(listOf(JAZZ, MUSEUMS))) }

    @Test
    fun aBuiltInOneHasOnlyTheSwitch() {
        harness.show { Labels(LabelKind.Tag, LabelsState(listOf(SLOW, VEGAN))) }
        compose.onNodeWithText("Vegan").performClick()
        compose.onNodeWithText("Slow mornings").performClick()
        compose.onNodeWithContentDescription("Slow mornings").assertIsOn().performClick()
        assertEquals(listOf<Any?>(VEGAN to true, SLOW, SLOW to false), done)
        assertEquals(2, compose.onAllNodes(isToggleable()).fetchSemanticsNodes().size)
    }

    @Test
    fun noInterests() {
        harness.show { Labels(LabelKind.Interest, LabelsState(emptyList())) }
        harness.capture("interests_empty_light")
        compose.onNodeWithText("New interest").performClick()
        assertEquals(listOf(null), done)
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun tagsTablet() {
        harness.show { Labels(LabelKind.Tag, LabelsState(listOf(SLOW, VEGAN))) }
        harness.capture("tags_tablet")
    }

    @Test
    @Config(qualifiers = "w840dp-h900dp-xhdpi")
    fun interestsTablet() {
        harness.show { Labels(LabelKind.Interest, LabelsState(listOf(JAZZ, MUSEUMS))) }
        harness.capture("interests_tablet")
    }

    @Test
    fun newTag() {
        harness.show { Sheet(LabelKind.Tag, LabelEditor()) }
        compose.onNodeWithText("Save").assertIsNotEnabled()
        compose.onAllNodesWithText("Delete").assertCountEquals(0)
        harness.captureScreen("tag_new_light")
        harness.dark = true
        harness.captureScreen("tag_new_dark")
    }

    /** A sheet is a window of its own: it takes the text size from the system, not from the harness. */
    @Test
    @Config(fontScale = 2f)
    fun interestLargeText() {
        val refusal = Message(UiText.Resource(R.string.label_built_in), isError = true)
        harness.show { Sheet(LabelKind.Interest, LabelEditor(JAZZ, message = refusal)) }
        harness.captureScreen("interest_edit_light_x2")
    }

    @Test
    fun anEditedTagKeepsItsDescription() {
        harness.show { Sheet(LabelKind.Tag, LabelEditor(SLOW)) }
        compose.onAllNodesWithText("Description").assertCountEquals(0)
        compose.onNodeWithText("Delete").performClick()
        compose.onNodeWithText("Save").performClick()
        assertEquals(listOf<Any?>("delete", "save"), done)
    }

    @Composable
    private fun Form() {
        val name = TextFieldState(draft.name)
        TravelProfileContent(
            form,
            name,
            TextFieldState(draft.access.needs.notes),
            TravelProfileFormActions(
                onEdit = { change -> form = form.copy(draft = form.draft?.let(change)) },
                onDeleteAccess = { form = form.copy(draft = draft.copy(access = draft.access.delete())) },
            ),
        )
    }

    @Composable
    private fun Labels(kind: LabelKind, state: LabelsState) {
        LabelsContent(kind, state, {}, done::add, { label, isOn -> done += label to isOn }, onBack = {})
    }

    @Composable
    private fun Sheet(kind: LabelKind, editor: LabelEditor) {
        val label = editor.label
        val fields =
            LabelFields(
                TextFieldState(label?.name.orEmpty()),
                TextFieldState(label?.description.orEmpty()),
                TextFieldState(label?.type ?: "preference"),
            )
        LabelSheet(kind, editor, fields, { done += "save" }, { done += "delete" }, {})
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
