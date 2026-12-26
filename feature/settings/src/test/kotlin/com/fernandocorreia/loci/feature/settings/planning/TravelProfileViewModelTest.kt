package com.fernandocorreia.loci.feature.settings.planning

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.fernandocorreia.loci.core.data.planning.LabelKind
import com.fernandocorreia.loci.core.data.planning.LabelOrigin
import com.fernandocorreia.loci.core.data.planning.TravelLabel
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.planning.AccessChange
import com.fernandocorreia.loci.core.domain.planning.AccessDraft
import com.fernandocorreia.loci.core.domain.planning.AccessNeeds
import com.fernandocorreia.loci.core.domain.planning.TravelProfileDraft
import com.fernandocorreia.loci.feature.settings.R
import com.fernandocorreia.loci.feature.settings.refused
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class TravelProfileViewModelTest {
    private val profiles = FakeTravelProfiles()
    private val labels = FakeLabels()

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun aNewOneStartsWithTheDefaultsAndIsCreated() {
        val viewModel = open(null)
        assertEquals(TravelProfileDraft(), viewModel.state.value.draft)
        assertFalse(viewModel.state.value.isDefaultLocked)
        viewModel.name.setTextAndPlaceCursorAtEnd("Porto")
        viewModel.edit { it.copy(isDefault = true) }
        viewModel.save()
        assertEquals(listOf<Any>(TravelProfileDraft("Porto", isDefault = true)), profiles.sent)
        assertTrue(viewModel.state.value.isDone)
        viewModel.save()
        assertEquals(1, profiles.sent.size)
    }

    @Test
    fun aStoredOneIsUpdated() {
        val viewModel = open("p2")
        assertEquals("Weekend", viewModel.name.text.toString())
        viewModel.edit { it.copy(search = it.search.copy(dogFriendly = true)) }
        viewModel.save()
        val search = WEEKEND.draft.search.copy(dogFriendly = true)
        assertEquals(listOf<Any>("p2" to WEEKEND.draft.copy(search = search)), profiles.sent)
    }

    @Test
    fun theDefaultOneCannotBeSwitchedOff() {
        assertTrue(open("p1").state.value.isDefaultLocked)
        assertFalse(open("p2").state.value.isDefaultLocked)
    }

    @Test
    fun offersOnlyWhatAProfileCanLink() {
        val custom = TravelLabel("i3", "Tiles", origin = LabelOrigin.Own)
        val off = TravelLabel("i4", "Opera", isActive = false)
        labels.lists = labels.lists + (LabelKind.Interest to listOf(JAZZ, custom, off))
        val state = open(null).state.value
        assertEquals(listOf(JAZZ), state.interests)
        assertEquals(listOf(SLOW), state.tags, "built-in tags are refused")
    }

    @Test
    fun withoutTheChoicesTheFormStillOpens() {
        labels.onList = { refused(ApiError.Kind.Offline) }
        val state = open("p2").state.value
        assertEquals(WEEKEND.draft, state.draft)
        assertTrue(state.interests.isEmpty() && state.tags.isEmpty())
    }

    @Test
    fun aRefusalKeepsTheFormAndSaysWhy() {
        val viewModel = open("p2")
        viewModel.name.setTextAndPlaceCursorAtEnd("Everyday")
        val sentences =
            mapOf(
                ApiError.Kind.Conflict to R.string.profile_name_taken,
                ApiError.Kind.NotFound to R.string.profile_links_refused,
                ApiError.Kind.Other to R.string.travel_profile_save_failed,
                ApiError.Kind.Offline to DesignR.string.error_offline,
            )
        for ((kind, sentence) in sentences) {
            profiles.answer = { refused(kind, "profile name already exists: conflict") }
            viewModel.save()
            val state = viewModel.state.value
            assertEquals(Message(UiText.Resource(sentence), isError = true), state.message)
            assertFalse(state.isDone || state.isSaving)
        }
        assertEquals("Everyday", viewModel.name.text.toString())
        profiles.answer = { ApiResult.Ok(Unit) }
        viewModel.save()
        assertTrue(viewModel.state.value.isDone)
    }

    @Test
    fun savesOnceAtATime() {
        val reply = CompletableDeferred<ApiResult<Unit>>()
        profiles.answer = { reply.await() }
        val viewModel = open("p2")
        viewModel.save()
        viewModel.save()
        assertTrue(viewModel.state.value.isSaving)
        assertEquals(1, profiles.sent.size)
        reply.complete(ApiResult.Ok(Unit))
        assertTrue(viewModel.state.value.isDone)
    }

    @Test
    fun notesAreSentOnlyWithConsent() {
        val viewModel = open(null)
        viewModel.notes.setTextAndPlaceCursorAtEnd("A firm seat")
        viewModel.save()
        assertEquals(AccessChange.None, (profiles.sent.last() as TravelProfileDraft).access.change)
        val agreed = open(null)
        agreed.edit { it.copy(access = it.access.copy(hasConsent = true)) }
        agreed.notes.setTextAndPlaceCursorAtEnd("A firm seat")
        agreed.save()
        val change = AccessChange.Save(AccessNeeds(notes = "A firm seat"), withConsent = true)
        assertEquals(change, (profiles.sent.last() as TravelProfileDraft).access.change)
    }

    @Test
    fun deletingTheNeedsEmptiesTheNotesToo() {
        val needs = AccessNeeds(notes = "A firm seat")
        profiles.list = listOf(WEEKEND.copy(draft = WEEKEND.draft.copy(access = AccessDraft.of(needs))))
        val viewModel = open("p2")
        assertEquals("A firm seat", viewModel.notes.text.toString())
        viewModel.deleteAccess()
        assertEquals("", viewModel.notes.text.toString())
        viewModel.save()
        val (_, draft) = profiles.sent.last() as Pair<*, *>
        assertEquals(AccessChange.Delete, (draft as TravelProfileDraft).access.change)
    }

    @Test
    fun aFormThatDidNotLoadSavesNothingAndCanBeTriedAgain() {
        profiles.onList = { refused(ApiError.Kind.Other, "error fetching user preference profiles") }
        val viewModel = open("p2")
        assertEquals(UiText.Resource(R.string.profiles_load_failed), viewModel.state.value.problem)
        viewModel.save()
        assertTrue(profiles.sent.isEmpty())
        profiles.onList = { ApiResult.Ok(listOf(EVERYDAY)) }
        viewModel.load()
        assertEquals(UiText.Resource(R.string.profile_gone), viewModel.state.value.problem)
        profiles.onList = { ApiResult.Ok(listOf(WEEKEND)) }
        viewModel.load()
        assertNull(viewModel.state.value.problem)
        assertEquals(WEEKEND, viewModel.state.value.profile)
    }

    private fun open(id: String?) = TravelProfileViewModel(id, profiles, labels)
}
