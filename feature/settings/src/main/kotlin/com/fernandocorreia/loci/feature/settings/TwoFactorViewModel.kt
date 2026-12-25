package com.fernandocorreia.loci.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.clearText
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.connectrpc.Code
import com.fernandocorreia.loci.core.data.account.TwoFactorRepository
import com.fernandocorreia.loci.core.data.account.TwoFactorSetup
import com.fernandocorreia.loci.core.data.account.TwoFactorStatus
import com.fernandocorreia.loci.core.data.auth.MfaAnswer
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.text.toUiText
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

internal data class TwoFactorState(
    /** Null until it is loaded. */
    val status: TwoFactorStatus? = null,
    /** Why it could not be loaded. */
    val problem: UiText? = null,
    /** This server has no second factor. */
    val isHidden: Boolean = false,
    /** Set up, and not confirmed yet. */
    val setup: TwoFactorSetup? = null,
    /** Just made. The server never shows them again. */
    val recoveryCodes: List<String> = emptyList(),
    val isBusy: Boolean = false,
    val message: Message? = null,
)

/** The setup key and the recovery codes live here only: a rotation keeps them, and nothing writes them down. */
@HiltViewModel
internal class TwoFactorViewModel @Inject constructor(private val twoFactor: TwoFactorRepository) : ViewModel() {
    private val current = MutableStateFlow(TwoFactorState())
    val state: StateFlow<TwoFactorState> = current.asStateFlow()
    val code = TextFieldState()

    init {
        load()
    }

    fun load() {
        current.value = TwoFactorState()
        viewModelScope.launch {
            current.value =
                when (val reply = twoFactor.status()) {
                    is ApiResult.Ok -> TwoFactorState(reply.value)
                    is ApiResult.Err -> {
                        val sentence = reply.error.toUiText(R.string.two_factor_load_failed)
                        TwoFactorState(
                            problem = sentence ?: UiText.Resource(R.string.two_factor_load_failed),
                            isHidden = reply.error.kind == ApiError.Kind.Unimplemented,
                        )
                    }
                }
        }
    }

    fun begin() = run(R.string.two_factor_begin_failed, { twoFactor.begin() }) { copy(setup = it) }

    fun cancelSetup() {
        code.clearText()
        current.update { it.copy(setup = null, message = null) }
    }

    fun confirm() = withCodeFromTheApp { typed ->
        run(R.string.two_factor_bad_code, { twoFactor.confirm(typed) }) { codes ->
            copy(status = status?.copy(isOn = true, codesLeft = codes.size), setup = null, recoveryCodes = codes)
        }
    }

    fun renewCodes() = withCodeFromTheApp { typed ->
        run(R.string.two_factor_bad_code, { twoFactor.renewCodes(typed) }) { codes ->
            copy(status = status?.copy(codesLeft = codes.size), recoveryCodes = codes)
        }
    }

    fun turnOff() {
        val answer = MfaAnswer.of(code.text.toString())
        run(R.string.two_factor_bad_code, { twoFactor.turnOff(answer) }) {
            copy(status = status?.copy(isOn = false, codesLeft = 0), recoveryCodes = emptyList())
        }
    }

    fun hideCodes() = current.update { it.copy(recoveryCodes = emptyList()) }

    fun noAuthenticator() = say(R.string.two_factor_no_app)

    /** The server takes no recovery code here: whoever found one could make ten more. */
    private fun withCodeFromTheApp(send: (String) -> Unit) {
        when (val answer = MfaAnswer.of(code.text.toString())) {
            is MfaAnswer.Code -> send(answer.code)
            is MfaAnswer.Recovery -> say(R.string.two_factor_app_code_only)
        }
    }

    private fun say(@StringRes sentence: Int) = current.update {
        it.copy(message = Message(UiText.Resource(sentence), isError = true))
    }

    /** One request at a time: a code counts, and works once. What was typed stays when it is refused. */
    private fun <T> run(
        @StringRes fallback: Int,
        call: suspend () -> ApiResult<T>,
        done: TwoFactorState.(T) -> TwoFactorState,
    ) {
        if (current.value.isBusy) return
        current.update { it.copy(isBusy = true, message = null) }
        viewModelScope.launch {
            val reply = call()
            if (reply is ApiResult.Ok) code.clearText()
            current.update {
                when (reply) {
                    is ApiResult.Ok -> it.done(reply.value).copy(isBusy = false)
                    is ApiResult.Err ->
                        it.copy(
                            isBusy = false,
                            message = reply.error.toUiText(fallback)?.let { text -> Message(text, isError = true) },
                        )
                }
            }
        }
    }
}
