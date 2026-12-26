package com.fernandocorreia.loci.feature.auth

import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.data.auth.AuthRepository
import com.fernandocorreia.loci.core.data.auth.MfaAnswer
import com.fernandocorreia.loci.core.data.auth.SignInStep
import com.fernandocorreia.loci.core.data.auth.SignUpResult
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.text.toUiText
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.session.SignOutReason
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class SignInState(
    val isSignUp: Boolean = false,
    val isLoading: Boolean = false,
    val message: Message? = null,
    /** The password was right and the account has a second factor: ask for its code. */
    val asksForCode: Boolean = false,
    /** Shown in the code sheet; [message] would sit behind it. */
    val codeError: UiText? = null,
)

/** The fields of both modes. The email and password stay when the person switches. */
internal class SignInFields {
    val username = TextFieldState()
    val email = TextFieldState()
    val password = TextFieldState()
    val confirm = TextFieldState()

    fun signInProblem(): Int? = if (email.isBlank() || password.text.isEmpty()) R.string.error_sign_in_empty else null

    fun signUpProblem(): Int? {
        val isMissing = email.isBlank() || username.isBlank() || password.text.isEmpty()
        val differs = !password.text.contentEquals(confirm.text)
        return if (isMissing) R.string.error_sign_up_empty else R.string.error_passwords_differ.takeIf { differs }
    }
}

/** iOS's `LoginViewModel`. A finished sign-in changes the session's phase, and the app leaves this screen. */
@HiltViewModel
internal class SignInViewModel @Inject constructor(private val auth: AuthRepository) : ViewModel() {
    private val current = MutableStateFlow(SignInState())
    private var challenge: String? = null
    private var request: Job? = null
    private var explained: SignOutReason? = null

    val state: StateFlow<SignInState> = current.asStateFlow()
    val fields = SignInFields()

    /** Says once why the last session ended: turning the phone must not bring it back over a newer message. */
    fun explain(reason: SignOutReason?) {
        if (reason == null || reason == explained) return
        explained = reason
        val sentence =
            when (reason) {
                SignOutReason.PasswordChanged -> R.string.signed_out_password
                SignOutReason.AccountDeleted -> R.string.signed_out_deleted
            }
        current.update { it.copy(message = Message(UiText.Resource(sentence), isError = false)) }
    }

    fun switchMode(isSignUp: Boolean) {
        if (!current.value.isLoading) current.value = SignInState(isSignUp = isSignUp)
    }

    fun submit() {
        if (current.value.isLoading) return
        val problem = if (current.value.isSignUp) fields.signUpProblem() else fields.signInProblem()
        if (problem != null) {
            show(UiText.Resource(problem))
        } else if (current.value.isSignUp) {
            run { signUp() }
        } else {
            run { signIn() }
        }
    }

    fun submitCode(answer: MfaAnswer) {
        val token = challenge ?: return
        run {
            when (val result = auth.verifyMfa(token, answer)) {
                is ApiResult.Ok -> finish()
                is ApiResult.Err -> current.update { it.copy(codeError = result.error.toUiText(R.string.error_code)) }
            }
        }
    }

    fun cancelCode() {
        request?.cancel()
        challenge = null
        current.update { it.copy(isLoading = false, asksForCode = false, codeError = null) }
    }

    private suspend fun signIn() {
        when (val result = auth.signIn(fields.email.value(), fields.password.value())) {
            is ApiResult.Err -> result.error.toUiText(R.string.error_sign_in)?.let { show(it) }
            is ApiResult.Ok -> {
                val step = result.value
                if (step is SignInStep.NeedsCode) {
                    challenge = step.token
                    current.update { it.copy(asksForCode = true, codeError = null) }
                } else {
                    finish()
                }
            }
        }
    }

    private suspend fun signUp() {
        val result = auth.signUp(fields.email.value(), fields.username.value(), fields.password.value())
        when {
            result is ApiResult.Err -> result.error.toUiText(R.string.error_sign_up)?.let { show(it) }
            result == ApiResult.Ok(SignUpResult.AccountCreated) -> {
                fields.password.clearText()
                fields.confirm.clearText()
                val created = Message(UiText.Resource(R.string.account_created), isError = false)
                current.value = SignInState(message = created)
            }
            else -> finish()
        }
    }

    /** This outlives the screen: what was typed must not be there for whoever signs out. */
    private fun finish() {
        challenge = null
        explained = null
        listOf(fields.username, fields.email, fields.password, fields.confirm).forEach { it.clearText() }
        current.value = SignInState()
    }

    private fun show(error: UiText) = current.update { it.copy(message = Message(error, isError = true)) }

    /** One request at a time: a second tap does nothing. */
    private fun run(block: suspend () -> Unit) {
        if (current.value.isLoading) return
        current.update { it.copy(isLoading = true, message = null, codeError = null) }
        request = viewModelScope.launch {
            block()
            current.update { it.copy(isLoading = false) }
        }
    }
}

private fun TextFieldState.value() = text.toString()

private fun TextFieldState.isBlank() = text.isBlank()
