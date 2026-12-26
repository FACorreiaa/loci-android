package com.fernandocorreia.loci.feature.settings.planning

import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.planning.TravelProfile
import com.fernandocorreia.loci.core.data.planning.TravelProfileRepository
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.feature.settings.R
import com.fernandocorreia.loci.feature.settings.toOwnText
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class TravelProfilesState(
    /** Null until they are loaded. */
    val rows: List<TravelProfile>? = null,
    /** Why they could not be loaded. */
    val problem: UiText? = null,
    val isBusy: Boolean = false,
    val message: Message? = null,
)

@HiltViewModel
internal class TravelProfilesViewModel @Inject constructor(private val profiles: TravelProfileRepository) :
    ViewModel() {
    private val current = MutableStateFlow(TravelProfilesState())
    val state: StateFlow<TravelProfilesState> = current.asStateFlow()

    /** Also when the person comes back from the form. What is on screen stays until the answer is here. */
    fun refresh() {
        current.update { it.copy(problem = null) }
        viewModelScope.launch { reload() }
    }

    fun makeDefault(id: String) = run(R.string.profile_default_failed) { profiles.makeDefault(id) }

    fun delete(id: String) = run(R.string.profile_delete_failed) { profiles.delete(id).orGone() }

    /** The list is read again either way: a call that got no answer may have worked. */
    private fun run(@StringRes fallback: Int, call: suspend () -> ApiResult<Unit>) {
        if (current.value.isBusy) return
        current.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            val problem = (call() as? ApiResult.Err)?.error?.toOwnText(fallback)
            reload()
            current.update { it.copy(isBusy = false, message = problem?.let { text -> Message(text, isError = true) }) }
        }
    }

    private suspend fun reload() {
        val reply = profiles.profiles()
        current.update { state ->
            when (reply) {
                is ApiResult.Ok -> state.copy(rows = reply.value, problem = null)
                is ApiResult.Err -> {
                    val sentence = reply.error.toOwnText(R.string.profiles_load_failed)
                    state.copy(problem = sentence ?: UiText.Resource(R.string.profiles_load_failed))
                }
            }
        }
    }
}

/** Something that is not there any more is deleted. */
internal fun ApiResult<Unit>.orGone(): ApiResult<Unit> =
    if (this is ApiResult.Err && error.kind == ApiError.Kind.NotFound) ApiResult.Ok(Unit) else this
