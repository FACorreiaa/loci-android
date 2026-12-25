package com.fernandocorreia.loci.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.account.SecurityRepository
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.account.EmailChange
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class ChangeEmailState(
    val isSending: Boolean = false,
    val message: Message? = null,
    /** The link is on its way to this address. */
    val sentTo: String? = null,
)

@HiltViewModel
internal class ChangeEmailViewModel @Inject constructor(private val security: SecurityRepository) : ViewModel() {
    private val current = MutableStateFlow(ChangeEmailState())
    val state: StateFlow<ChangeEmailState> = current.asStateFlow()
    val password = TextFieldState()
    val email = TextFieldState()

    fun submit() {
        if (current.value.isSending) return
        val typed = password.text.toString()
        val address = email.text.toString()
        val problem = EmailChange.problem(typed, address)?.sentence ?: tooShortToBeRight(typed)
        if (problem != null) {
            current.value = ChangeEmailState(message = Message(UiText.Resource(problem), isError = true))
            return
        }
        current.value = ChangeEmailState(isSending = true)
        viewModelScope.launch {
            current.value =
                when (val reply = security.changeEmail(typed, address)) {
                    is ApiResult.Ok -> {
                        password.clearText()
                        ChangeEmailState(sentTo = EmailChange.normalise(address))
                    }
                    is ApiResult.Err -> ChangeEmailState(message = reply.error.problem())
                }
        }
    }

    private fun ApiError.problem(): Message? =
        if (kind == ApiError.Kind.Conflict) Message(UiText.Resource(R.string.email_taken), isError = true)
        else sentence(R.string.email_failed)
}

@get:StringRes
private val EmailChange.Problem.sentence: Int
    get() =
        when (this) {
            EmailChange.Problem.NoPassword -> R.string.password_missing
            EmailChange.Problem.NotAnAddress -> R.string.email_invalid
        }
