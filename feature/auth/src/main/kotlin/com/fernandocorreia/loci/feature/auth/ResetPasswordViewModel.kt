package com.fernandocorreia.loci.feature.auth

import androidx.annotation.StringRes
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.auth.AuthRepository
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.text.toUiText
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.NewPasswordProblem
import dagger.assisted.Assisted
import dagger.assisted.AssistedFactory
import dagger.assisted.AssistedInject
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class ResetPasswordState(
    val isLoading: Boolean = false,
    val message: Message? = null,
    val isDone: Boolean = false,
)

@HiltViewModel(assistedFactory = ResetPasswordViewModel.Factory::class)
internal class ResetPasswordViewModel
@AssistedInject
constructor(@Assisted private val token: String, private val auth: AuthRepository) : ViewModel() {
    private val current = MutableStateFlow(ResetPasswordState())
    val state: StateFlow<ResetPasswordState> = current.asStateFlow()
    val password = TextFieldState()
    val confirm = TextFieldState()

    fun submit() {
        if (current.value.isLoading || current.value.isDone) return
        val problem = NewPasswordProblem.of(password.text.toString(), confirm.text.toString())
        if (problem != null) {
            current.value = ResetPasswordState(message = Message(UiText.Resource(problem.sentence), isError = true))
            return
        }
        current.value = ResetPasswordState(isLoading = true)
        viewModelScope.launch {
            current.value =
                when (val result = auth.resetPassword(token, password.text.toString())) {
                    is ApiResult.Ok -> {
                        password.clearText()
                        confirm.clearText()
                        ResetPasswordState(isDone = true)
                    }
                    is ApiResult.Err -> {
                        val sentence = result.error.toUiText(R.string.new_password_failed)
                        ResetPasswordState(message = sentence?.let { Message(it, isError = true) })
                    }
                }
        }
    }

    @AssistedFactory
    interface Factory {
        fun create(token: String): ResetPasswordViewModel
    }
}

@get:StringRes
private val NewPasswordProblem.sentence: Int
    get() =
        when (this) {
            NewPasswordProblem.Missing -> R.string.new_password_missing
            NewPasswordProblem.TooShort -> R.string.new_password_short
            NewPasswordProblem.Different -> R.string.new_password_different
        }
