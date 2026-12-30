package com.fernandocorreia.loci.feature.settings.personal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.tasks.StandingTask
import com.fernandocorreia.loci.core.data.tasks.StandingTaskRepository
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.feature.settings.R
import com.fernandocorreia.loci.feature.settings.planning.orGone
import com.fernandocorreia.loci.feature.settings.toOwnText
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal sealed interface NextRun {
    /** In the phone's zone. */
    data class At(val time: LocalDateTime) : NextRun

    /** Its time has come. The server looks every minute. */
    data object Due : NextRun

    data object Paused : NextRun
}

/** [nextRun] null when the server did not say. */
internal data class StandingTaskRow(val task: StandingTask, val nextRun: NextRun?)

internal data class StandingTasksState(
    /** Null until they are loaded. */
    val rows: List<StandingTaskRow>? = null,
    /** Why they could not be loaded. */
    val problem: UiText? = null,
    val isBusy: Boolean = false,
    val message: Message? = null,
)

@HiltViewModel
internal class StandingTasksViewModel
@Inject
constructor(private val tasks: StandingTaskRepository, private val clock: Clock) : ViewModel() {
    private val current = MutableStateFlow(StandingTasksState())
    val state: StateFlow<StandingTasksState> = current.asStateFlow()

    /** Also when the person comes back to the page. What is on screen stays until the answer is here. */
    fun refresh() {
        current.update { it.copy(problem = null) }
        viewModelScope.launch { reload()?.let { problem -> current.update { it.copy(message = refusal(problem)) } } }
    }

    /** The list is read again either way: a call that got no answer may have worked. */
    fun stop(id: String) {
        if (current.value.isBusy) return
        current.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            val refused = (tasks.stop(id).orGone() as? ApiResult.Err)?.error?.toOwnText(R.string.task_stop_failed)
            val problem = reload().let { refused ?: it }
            current.update { it.copy(isBusy = false, message = problem?.let(::refusal)) }
        }
    }

    /** Says why what is on screen stayed as it was. */
    private suspend fun reload(): UiText? =
        when (val reply = tasks.tasks()) {
            is ApiResult.Ok -> {
                current.update { it.copy(rows = reply.value.map(::row), problem = null) }
                null
            }
            is ApiResult.Err -> {
                val sentence =
                    reply.error.toOwnText(R.string.tasks_load_failed) ?: UiText.Resource(R.string.tasks_load_failed)
                val isEmpty = current.value.rows.isNullOrEmpty()
                // "No standing tasks" is a claim, and an old answer does not carry it.
                if (isEmpty) current.update { it.copy(rows = null, problem = sentence) }
                sentence.takeUnless { isEmpty }
            }
        }

    private fun row(task: StandingTask): StandingTaskRow {
        val next = task.nextRun
        val nextRun =
            when {
                !task.isOn -> NextRun.Paused
                next == null -> null
                next.isAfter(clock.instant()) -> NextRun.At(LocalDateTime.ofInstant(next, clock.zone))
                else -> NextRun.Due
            }
        return StandingTaskRow(task, nextRun)
    }
}
