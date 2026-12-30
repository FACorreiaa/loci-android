package com.fernandocorreia.loci.feature.settings.personal

import androidx.annotation.StringRes
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.data.learning.ActionKind
import com.fernandocorreia.loci.core.data.learning.RememberedAction
import com.fernandocorreia.loci.core.data.learning.RememberedTrait
import com.fernandocorreia.loci.core.designsystem.component.EmptyState
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociConfirmDialog
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.LociRow
import com.fernandocorreia.loci.core.designsystem.component.PageCenter
import com.fernandocorreia.loci.core.designsystem.component.PageColumn
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.feature.settings.NotLoaded
import com.fernandocorreia.loci.feature.settings.R
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

/** What Lugarly has learned about the person, with what taught it. Each of it can be forgotten. */
@Composable
public fun MemoryScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    MemoryRoute(onBack, modifier)
}

@Composable
private fun MemoryRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MemoryViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    val actions = MemoryActions(viewModel::ask, viewModel::forgetTrait, viewModel::cancel, viewModel::forgetAction)
    MemoryContent(state, viewModel.zone, actions, viewModel::refresh, onBack, modifier)
}

internal class MemoryActions(
    val onAsk: (RememberedTrait) -> Unit,
    /** The trait that was asked about. */
    val onForgetTrait: () -> Unit,
    val onCancel: () -> Unit,
    val onForgetAction: (String) -> Unit,
)

@Composable
internal fun MemoryContent(
    state: MemoryState,
    zone: ZoneId,
    actions: MemoryActions,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val memory = state.memory
    LociPage(stringResource(R.string.page_memory), modifier, onBack) { padding ->
        when {
            memory == null -> NotLoaded(state.problem, onRetry, padding)
            memory.traits.isEmpty() -> PageCenter(padding) { Nothing(memory.isLearning) }
            else ->
                PageColumn(padding) {
                    FormMessage(state.message)
                    if (!memory.isLearning) LociGroup { LociRow(stringResource(R.string.memory_off)) }
                    memory.traits.forEach { trait -> Trait(trait, zone, isBusy = state.isBusy, actions) }
                }
        }
    }
    state.asksAbout?.let { trait ->
        LociConfirmDialog(
            stringResource(R.string.memory_forget_title, trait.label),
            stringResource(R.string.memory_forget_hint),
            confirm = stringResource(R.string.memory_forget),
            onConfirm = actions.onForgetTrait,
            onCancel = actions.onCancel,
        )
    }
}

/** With learning off, saving more places changes nothing. */
@Composable
private fun Nothing(isLearning: Boolean) {
    val hint = if (isLearning) R.string.memory_empty_hint else R.string.memory_empty_off
    EmptyState(stringResource(R.string.memory_empty), message = stringResource(hint))
}

/** There can be hundreds of actions: a few show, and a line brings the rest. */
@Composable
private fun Trait(trait: RememberedTrait, zone: ZoneId, isBusy: Boolean, actions: MemoryActions) {
    var showsAll by rememberSaveable(trait.key) { mutableStateOf(false) }
    val shown = if (showsAll) trait.actions else trait.actions.take(FEW)
    val leaning = stringResource(leaning(trait.score))
    val signals = pluralStringResource(R.plurals.memory_signals, trait.count, trait.count)
    LociGroup {
        LociRow(trait.label, subtitle = "$leaning · $signals") {
            ForgetAction(trait.label, isEnabled = !isBusy) { actions.onAsk(trait) }
        }
        HorizontalDivider(color = LociTheme.colors.border)
        if (shown.isEmpty()) LociRow(stringResource(R.string.memory_no_actions))
        shown.forEach { action -> Action(action, zone, isBusy, actions.onForgetAction) }
        if (shown.size < trait.actions.size) {
            LociRow(stringResource(R.string.memory_show_all, trait.actions.size), onClick = { showsAll = true })
        }
    }
}

@Composable
private fun Action(action: RememberedAction, zone: ZoneId, isBusy: Boolean, onForget: (String) -> Unit) {
    val place = action.place.ifEmpty { stringResource(R.string.memory_place_unknown) }
    val about = listOf(action.kind?.let { stringResource(it.label) }, action.city, action.at?.let { date(it, zone) })
    LociRow(place, subtitle = about.filterNot { it.isNullOrEmpty() }.joinToString(" · ").ifEmpty { null }) {
        ForgetAction(place, isEnabled = !isBusy) { onForget(action.id) }
    }
}

@Composable
private fun ForgetAction(what: String, isEnabled: Boolean, onClick: () -> Unit) {
    val spoken = stringResource(R.string.memory_forget_spoken, what)
    TextButton(onClick, Modifier.semantics { contentDescription = spoken }, enabled = isEnabled) {
        // Only in its own colour while it can be tapped.
        if (isEnabled) Text(stringResource(R.string.memory_forget), color = LociTheme.colors.destructive)
        else Text(stringResource(R.string.memory_forget))
    }
}

@Composable
private fun date(at: Instant, zone: ZoneId): String {
    val locale = LocalConfiguration.current.locales[0]
    return DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(at.atZone(zone))
}

private const val FEW = 5

@get:StringRes
private val ActionKind.label: Int
    get() =
        when (this) {
            ActionKind.Saved -> R.string.action_saved
            ActionKind.Favorited -> R.string.action_favorited
            ActionKind.Visited -> R.string.action_visited
            ActionKind.Skipped -> R.string.action_skipped
            ActionKind.Reordered -> R.string.action_reordered
            ActionKind.Exported -> R.string.action_exported
        }
