package com.fernandocorreia.loci.feature.settings.personal

import com.fernandocorreia.loci.core.data.learning.Memory
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.feature.settings.R
import com.fernandocorreia.loci.feature.settings.refused
import java.time.Clock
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
class MemoryViewModelTest {
    private val memory = FakeMemory()
    private val viewModel by lazy { MemoryViewModel(memory, Clock.systemUTC()).also { it.refresh() } }
    private val state
        get() = viewModel.state.value

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun aTraitIsForgottenAfterAsking() {
        assertEquals(memory.memory, state.memory)
        viewModel.ask(MUSEUM)
        assertEquals(MUSEUM, state.asksAbout)
        viewModel.cancel()
        assertNull(state.asksAbout)
        assertTrue(memory.sent.isEmpty())
        viewModel.ask(MUSEUM)
        memory.memory = Memory(isLearning = true, listOf(NIGHTCLUB))
        viewModel.forgetTrait()
        assertNull(state.asksAbout)
        assertEquals(listOf("trait museum"), memory.sent)
        assertEquals(listOf(NIGHTCLUB), state.memory?.traits)
    }

    /** Below two actions the server drops the trait, so the page shows what the server says and not one row less. */
    @Test
    fun forgettingAnActionCanTakeTheTraitWithIt() {
        assertEquals(2, state.memory?.traits?.size)
        memory.memory = Memory(isLearning = true, listOf(NIGHTCLUB))
        viewModel.forgetAction("f1")
        assertEquals(listOf("action f1"), memory.sent)
        assertEquals(listOf(NIGHTCLUB), state.memory?.traits)
    }

    @Test
    fun oneAtATime() {
        assertEquals(2, state.memory?.traits?.size)
        val reply = CompletableDeferred<ApiResult<Unit>>()
        memory.answer = { reply.await() }
        viewModel.forgetAction("f1")
        assertTrue(state.isBusy)
        viewModel.forgetAction("f2")
        reply.complete(ApiResult.Ok(Unit))
        assertFalse(state.isBusy)
        assertEquals(listOf("action f1"), memory.sent)
    }

    @Test
    fun anActionThatIsAlreadyGoneIsForgotten() {
        assertEquals(2, state.memory?.traits?.size)
        memory.answer = { refused(ApiError.Kind.NotFound, "evidence not found") }
        viewModel.forgetAction("f1")
        assertNull(state.message)
    }

    @Test
    fun aRefusalShowsOurSentence() {
        assertEquals(2, state.memory?.traits?.size)
        memory.answer = { refused(ApiError.Kind.Other, "failed to forget evidence") }
        viewModel.forgetAction("f1")
        assertEquals(Message(UiText.Resource(R.string.memory_forget_failed), isError = true), state.message)
        assertEquals(2, state.memory?.traits?.size)
    }

    @Test
    fun aListThatNeverLoadedCanBeTriedAgain() {
        memory.onRead = { refused(ApiError.Kind.Other, "failed to read memory") }
        assertNull(state.memory)
        assertEquals(UiText.Resource(R.string.memory_load_failed), state.problem)
        memory.onRead = { ApiResult.Ok(memory.memory) }
        viewModel.refresh()
        assertNull(state.problem)
        assertEquals(2, state.memory?.traits?.size)
    }

    /** It was forgotten, but the rows on the screen are old: say so. */
    @Test
    fun aListThatDoesNotLoadAgainStaysAndSaysSo() {
        assertEquals(2, state.memory?.traits?.size)
        memory.onRead = { refused(ApiError.Kind.Offline) }
        viewModel.forgetAction("f1")
        assertEquals(2, state.memory?.traits?.size)
        assertEquals(Message(UiText.Resource(DesignR.string.error_offline), isError = true), state.message)
    }

    /** "Nothing remembered" is a claim, and an old answer does not carry it. */
    @Test
    fun anEmptyPageThatDoesNotLoadAgainSaysWhy() {
        memory.memory = Memory(isLearning = true, emptyList())
        assertEquals(memory.memory, state.memory)
        memory.onRead = { refused(ApiError.Kind.Offline) }
        viewModel.refresh()
        assertNull(state.memory)
        assertEquals(UiText.Resource(DesignR.string.error_offline), state.problem)
    }
}
