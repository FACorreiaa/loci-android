package com.fernandocorreia.loci.feature.settings.personal

import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.feature.settings.R
import com.fernandocorreia.loci.feature.settings.refused
import java.time.Clock
import java.time.LocalDateTime
import java.time.ZoneId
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

/** iOS's `StandingTasksStoreTests`; how the list is asked for is in `StandingTaskRepositoryTest`. */
@OptIn(ExperimentalCoroutinesApi::class)
class StandingTasksViewModelTest {
    private val tasks = FakeStandingTasks()
    private val clock = Clock.fixed(NOW, ZoneId.of("Asia/Tokyo"))
    private val viewModel by lazy { StandingTasksViewModel(tasks, clock).also { it.refresh() } }
    private val state
        get() = viewModel.state.value

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun showsWhenEachRunsNextInThePhonesZone() {
        tasks.list = listOf(RAIN, STRIKES, RAIN.copy(id = "w3", nextRun = NOW), RAIN.copy(id = "w4", nextRun = null))
        val runs = listOf(NextRun.At(LocalDateTime.of(2026, 12, 31, 17, 0)), NextRun.Paused, NextRun.Due, null)
        assertEquals(runs, state.rows?.map { it.nextRun })
        assertEquals("Rain in Lisbon", state.rows?.first()?.task?.title)
    }

    @Test
    fun stoppingRemovesTheRow() {
        assertEquals(2, state.rows?.size)
        viewModel.stop("w1")
        assertEquals(listOf("w2"), state.rows?.map { it.task.id })
        assertEquals(listOf("w1"), tasks.sent)
    }

    @Test
    fun stoppingOneAlreadyGoneStillRemovesIt() {
        assertEquals(2, state.rows?.size)
        tasks.list = listOf(STRIKES)
        tasks.answer = { refused(ApiError.Kind.NotFound) }
        viewModel.stop("w1")
        assertEquals(listOf("w2"), state.rows?.map { it.task.id })
        assertNull(state.message)
    }

    @Test
    fun aRefusalKeepsTheRowAndSaysWhy() {
        assertEquals(2, state.rows?.size)
        tasks.answer = { refused(ApiError.Kind.Other, "standing tasks are unavailable right now") }
        viewModel.stop("w1")
        assertEquals(2, state.rows?.size)
        assertEquals(Message(UiText.Resource(R.string.task_stop_failed), isError = true), state.message)
        tasks.answer = { refused(ApiError.Kind.Offline) }
        viewModel.stop("w1")
        assertEquals(Message(UiText.Resource(DesignR.string.error_offline), isError = true), state.message)
    }

    @Test
    fun oneAtATime() {
        assertEquals(2, state.rows?.size)
        val reply = CompletableDeferred<ApiResult<Unit>>()
        tasks.answer = { reply.await() }
        viewModel.stop("w1")
        assertTrue(state.isBusy)
        viewModel.stop("w2")
        reply.complete(ApiResult.Ok(Unit))
        assertFalse(state.isBusy)
        assertEquals(listOf("w1"), tasks.sent)
    }

    /** iOS shows an empty list here, which reads as "you have none". */
    @Test
    fun aListThatNeverLoadedIsNotEmpty() {
        tasks.onList = { refused(ApiError.Kind.Other) }
        assertNull(state.rows)
        assertEquals(UiText.Resource(R.string.tasks_load_failed), state.problem)
        tasks.onList = { ApiResult.Ok(emptyList()) }
        viewModel.refresh()
        assertNull(state.problem)
        assertEquals(emptyList<Any>(), state.rows)
    }

    /** "No standing tasks" is a claim, and an old answer does not carry it. */
    @Test
    fun anEmptyListThatDoesNotLoadAgainSaysWhy() {
        tasks.list = emptyList()
        assertEquals(emptyList<Any>(), state.rows)
        tasks.onList = { refused(ApiError.Kind.Offline) }
        viewModel.refresh()
        assertNull(state.rows)
        assertEquals(UiText.Resource(DesignR.string.error_offline), state.problem)
    }

    @Test
    fun aListThatDoesNotLoadAgainStaysAndSaysSo() {
        assertEquals(2, state.rows?.size)
        tasks.onList = { refused(ApiError.Kind.Offline) }
        viewModel.refresh()
        assertEquals(2, state.rows?.size)
        assertEquals(Message(UiText.Resource(DesignR.string.error_offline), isError = true), state.message)
    }
}
