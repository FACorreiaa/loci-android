package com.fernandocorreia.loci.feature.settings.personal

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.data.learning.Personalisation
import com.fernandocorreia.loci.core.data.learning.Taste
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociButtonStyle
import com.fernandocorreia.loci.core.designsystem.component.LociConfirmDialog
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.LociRow
import com.fernandocorreia.loci.core.designsystem.component.LociSwitchRow
import com.fernandocorreia.loci.core.designsystem.component.PageColumn
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.feature.settings.NotLoaded
import com.fernandocorreia.loci.feature.settings.R

/** Whether Lugarly learns from the person, and what it has learned. */
@Composable
public fun TasteScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    TasteRoute(onBack, modifier)
}

@Composable
private fun TasteRoute(onBack: () -> Unit, modifier: Modifier = Modifier, viewModel: TasteViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val actions =
        TasteActions(viewModel::choose, viewModel::askToReset, viewModel::reset, onCancel = viewModel::cancelReset)
    TasteContent(state, actions, viewModel::load, onBack, modifier)
}

internal class TasteActions(
    val onChoose: (Personalisation) -> Unit,
    val onAskToReset: () -> Unit,
    val onReset: () -> Unit,
    val onCancel: () -> Unit,
)

@Composable
internal fun TasteContent(
    state: TasteState,
    actions: TasteActions,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val switches = state.switches
    LociPage(stringResource(R.string.page_taste), modifier, onBack) { padding ->
        if (switches == null) {
            NotLoaded(state.problem, onRetry, padding)
        } else {
            PageColumn(padding) {
                FormMessage(state.message)
                LociGroup(footer = stringResource(R.string.taste_hint)) { Switches(switches, actions.onChoose) }
                Learned(state.taste)
                LociButton(
                    stringResource(R.string.taste_reset),
                    actions.onAskToReset,
                    style = LociButtonStyle.Danger,
                    isLoading = state.isResetting,
                )
            }
        }
    }
    if (state.asksToReset) {
        LociConfirmDialog(
            stringResource(R.string.taste_reset_title),
            stringResource(R.string.taste_reset_hint),
            confirm = stringResource(R.string.taste_reset_confirm),
            onConfirm = actions.onReset,
            onCancel = actions.onCancel,
        )
    }
}

@Suppress("UnusedReceiverParameter") // Two rows: only for inside a group.
@Composable
private fun ColumnScope.Switches(switches: Personalisation, onChoose: (Personalisation) -> Unit) {
    LociSwitchRow(stringResource(R.string.taste_on), switches.isOn, { onChoose(switches.copy(isOn = it)) })
    LociSwitchRow(
        stringResource(R.string.taste_contribute),
        switches.contributes,
        { onChoose(switches.copy(contributes = it)) },
    )
}

@Composable
private fun Learned(taste: Taste) {
    val isEmpty = taste.traits.isEmpty()
    LociGroup(
        title = stringResource(R.string.taste_learned),
        footer = if (isEmpty) null else pluralStringResource(R.plurals.taste_based_on, taste.signals, taste.signals),
    ) {
        if (isEmpty) LociRow(stringResource(R.string.taste_nothing))
        taste.traits.forEach { trait ->
            LociRow(trait.label, subtitle = stringResource(leaning(trait.score))) {
                Text(stringResource(R.string.taste_score, trait.score), style = LociTheme.textStyles.coordinate)
            }
        }
    }
}

/** What a score between -1 and 1 says. */
@StringRes
internal fun leaning(score: Double): Int =
    when {
        score > 0 -> R.string.taste_likes
        score < 0 -> R.string.taste_avoids
        else -> R.string.taste_mixed
    }
