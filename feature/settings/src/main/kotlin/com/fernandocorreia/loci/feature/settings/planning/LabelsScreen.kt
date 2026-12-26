package com.fernandocorreia.loci.feature.settings.planning

import androidx.annotation.StringRes
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.data.planning.LabelKind
import com.fernandocorreia.loci.core.data.planning.LabelOrigin
import com.fernandocorreia.loci.core.data.planning.TravelLabel
import com.fernandocorreia.loci.core.designsystem.component.EmptyState
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.LociRow
import com.fernandocorreia.loci.core.designsystem.component.LociSwitch
import com.fernandocorreia.loci.core.designsystem.component.LociSwitchRow
import com.fernandocorreia.loci.core.designsystem.component.PageCenter
import com.fernandocorreia.loci.core.designsystem.component.PageColumn
import com.fernandocorreia.loci.feature.settings.NotLoaded
import com.fernandocorreia.loci.feature.settings.R

/** What the person likes, built in or their own. Searches use the ones that are on. */
@Composable
public fun InterestsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    LabelsRoute(LabelKind.Interest, onBack, modifier)
}

/** Words for how the person travels, built in or their own. */
@Composable
public fun TagsScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    LabelsRoute(LabelKind.Tag, onBack, modifier)
}

@Composable
private fun LabelsRoute(
    kind: LabelKind,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LabelsViewModel =
        hiltViewModel<LabelsViewModel, LabelsViewModel.Factory>(
            key = kind.name,
            creationCallback = { it.create(kind) },
        ),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val editor = state.editor
    LabelsContent(kind, state, viewModel::load, viewModel::open, viewModel::switch, onBack, modifier)
    if (editor != null) {
        LabelSheet(
            kind,
            editor,
            LabelFields(viewModel.name, viewModel.description, viewModel.type),
            onSave = viewModel::save,
            onDelete = viewModel::delete,
            onDismiss = viewModel::close,
        )
    }
}

internal class LabelFields(
    val name: TextFieldState = TextFieldState(),
    val description: TextFieldState = TextFieldState(),
    val type: TextFieldState = TextFieldState(),
)

@Composable
internal fun LabelsContent(
    kind: LabelKind,
    state: LabelsState,
    onRetry: () -> Unit,
    onOpen: (TravelLabel?) -> Unit,
    onSwitch: (TravelLabel, Boolean) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val words = LabelWords.of(kind)
    val rows = state.rows
    LociPage(
        stringResource(words.page),
        modifier,
        onBack,
        actions = { if (rows != null) AddAction(words.new) { onOpen(null) } },
    ) { padding ->
        when {
            rows == null -> NotLoaded(state.problem, onRetry, padding)
            rows.isEmpty() ->
                PageCenter(padding) {
                    EmptyState(stringResource(words.empty)) {
                        LociButton(stringResource(words.new), { onOpen(null) })
                    }
                }
            else ->
                PageColumn(padding) {
                    FormMessage(state.message)
                    // The person's own first.
                    listOf(LabelOrigin.Own, LabelOrigin.Unknown, LabelOrigin.BuiltIn).forEach { origin ->
                        val some = rows.filter { it.origin == origin }
                        if (some.isNotEmpty()) {
                            LociGroup(title = origin.title?.let { stringResource(it) }) {
                                some.forEach { Label(it, onOpen, onSwitch) }
                            }
                        }
                    }
                }
        }
    }
}

@Composable
private fun Label(label: TravelLabel, onOpen: (TravelLabel?) -> Unit, onSwitch: (TravelLabel, Boolean) -> Unit) {
    val about = listOf(label.type, label.description).filter { it.isNotEmpty() }.joinToString(" · ").ifEmpty { null }
    if (label.origin == LabelOrigin.BuiltIn) {
        LociSwitchRow(label.name, label.isActive, { onSwitch(label, it) }, subtitle = about)
        return
    }
    LociRow(label.name, subtitle = about, onClick = { onOpen(label) }) {
        LociSwitch(label.isActive, { onSwitch(label, it) }, Modifier.semantics { contentDescription = label.name })
    }
}

@get:StringRes
private val LabelOrigin.title: Int?
    get() =
        when (this) {
            LabelOrigin.Own -> R.string.labels_own
            LabelOrigin.BuiltIn -> R.string.labels_built_in
            LabelOrigin.Unknown -> null
        }
