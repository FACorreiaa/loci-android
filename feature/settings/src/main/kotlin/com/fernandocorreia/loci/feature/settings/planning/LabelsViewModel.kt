package com.fernandocorreia.loci.feature.settings.planning

import androidx.annotation.StringRes
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.setTextAndPlaceCursorAtEnd
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.planning.LabelKind
import com.fernandocorreia.loci.core.data.planning.LabelRepository
import com.fernandocorreia.loci.core.data.planning.LabelText
import com.fernandocorreia.loci.core.data.planning.TravelLabel
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.feature.settings.R
import com.fernandocorreia.loci.feature.settings.toOwnText
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The form in the sheet; [label] is null for a new one. */
internal data class LabelEditor(
    val label: TravelLabel? = null,
    val isBusy: Boolean = false,
    val message: Message? = null,
)

internal data class LabelsState(
    /** Null until they are loaded. */
    val rows: List<TravelLabel>? = null,
    /** Why they could not be loaded. */
    val problem: UiText? = null,
    /** The ones whose switch is on its way to the server. */
    val switching: Set<String> = emptySet(),
    val message: Message? = null,
    val editor: LabelEditor? = null,
)

@HiltViewModel(assistedFactory = LabelsViewModel.Factory::class)
internal class LabelsViewModel
@AssistedInject
constructor(@Assisted private val kind: LabelKind, private val labels: LabelRepository) : ViewModel() {
    private val words = LabelWords.of(kind)
    private val current = MutableStateFlow(LabelsState())
    val state: StateFlow<LabelsState> = current.asStateFlow()
    val name = TextFieldState()
    val description = TextFieldState()

    /** Only of a tag. */
    val type = TextFieldState()

    init {
        load()
    }

    fun load() {
        current.update { it.copy(problem = null) }
        viewModelScope.launch { reload() }
    }

    /** The switch flips at once, and back when the server refuses. */
    fun switch(label: TravelLabel, isOn: Boolean) {
        if (label.id in current.value.switching) return
        current.update {
            it.withSwitch(label.id, isOn).copy(switching = it.switching + label.id, message = null)
        }
        viewModelScope.launch {
            val reply = labels.update(kind, label.copy(isActive = isOn))
            current.update {
                val settled = it.copy(switching = it.switching - label.id)
                when (reply) {
                    is ApiResult.Ok -> settled
                    is ApiResult.Err ->
                        settled
                            .withSwitch(label.id, label.isActive)
                            .copy(message = reply.error.toOwnText(words.saveFailed)?.let(::refusal))
                }
            }
        }
    }

    /** The form of [label], or an empty one. */
    fun open(label: TravelLabel?) {
        name.setTextAndPlaceCursorAtEnd(label?.name.orEmpty())
        description.setTextAndPlaceCursorAtEnd(label?.description.orEmpty())
        type.setTextAndPlaceCursorAtEnd(label?.type ?: DEFAULT_TYPE)
        current.update { it.copy(editor = LabelEditor(label), message = null) }
    }

    fun close() = current.update { if (it.editor?.isBusy == true) it else it.copy(editor = null) }

    fun save() {
        val label = current.value.editor?.label
        val text = LabelText(typed(name), typed(description), if (kind == LabelKind.Tag) typed(type) else "")
        if (text.name.isEmpty() || (kind == LabelKind.Tag && text.type.isEmpty())) return
        // The server would answer with the words of its database.
        if (current.value.rows.orEmpty().any { it.id != label?.id && it.name.equals(text.name, ignoreCase = true) }) {
            tell(UiText.Resource(R.string.label_name_taken))
            return
        }
        if (label == null) {
            run(words.createFailed) { labels.create(kind, text) }
        } else {
            val changed = label.copy(name = text.name, description = text.description, type = text.type)
            run(words.saveFailed, isDone = { kept -> kept?.name == text.name }) { labels.update(kind, changed) }
        }
    }

    fun delete() {
        val label = current.value.editor?.label ?: return
        run(words.deleteFailed, isDone = { kept -> kept == null }) { labels.delete(kind, label.id).orGone() }
    }

    /**
     * The list is read again either way: a call that got no answer may have worked. [isDone] looks at what became of
     * the label: the server ignores a new name for a built-in interest and does not find it to delete.
     */
    private fun run(
        @StringRes fallback: Int,
        isDone: (TravelLabel?) -> Boolean = { true },
        call: suspend () -> ApiResult<Unit>,
    ) {
        val editor = current.value.editor
        if (editor == null || editor.isBusy) return
        current.update { it.copy(editor = editor.copy(isBusy = true, message = null)) }
        viewModelScope.launch {
            val problem = (call() as? ApiResult.Err)?.error?.toOwnText(fallback)
            val isRead = reload()
            val kept = current.value.rows.orEmpty().firstOrNull { it.id == editor.label?.id }
            when {
                problem != null -> tell(problem)
                isRead && !isDone(kept) -> tell(UiText.Resource(R.string.label_built_in))
                else -> current.update { it.copy(editor = null) }
            }
        }
    }

    private fun tell(sentence: UiText) = current.update {
        it.copy(editor = it.editor?.copy(isBusy = false, message = refusal(sentence)))
    }

    private fun refusal(sentence: UiText) = Message(sentence, isError = true)

    private suspend fun reload(): Boolean {
        val reply = labels.labels(kind)
        current.update { state ->
            when (reply) {
                is ApiResult.Ok -> state.copy(rows = reply.value, problem = null)
                is ApiResult.Err -> {
                    val sentence = reply.error.toOwnText(words.loadFailed)
                    state.copy(problem = sentence ?: UiText.Resource(words.loadFailed))
                }
            }
        }
        return reply is ApiResult.Ok
    }

    @AssistedFactory
    interface Factory {
        fun create(kind: LabelKind): LabelsViewModel
    }
}

private const val DEFAULT_TYPE = "preference"

private fun typed(field: TextFieldState) = field.text.toString().trim()

private fun LabelsState.withSwitch(id: String, isOn: Boolean) =
    copy(rows = rows?.map { if (it.id == id) it.copy(isActive = isOn) else it })
