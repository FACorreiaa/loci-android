package com.fernandocorreia.loci.feature.settings.personal

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.designsystem.component.EmptyState
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.PageCenter
import com.fernandocorreia.loci.core.designsystem.component.PageColumn
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.feature.settings.NotLoaded
import com.fernandocorreia.loci.feature.settings.R
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** What Lugarly keeps an eye on for the person. New ones are asked for in a conversation. */
@Composable
public fun StandingTasksScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    StandingTasksRoute(onBack, modifier)
}

@Composable
private fun StandingTasksRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: StandingTasksViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    StandingTasksContent(state, viewModel::stop, viewModel::refresh, onBack, modifier)
}

@Composable
internal fun StandingTasksContent(
    state: StandingTasksState,
    onStop: (String) -> Unit,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = state.rows
    LociPage(stringResource(R.string.page_standing_tasks), modifier, onBack) { padding ->
        when {
            rows == null -> NotLoaded(state.problem, onRetry, padding)
            rows.isEmpty() ->
                PageCenter(padding) {
                    EmptyState(
                        stringResource(R.string.tasks_empty),
                        message = stringResource(R.string.tasks_empty_hint),
                    )
                }
            else ->
                PageColumn(padding) {
                    FormMessage(state.message)
                    LociGroup(footer = stringResource(R.string.tasks_limit)) {
                        rows.forEach { Task(it, isBusy = state.isBusy, onStop) }
                    }
                }
        }
    }
}

@Composable
private fun Task(row: StandingTaskRow, isBusy: Boolean, onStop: (String) -> Unit) {
    val task = row.task
    val spoken = stringResource(R.string.task_stop_spoken, task.title)
    Row(
        Modifier.fillMaxWidth().padding(horizontal = LociTheme.spacing.lg, vertical = LociTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(LociTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f).semantics(mergeDescendants = true) {}) {
            Text(task.title, style = MaterialTheme.typography.bodyLarge)
            Detail(task.schedule)
            Detail(task.spec, maxLines = 2)
            row.nextRun?.let { Detail(words(it)) }
        }
        TextButton({ onStop(task.id) }, Modifier.semantics { contentDescription = spoken }, enabled = !isBusy) {
            if (isBusy) Text(stringResource(R.string.task_stop))
            else Text(stringResource(R.string.task_stop), color = LociTheme.colors.destructive)
        }
    }
}

/** What it does each time can be a page long: [maxLines] of it are enough to know it by. */
@Composable
private fun Detail(text: String, maxLines: Int = Int.MAX_VALUE) {
    if (text.isEmpty()) return
    Text(
        text,
        style = MaterialTheme.typography.bodySmall,
        color = LociTheme.colors.mutedForeground,
        maxLines = maxLines,
        overflow = TextOverflow.Ellipsis,
    )
}

@Composable
private fun words(nextRun: NextRun): String =
    when (nextRun) {
        is NextRun.At -> stringResource(R.string.task_next_run, dateAndTime(nextRun.time))
        NextRun.Due -> stringResource(R.string.task_due)
        NextRun.Paused -> stringResource(R.string.task_paused)
    }

@Composable
private fun dateAndTime(time: LocalDateTime): String {
    val locale = LocalConfiguration.current.locales[0]
    return DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale).format(time)
}
