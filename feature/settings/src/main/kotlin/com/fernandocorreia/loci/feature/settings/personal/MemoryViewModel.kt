package com.fernandocorreia.loci.feature.settings.personal

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.learning.Memory
import com.fernandocorreia.loci.core.data.learning.MemoryRepository
import com.fernandocorreia.loci.core.data.learning.RememberedTrait
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.feature.settings.R
import com.fernandocorreia.loci.feature.settings.planning.orGone
import com.fernandocorreia.loci.feature.settings.toOwnText
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.Clock
import java.time.ZoneId
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class MemoryState(
    /** Null until it is loaded. */
    val memory: Memory? = null,
    /** Why it could not be loaded. */
    val problem: UiText? = null,
    /** The trait the person is asked about: with it go all the actions behind it. */
    val asksAbout: RememberedTrait? = null,
    val isBusy: Boolean = false,
    val message: Message? = null,
)

@HiltViewModel
internal class MemoryViewModel @Inject constructor(private val repository: MemoryRepository, private val clock: Clock) :
    ViewModel() {
    private val current = MutableStateFlow(MemoryState())
    val state: StateFlow<MemoryState> = current.asStateFlow()

    /** The phone's, for the day of an action. */
    val zone: ZoneId
        get() = clock.zone

    /** Also when the person comes back to the page. What is on screen stays until the answer is here. */
    fun refresh() {
        current.update { it.copy(problem = null) }
        viewModelScope.launch { reload()?.let { problem -> current.update { it.copy(message = refusal(problem)) } } }
    }

    fun ask(trait: RememberedTrait) = current.update { it.copy(asksAbout = trait) }

    fun cancel() = current.update { it.copy(asksAbout = null) }

    fun forgetTrait() {
        val trait = current.value.asksAbout ?: return
        cancel()
        run { repository.forgetTrait(trait.key) }
    }

    fun forgetAction(id: String) = run { repository.forgetAction(id).orGone() }

    /** Everything is read again either way: the server counts anew, and a call that got no answer may have worked. */
    private fun run(call: suspend () -> ApiResult<Unit>) {
        if (current.value.isBusy) return
        current.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            val refused = (call() as? ApiResult.Err)?.error?.toOwnText(R.string.memory_forget_failed)
            val problem = reload().let { refused ?: it }
            current.update { it.copy(isBusy = false, message = problem?.let(::refusal)) }
        }
    }

    /** Says why what is on screen stayed as it was. */
    private suspend fun reload(): UiText? =
        when (val reply = repository.memory()) {
            is ApiResult.Ok -> {
                current.update { it.copy(memory = reply.value, problem = null) }
                null
            }
            is ApiResult.Err -> {
                val sentence =
                    reply.error.toOwnText(R.string.memory_load_failed) ?: UiText.Resource(R.string.memory_load_failed)
                val isEmpty = current.value.memory?.traits.isNullOrEmpty()
                // "Nothing remembered" is a claim, and an old answer does not carry it.
                if (isEmpty) current.update { it.copy(memory = null, problem = sentence) }
                sentence.takeUnless { isEmpty }
            }
        }
}
