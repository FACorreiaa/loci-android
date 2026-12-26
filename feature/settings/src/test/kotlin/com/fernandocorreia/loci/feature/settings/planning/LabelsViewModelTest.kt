package com.fernandocorreia.loci.feature.settings.planning

import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import com.fernandocorreia.loci.core.data.planning.LabelKind
import com.fernandocorreia.loci.core.data.planning.LabelText
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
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
import org.junit.jupiter.api.Assertions.assertNotNull
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class LabelsViewModelTest {
    private val labels = FakeLabels()
    private val interests by lazy { LabelsViewModel(LabelKind.Interest, labels) }
    private val tags by lazy { LabelsViewModel(LabelKind.Tag, labels) }

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun aSwitchFlipsAtOnceAndBackWhenRefused() {
        val reply = CompletableDeferred<ApiResult<Unit>>()
        assertEquals(listOf(SLOW, VEGAN), tags.state.value.rows)
        labels.answer = { reply.await() }
        tags.switch(VEGAN, isOn = true)
        tags.switch(VEGAN, isOn = false)
        assertEquals(listOf<Any>(VEGAN.copy(isActive = true)), labels.sent)
        assertEquals(listOf(true, true), tags.state.value.rows?.map { it.isActive })
        reply.complete(refused(ApiError.Kind.Other, "database error updating global tag setting"))
        assertEquals(listOf(SLOW, VEGAN), tags.state.value.rows)
        assertEquals(problem(R.string.tag_save_failed), tags.state.value.message)
        labels.answer = { ApiResult.Ok(Unit) }
        tags.switch(VEGAN, isOn = true)
        assertNull(tags.state.value.message)
        assertTrue(tags.state.value.switching.isEmpty())
    }

    @Test
    fun aNewTagHasATypeAndShowsInTheList() {
        tags.open(null)
        assertEquals("preference", tags.type.text.toString())
        tags.save()
        assertTrue(labels.sent.isEmpty(), "it needs a name")
        tags.name.setTextAndPlaceCursorAtEnd(" Night owl ")
        tags.type.setTextAndPlaceCursorAtEnd("")
        tags.save()
        assertTrue(labels.sent.isEmpty(), "it needs a type")
        tags.type.setTextAndPlaceCursorAtEnd("vibe")
        tags.save()
        assertEquals(listOf<Any>(LabelText("Night owl", "", "vibe")), labels.sent)
        assertNull(tags.state.value.editor)
        assertEquals(listOf("Slow mornings", "Vegan", "Night owl"), tags.state.value.rows?.map { it.name })
    }

    @Test
    fun anInterestIsRenamedAndDeleted() {
        interests.open(JAZZ)
        assertEquals("Live, late and small", interests.description.text.toString())
        interests.name.setTextAndPlaceCursorAtEnd("Fado")
        interests.save()
        assertEquals(listOf<Any>(JAZZ.copy(name = "Fado")), labels.sent)
        assertNull(interests.state.value.editor)
        interests.open(interests.state.value.rows?.first())
        interests.delete()
        assertEquals(listOf(MUSEUMS), interests.state.value.rows)
    }

    @Test
    fun aNameThatIsThereIsNotSent() {
        interests.open(JAZZ)
        interests.name.setTextAndPlaceCursorAtEnd("museums")
        interests.save()
        assertTrue(labels.sent.isEmpty())
        assertEquals(problem(R.string.label_name_taken), interests.state.value.editor?.message)
        interests.name.setTextAndPlaceCursorAtEnd("JAZZ")
        interests.save()
        assertNull(interests.state.value.editor, "its own name is no other")
    }

    @Test
    fun aBuiltInInterestSaysSoWhenTheServerIgnoresTheChange() {
        labels.ignoresNames = true
        interests.open(MUSEUMS)
        interests.name.setTextAndPlaceCursorAtEnd("Galleries")
        interests.save()
        assertEquals(problem(R.string.label_built_in), interests.state.value.editor?.message)
        labels.answer = { refused(ApiError.Kind.NotFound, "interest association not found") }
        interests.delete()
        assertEquals(problem(R.string.label_built_in), interests.state.value.editor?.message)
        assertEquals(listOf(JAZZ, MUSEUMS), interests.state.value.rows)
    }

    @Test
    fun aRefusalKeepsTheFormOpenWithOurSentence() {
        labels.answer = { refused(ApiError.Kind.Other, "duplicate key value violates unique constraint") }
        tags.open(null)
        tags.name.setTextAndPlaceCursorAtEnd("Night owl")
        tags.save()
        assertEquals(problem(R.string.tag_create_failed), tags.state.value.editor?.message)
        assertEquals("Night owl", tags.name.text.toString())
        tags.open(SLOW)
        tags.delete()
        assertEquals(problem(R.string.tag_delete_failed), tags.state.value.editor?.message)
        tags.close()
        assertNull(tags.state.value.editor)
    }

    @Test
    fun theFormStaysWhileItIsBeingSaved() {
        val reply = CompletableDeferred<ApiResult<Unit>>()
        labels.answer = { reply.await() }
        interests.open(JAZZ)
        interests.save()
        interests.save()
        interests.close()
        assertNotNull(interests.state.value.editor)
        assertEquals(1, labels.sent.size)
        reply.complete(ApiResult.Ok(Unit))
        assertNull(interests.state.value.editor)
    }

    @Test
    fun aListThatDidNotLoadCanBeTriedAgain() {
        labels.onList = { refused(ApiError.Kind.Other, "database error reading interests") }
        assertEquals(UiText.Resource(R.string.interests_load_failed), interests.state.value.problem)
        assertNull(interests.state.value.rows)
        labels.onList = { ApiResult.Ok(emptyList()) }
        interests.load()
        assertNull(interests.state.value.problem)
        assertEquals(emptyList<Any>(), interests.state.value.rows)
    }

    private fun problem(sentence: Int) = Message(UiText.Resource(sentence), isError = true)
}
