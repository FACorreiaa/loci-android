package com.fernandocorreia.loci.feature.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.auth.AuthRepository
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.text.toUiText
import com.fernandocorreia.loci.core.domain.ApiResult
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal sealed interface ConfirmEmailState {
    data object Working : ConfirmEmailState

    data object Confirmed : ConfirmEmailState

    data class Failed(val message: UiText) : ConfirmEmailState
}

/** Confirms as soon as it exists, so turning the phone does not send the token twice. */
@HiltViewModel(assistedFactory = ConfirmEmailViewModel.Factory::class)
internal class ConfirmEmailViewModel @AssistedInject constructor(@Assisted token: String, auth: AuthRepository) :
    ViewModel() {
    private val current = MutableStateFlow<ConfirmEmailState>(ConfirmEmailState.Working)
    val state: StateFlow<ConfirmEmailState> = current.asStateFlow()

    init {
        viewModelScope.launch {
            current.value =
                when (val result = auth.confirmEmailChange(token)) {
                    is ApiResult.Ok -> ConfirmEmailState.Confirmed
                    is ApiResult.Err -> {
                        val expired = R.string.new_email_expired
                        ConfirmEmailState.Failed(result.error.toUiText(expired) ?: UiText.Resource(expired))
                    }
                }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(token: String): ConfirmEmailViewModel
    }
}
