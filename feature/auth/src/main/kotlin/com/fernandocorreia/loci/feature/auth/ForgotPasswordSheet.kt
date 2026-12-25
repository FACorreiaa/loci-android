package com.fernandocorreia.loci.feature.auth

import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociTextField

@Composable
internal fun ForgotPasswordSheet(onDismiss: () -> Unit, viewModel: ForgotPasswordViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ForgotPasswordContent(state, viewModel.email, viewModel::submit) {
        viewModel.forgetMessage()
        onDismiss()
    }
}

@Composable
internal fun ForgotPasswordContent(
    state: ForgotPasswordState,
    email: TextFieldState,
    onSubmit: () -> Unit,
    onDismiss: () -> Unit,
) {
    FormSheet(
        icon = DesignR.drawable.ic_mail,
        title = stringResource(R.string.reset_title),
        message = stringResource(R.string.reset_message),
        dismissLabel = stringResource(R.string.close),
        onDismiss = onDismiss,
    ) {
        FormMessage(state.message)
        LociTextField(
            email,
            stringResource(R.string.email),
            DesignR.drawable.ic_mail,
            placeholder = stringResource(R.string.email_hint),
            keyboardType = KeyboardType.Email,
            imeAction = ImeAction.Go,
            contentType = ContentType.EmailAddress,
            onImeAction = KeyboardActionHandler { onSubmit() },
        )
        LociButton(
            stringResource(R.string.reset_send),
            onSubmit,
            isLoading = state.isLoading,
            enabled = email.text.isNotBlank(),
        )
    }
}
