package com.fernandocorreia.loci.feature.auth

import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import com.fernandocorreia.loci.core.data.auth.MfaAnswer
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociTextField
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText

private const val CODE_LENGTH = 6

/** The second factor. The view model owns the request; this only collects the code. */
@Composable
internal fun MfaSheet(isLoading: Boolean, error: UiText?, onSubmit: (MfaAnswer) -> Unit, onCancel: () -> Unit) {
    val code = rememberTextFieldState()
    val recovery = rememberTextFieldState()
    var usesRecovery by rememberSaveable { mutableStateOf(false) }
    val isReady = if (usesRecovery) recovery.text.isNotBlank() else code.text.trim().length >= CODE_LENGTH
    val submit = {
        if (isReady) {
            onSubmit(
                if (usesRecovery) MfaAnswer.Recovery(recovery.text.toString()) else MfaAnswer.Code(code.text.toString())
            )
        }
    }
    FormSheet(
        icon = DesignR.drawable.ic_lock,
        title = stringResource(R.string.mfa_title),
        message = stringResource(R.string.mfa_message),
        dismissLabel = stringResource(R.string.cancel),
        onDismiss = onCancel,
    ) {
        FormMessage(error?.let { Message(it, isError = true) })
        LociTextField(
            state = if (usesRecovery) recovery else code,
            label = stringResource(if (usesRecovery) R.string.mfa_recovery else R.string.mfa_code),
            icon = DesignR.drawable.ic_key,
            placeholder = stringResource(if (usesRecovery) R.string.mfa_recovery_hint else R.string.mfa_code_hint),
            keyboardType = if (usesRecovery) KeyboardType.Text else KeyboardType.Number,
            imeAction = ImeAction.Go,
            onImeAction = KeyboardActionHandler { submit() },
        )
        TextButton({ usesRecovery = !usesRecovery }) {
            Text(
                stringResource(if (usesRecovery) R.string.mfa_use_code else R.string.mfa_use_recovery),
                textAlign = TextAlign.Center,
            )
        }
        LociButton(stringResource(R.string.mfa_verify), submit, isLoading = isLoading, enabled = isReady)
    }
}
