package com.fernandocorreia.loci.feature.settings

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.LociPasswordField
import com.fernandocorreia.loci.core.designsystem.component.LociTextField
import com.fernandocorreia.loci.core.designsystem.component.PageColumn
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

@Composable
public fun SecurityFormScreen(form: SecurityForm, onBack: () -> Unit, modifier: Modifier = Modifier) {
    when (form) {
        SecurityForm.Password -> ChangePasswordRoute(onBack, modifier)
        SecurityForm.Email -> ChangeEmailRoute(onBack, modifier)
    }
}

@Composable
private fun ChangePasswordRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChangePasswordViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChangePasswordContent(
        state,
        viewModel.current,
        viewModel.password,
        viewModel.repeated,
        viewModel::submit,
        onBack,
        modifier,
    )
}

@Composable
private fun ChangeEmailRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ChangeEmailViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ChangeEmailContent(state, viewModel.password, viewModel.email, viewModel::submit, onBack, modifier)
}

@Composable
internal fun ChangePasswordContent(
    state: FormState,
    current: TextFieldState,
    password: TextFieldState,
    repeated: TextFieldState,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val (toPassword, toRepeated) = remember { List(2) { FocusRequester() } }
    LociPage(stringResource(R.string.change_password), modifier, onBack) { padding ->
        PageColumn(padding) {
            Note(stringResource(R.string.password_signs_out))
            FormMessage(state.message)
            // The default "next" is the button that shows the password.
            LociPasswordField(
                current,
                stringResource(R.string.password_current),
                onImeAction = KeyboardActionHandler { toPassword.requestFocus() },
            )
            LociPasswordField(
                password,
                stringResource(R.string.password_new),
                Modifier.focusRequester(toPassword),
                placeholder = stringResource(R.string.password_new_hint),
                contentType = ContentType.NewPassword,
                onImeAction = KeyboardActionHandler { toRepeated.requestFocus() },
            )
            LociPasswordField(
                repeated,
                stringResource(R.string.password_repeat),
                Modifier.focusRequester(toRepeated),
                imeAction = ImeAction.Go,
                contentType = ContentType.NewPassword,
                onImeAction = KeyboardActionHandler { onSubmit() },
            )
            LociButton(
                stringResource(R.string.change_password),
                onSubmit,
                isLoading = state.isSending,
                enabled = current.text.isNotEmpty() && password.text.isNotEmpty(),
            )
        }
    }
}

@Composable
internal fun ChangeEmailContent(
    state: ChangeEmailState,
    password: TextFieldState,
    email: TextFieldState,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sentTo = state.sentTo
    val toEmail = remember { FocusRequester() }
    LociPage(stringResource(R.string.change_email), modifier, onBack) { padding ->
        PageColumn(padding) {
            if (sentTo != null) {
                FormMessage(Message(UiText.Resource(R.string.email_check_inbox), isError = false))
                Note(stringResource(R.string.email_sent, sentTo))
            } else {
                Note(stringResource(R.string.email_hint))
                FormMessage(state.message)
                LociPasswordField(
                    password,
                    stringResource(R.string.password_current),
                    onImeAction = KeyboardActionHandler { toEmail.requestFocus() },
                )
                LociTextField(
                    email,
                    stringResource(R.string.email_new),
                    icon = null,
                    modifier = Modifier.focusRequester(toEmail),
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Go,
                    contentType = ContentType.EmailAddress,
                    onImeAction = KeyboardActionHandler { onSubmit() },
                )
                LociButton(
                    stringResource(R.string.email_send),
                    onSubmit,
                    isLoading = state.isSending,
                    enabled = email.text.isNotEmpty(),
                )
            }
        }
    }
}

@Composable
private fun Note(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = LociTheme.colors.mutedForeground)
}
