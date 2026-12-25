package com.fernandocorreia.loci.feature.auth

import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.auth.AuthRepository
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.text.toUiText
import com.fernandocorreia.loci.core.domain.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class ForgotPasswordState(val isLoading: Boolean = false, val message: Message? = null)

@HiltViewModel
internal class ForgotPasswordViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {
    private val current = MutableStateFlow(ForgotPasswordState())
    val state: StateFlow<ForgotPasswordState> = current.asStateFlow()
    val email = TextFieldState()

    fun submit() {
        if (current.value.isLoading || email.text.isBlank()) return
        current.value = ForgotPasswordState(isLoading = true)
        viewModelScope.launch {
            val message =
                when (val result = auth.forgotPassword(email.text.toString())) {
                    is ApiResult.Ok -> Message(UiText.Resource(R.string.reset_sent), isError = false)
                    is ApiResult.Err -> result.error.toUiText(R.string.error_reset)?.let { Message(it, isError = true) }
                }
            current.value = ForgotPasswordState(message = message)
        }
    }

    /** Called when the sheet closes, so it opens clean the next time. */
    fun forgetMessage() {
        current.value = current.value.copy(message = null)
    }
}
