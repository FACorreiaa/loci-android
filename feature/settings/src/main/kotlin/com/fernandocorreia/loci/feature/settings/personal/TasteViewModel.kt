package com.fernandocorreia.loci.feature.settings.personal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.learning.Personalisation
import com.fernandocorreia.loci.core.data.learning.Taste
import com.fernandocorreia.loci.core.data.learning.TasteRepository
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.feature.settings.R
import com.fernandocorreia.loci.feature.settings.toOwnText
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class TasteState(
    /** What the page shows, saved or on its way. Null until they are loaded. */
    val switches: Personalisation? = null,
    val taste: Taste = Taste(),
    /** Why the page could not be loaded. */
    val problem: UiText? = null,
    val asksToReset: Boolean = false,
    val isResetting: Boolean = false,
    val message: Message? = null,
)

@HiltViewModel
internal class TasteViewModel @Inject constructor(private val repository: TasteRepository) : ViewModel() {
    private val current = MutableStateFlow(TasteState())
    val state: StateFlow<TasteState> = current.asStateFlow()

    /** The switches as the server last confirmed them. */
    private var stored: Personalisation? = null
    private var isSaving = false

    init {
        load()
    }

    fun load() {
        current.value = TasteState()
        viewModelScope.launch {
            val switches = async { repository.personalisation() }
            val taste = async { repository.taste() }
            show(switches.await(), taste.await())
        }
    }

    private fun show(switches: ApiResult<Personalisation>, taste: ApiResult<Taste>) {
        if (switches is ApiResult.Ok && taste is ApiResult.Ok) {
            stored = switches.value
            current.value = TasteState(switches.value, taste.value)
        } else {
            val error = (switches as? ApiResult.Err ?: taste as ApiResult.Err).error
            val sentence = error.toOwnText(R.string.taste_load_failed)
            current.value = TasteState(problem = sentence ?: UiText.Resource(R.string.taste_load_failed))
        }
    }

    /**
     * Flips at once. The saves go one after the other, because each writes both switches, and they finish when the page
     * closes: a switch that only looked off would be a broken promise.
     */
    fun choose(switches: Personalisation) {
        if (current.value.switches == null) return
        current.update { it.copy(switches = switches, message = null) }
        if (isSaving) return
        isSaving = true
        viewModelScope.launch {
            withContext(NonCancellable) { saveUntilSettled() }
            isSaving = false
        }
    }

    private suspend fun saveUntilSettled() {
        var chosen = current.value.switches
        while (chosen != null && chosen != stored) {
            when (val reply = repository.save(chosen)) {
                is ApiResult.Ok -> stored = chosen
                is ApiResult.Err -> {
                    // A call that got no answer may have worked.
                    (repository.personalisation() as? ApiResult.Ok)?.let { stored = it.value }
                    val problem = reply.error.toOwnText(R.string.taste_save_failed)
                    val isLost = current.value.switches != stored
                    current.update {
                        it.copy(switches = stored, message = if (isLost) problem?.let(::refusal) else null)
                    }
                }
            }
            chosen = current.value.switches
        }
    }

    fun askToReset() = current.update { it.copy(asksToReset = true, message = null) }

    fun cancelReset() = current.update { it.copy(asksToReset = false) }

    fun reset() {
        if (current.value.isResetting) return
        current.update { it.copy(asksToReset = false, isResetting = true, message = null) }
        viewModelScope.launch {
            val reply = repository.reset()
            current.update {
                val settled = it.copy(isResetting = false)
                when (reply) {
                    is ApiResult.Ok -> settled.copy(taste = Taste())
                    is ApiResult.Err ->
                        settled.copy(message = reply.error.toOwnText(R.string.taste_reset_failed)?.let(::refusal))
                }
            }
        }
    }
}

internal fun refusal(sentence: UiText) = Message(sentence, isError = true)
