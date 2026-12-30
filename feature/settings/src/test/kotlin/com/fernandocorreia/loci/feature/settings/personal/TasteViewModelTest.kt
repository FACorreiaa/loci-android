package com.fernandocorreia.loci.feature.settings.personal

import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.learning.Personalisation
import com.fernandocorreia.loci.core.data.learning.Taste
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.feature.settings.R
import com.fernandocorreia.loci.feature.settings.refused
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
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
class TasteViewModelTest {
    private val taste = FakeTaste()
    private val viewModel by lazy { TasteViewModel(taste) }
    private val state
        get() = viewModel.state.value

    private val off = Personalisation(isOn = false, contributes = false)
    private val on = Personalisation(isOn = true, contributes = false)
    private val both = Personalisation(isOn = true, contributes = true)

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun showsTheSwitchesAndWhatWasLearned() {
        assertEquals(on, state.switches)
        assertEquals(LEARNED, state.taste)
        assertNull(state.problem)
    }

    @Test
    fun aPageThatDidNotLoadShowsNoSwitches() {
        taste.onTaste = { refused(ApiError.Kind.Other, "error: SQLSTATE 42P01") }
        assertNull(state.switches)
        assertEquals(UiText.Resource(R.string.taste_load_failed), state.problem)
        taste.onTaste = { ApiResult.Ok(Taste()) }
        viewModel.load()
        assertNull(state.problem)
        assertEquals(on, state.switches)
    }

    @Test
    fun aSwitchFlipsBeforeTheAnswer() {
        assertEquals(on, state.switches)
        val reply = CompletableDeferred<ApiResult<Unit>>()
        taste.answer = { reply.await() }
        viewModel.choose(off)
        assertEquals(off, state.switches)
        reply.complete(ApiResult.Ok(Unit))
        assertEquals(off, state.switches)
        assertEquals(off, taste.kept)
    }

    /** Two saves at once could land in the wrong order, and each writes both switches. */
    @Test
    fun oneSaveAtATimeAndTheLastChoiceWins() {
        assertEquals(on, state.switches)
        val replies = List(2) { CompletableDeferred<ApiResult<Unit>>() }
        taste.answer = { replies[taste.sent.size - 1].await() }
        viewModel.choose(off)
        viewModel.choose(on)
        viewModel.choose(both)
        assertEquals(listOf<Any>(off), taste.sent)
        replies[0].complete(ApiResult.Ok(Unit))
        assertEquals(listOf<Any>(off, both), taste.sent)
        assertEquals(both, state.switches)
        replies[1].complete(ApiResult.Ok(Unit))
        assertEquals(both, state.switches)
        assertEquals(both, taste.kept)
    }

    /** What is on the screen equals what was stored before, but no longer what is stored now. */
    @Test
    fun flippingThereAndBackSendsBoth() {
        assertEquals(on, state.switches)
        val reply = CompletableDeferred<ApiResult<Unit>>()
        taste.answer = { if (taste.sent.size == 1) reply.await() else ApiResult.Ok(Unit) }
        viewModel.choose(off)
        viewModel.choose(on)
        reply.complete(ApiResult.Ok(Unit))
        assertEquals(listOf<Any>(off, on), taste.sent)
        assertEquals(on, taste.kept)
    }

    @Test
    fun theLastChoiceIsSavedWhenThePageCloses() {
        assertEquals(on, state.switches)
        val reply = CompletableDeferred<ApiResult<Unit>>()
        taste.answer = { if (taste.sent.size == 1) reply.await() else ApiResult.Ok(Unit) }
        viewModel.choose(both)
        viewModel.choose(off)
        viewModel.viewModelScope.cancel()
        reply.complete(ApiResult.Ok(Unit))
        assertEquals(off, taste.kept)
    }

    @Test
    fun aRefusedSaveShowsWhatTheServerHas() {
        assertEquals(on, state.switches)
        taste.answer = { refused(ApiError.Kind.Other, "error: SQLSTATE 23503") }
        viewModel.choose(off)
        assertEquals(on, state.switches)
        assertEquals(Message(UiText.Resource(R.string.taste_save_failed), isError = true), state.message)
        taste.answer = { ApiResult.Ok(Unit) }
        viewModel.choose(off)
        assertNull(state.message)
        assertEquals(off, state.switches)
    }

    /** The answer was lost, the save was not. */
    @Test
    fun aSaveWithoutAnAnswerMayHaveWorked() {
        assertEquals(on, state.switches)
        taste.answer = {
            taste.kept = off
            refused(ApiError.Kind.Offline)
        }
        viewModel.choose(off)
        assertEquals(off, state.switches)
        assertNull(state.message)
    }

    @Test
    fun offlineTheSwitchesGoBack() {
        assertEquals(on, state.switches)
        taste.answer = { refused(ApiError.Kind.Offline) }
        taste.onRead = { refused(ApiError.Kind.Offline) }
        viewModel.choose(off)
        assertEquals(on, state.switches)
        assertEquals(Message(UiText.Resource(DesignR.string.error_offline), isError = true), state.message)
    }

    @Test
    fun aResetAsksFirst() {
        assertEquals(LEARNED, state.taste)
        viewModel.askToReset()
        assertTrue(state.asksToReset)
        viewModel.cancelReset()
        assertFalse(state.asksToReset)
        assertTrue(taste.sent.isEmpty())
    }

    @Test
    fun aResetLeavesNothing() {
        assertEquals(LEARNED, state.taste)
        val reply = CompletableDeferred<ApiResult<Unit>>()
        taste.answer = { reply.await() }
        viewModel.askToReset()
        viewModel.reset()
        viewModel.reset()
        assertFalse(state.asksToReset)
        assertTrue(state.isResetting)
        reply.complete(ApiResult.Ok(Unit))
        assertFalse(state.isResetting)
        assertEquals(Taste(), state.taste)
        assertEquals(listOf<Any>("reset"), taste.sent)
    }

    @Test
    fun aRefusedResetKeepsWhatWasLearned() {
        assertEquals(LEARNED, state.taste)
        taste.answer = { refused(ApiError.Kind.Other, "error: SQLSTATE 40001") }
        viewModel.reset()
        assertEquals(LEARNED, state.taste)
        assertEquals(Message(UiText.Resource(R.string.taste_reset_failed), isError = true), state.message)
    }
}
