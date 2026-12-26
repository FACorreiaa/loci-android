package com.fernandocorreia.loci.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.social.InviteLink
import com.fernandocorreia.loci.core.data.social.InviteRepository
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.text.toUiText
import com.fernandocorreia.loci.core.domain.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class InviteState(val invite: InviteLink? = null, val problem: UiText? = null)

@HiltViewModel
internal class InviteViewModel @Inject constructor(private val invites: InviteRepository) : ViewModel() {
    private val current = MutableStateFlow(InviteState())
    private var request: Job? = null
    val state: StateFlow<InviteState> = current.asStateFlow()

    /** Each time the sheet opens. The link never changes, so the one it has will do. */
    fun load() {
        if (current.value.invite != null || request?.isActive == true) return
        current.value = InviteState()
        request = viewModelScope.launch {
            current.value =
                when (val reply = invites.mine()) {
                    is ApiResult.Ok -> InviteState(reply.value)
                    is ApiResult.Err -> {
                        val sentence = reply.error.toUiText(R.string.invite_load_failed)
                        InviteState(problem = sentence ?: UiText.Resource(R.string.invite_load_failed))
                    }
                }
        }
    }
}
