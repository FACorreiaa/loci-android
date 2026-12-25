package com.fernandocorreia.loci.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.text.input.TextFieldState
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.account.SecurityRepository
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.text.toUiText
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.account.PasswordChange
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

internal data class FormState(val isSending: Boolean = false, val message: Message? = null)

/** The app leaves the page by itself when it works: this phone is signed out with the others. */
@HiltViewModel
internal class ChangePasswordViewModel @Inject constructor(private val security: SecurityRepository) : ViewModel() {
    private val form = MutableStateFlow(FormState())
    val state: StateFlow<FormState> = form.asStateFlow()
    val current = TextFieldState()
    val password = TextFieldState()
    val repeated = TextFieldState()

    fun submit() {
        if (form.value.isSending) return
        val old = current.text.toString()
        val new = password.text.toString()
        val problem = PasswordChange.problem(old, new, repeated.text.toString())?.sentence ?: tooShortToBeRight(old)
        if (problem != null) {
            form.value = FormState(message = Message(UiText.Resource(problem), isError = true))
            return
        }
        form.value = FormState(isSending = true)
        viewModelScope.launch {
            val reply = security.changePassword(old, new)
            if (reply is ApiResult.Err) form.value = FormState(message = reply.error.sentence(R.string.password_failed))
        }
    }
}

/** No password is that short, and the server answers it with a sentence for programmers. */
@StringRes
internal fun tooShortToBeRight(password: String): Int? =
    if (password.length < SHORTEST_PASSWORD) R.string.password_wrong else null

/** What is wrong with a form that asks for the password: "invalid credentials" there means just that one field. */
internal fun ApiError.sentence(@StringRes fallback: Int): Message? {
    val text = if (kind == ApiError.Kind.Unauthorized) UiText.Resource(R.string.password_wrong) else toUiText(fallback)
    return text?.let { Message(it, isError = true) }
}

private const val SHORTEST_PASSWORD = 8

@get:StringRes
private val PasswordChange.Problem.sentence: Int
    get() =
        when (this) {
            PasswordChange.Problem.NoCurrent -> R.string.password_missing
            PasswordChange.Problem.TooShort -> R.string.password_short
            PasswordChange.Problem.Same -> R.string.password_same
            PasswordChange.Problem.Different -> R.string.password_different
        }
