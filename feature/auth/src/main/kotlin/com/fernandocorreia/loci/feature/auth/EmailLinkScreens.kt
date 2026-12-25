package com.fernandocorreia.loci.feature.auth

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.designsystem.component.EmptyState
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociPasswordField
import com.fernandocorreia.loci.core.designsystem.text.asString
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/**
 * The page behind the email's reset link, signed in or not: a new password, twice. The caller gives it a view model
 * store of its own, or the next link would open with this one's password and token.
 */
@Composable
public fun ResetPasswordScreen(token: String, isSignedIn: Boolean, onDone: () -> Unit, modifier: Modifier = Modifier) {
    ResetPasswordRoute(token, isSignedIn, onDone, modifier)
}

/** The page behind the link that confirms a new email address. It confirms at once and says what happened. */
@Composable
public fun ConfirmEmailScreen(token: String, onDone: () -> Unit, modifier: Modifier = Modifier) {
    ConfirmEmailRoute(token, onDone, modifier)
}

@Composable
private fun ResetPasswordRoute(
    token: String,
    isSignedIn: Boolean,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ResetPasswordViewModel =
        hiltViewModel<ResetPasswordViewModel, ResetPasswordViewModel.Factory> { it.create(token) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ResetPasswordContent(
        state,
        viewModel.password,
        viewModel.confirm,
        doneLabel = stringResource(if (isSignedIn) R.string.done else R.string.sign_in),
        onSubmit = viewModel::submit,
        onDone = onDone,
        modifier = modifier,
    )
}

@Composable
private fun ConfirmEmailRoute(
    token: String,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ConfirmEmailViewModel =
        hiltViewModel<ConfirmEmailViewModel, ConfirmEmailViewModel.Factory> { it.create(token) },
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    ConfirmEmailContent(state, onDone, modifier)
}

@Composable
internal fun ResetPasswordContent(
    state: ResetPasswordState,
    password: TextFieldState,
    confirm: TextFieldState,
    doneLabel: String,
    onSubmit: () -> Unit,
    onDone: () -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isDone) {
        Outcome(modifier) {
            EmptyState(
                stringResource(R.string.new_password_done),
                message = stringResource(R.string.new_password_done_message),
            ) {
                LociButton(doneLabel, onDone, Modifier.widthIn(max = 240.dp))
            }
        }
    } else {
        Page(Alignment.TopCenter, modifier) {
            NewPasswordForm(state, password, confirm, onSubmit, onCancel = onDone)
        }
    }
}

@Composable
private fun NewPasswordForm(
    state: ResetPasswordState,
    password: TextFieldState,
    confirm: TextFieldState,
    onSubmit: () -> Unit,
    onCancel: () -> Unit,
) {
    val repeat = remember { FocusRequester() }
    Column(
        Modifier.widthIn(max = 480.dp).fillMaxWidth().padding(LociTheme.spacing.xxl),
        verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.xl),
    ) {
        Text(
            stringResource(R.string.new_password_title),
            Modifier.semantics { heading() },
            style = MaterialTheme.typography.headlineMedium,
            color = LociTheme.colors.foreground,
        )
        FormMessage(state.message)
        LociPasswordField(
            password,
            stringResource(R.string.new_password),
            placeholder = stringResource(R.string.password_new_hint),
            contentType = ContentType.NewPassword,
            onImeAction = KeyboardActionHandler { repeat.requestFocus() },
        )
        LociPasswordField(
            confirm,
            stringResource(R.string.new_password_repeat),
            Modifier.focusRequester(repeat),
            placeholder = stringResource(R.string.password_confirm_hint),
            imeAction = ImeAction.Go,
            contentType = ContentType.NewPassword,
            onImeAction = KeyboardActionHandler { onSubmit() },
        )
        LociButton(
            stringResource(R.string.new_password_save),
            onSubmit,
            isLoading = state.isLoading,
            enabled = password.text.isNotEmpty(),
        )
        TextButton(onCancel, Modifier.align(Alignment.CenterHorizontally)) { Text(stringResource(R.string.cancel)) }
    }
}

@Composable
internal fun ConfirmEmailContent(state: ConfirmEmailState, onDone: () -> Unit, modifier: Modifier = Modifier) {
    Outcome(modifier) {
        when (state) {
            ConfirmEmailState.Working ->
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.lg),
                ) {
                    CircularProgressIndicator(color = LociTheme.colors.primary)
                    Text(
                        stringResource(R.string.new_email_working),
                        style = MaterialTheme.typography.bodyMedium,
                        color = LociTheme.colors.mutedForeground,
                    )
                }
            ConfirmEmailState.Confirmed ->
                EmptyState(
                    stringResource(R.string.new_email_done),
                    message = stringResource(R.string.new_email_done_message),
                ) {
                    LociButton(stringResource(R.string.done), onDone, Modifier.widthIn(max = 240.dp))
                }
            is ConfirmEmailState.Failed ->
                EmptyState(stringResource(R.string.new_email_failed), message = state.message.asString()) {
                    LociButton(stringResource(R.string.done), onDone, Modifier.widthIn(max = 240.dp))
                }
        }
    }
}

@Composable
private fun Outcome(modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Page(Alignment.Center, modifier, content)
}

@Composable
private fun Page(alignment: Alignment, modifier: Modifier = Modifier, content: @Composable () -> Unit) {
    Surface(modifier.fillMaxSize(), color = LociTheme.colors.background) {
        Box(Modifier.safeDrawingPadding(), contentAlignment = alignment) {
            Box(Modifier.verticalScroll(rememberScrollState())) { content() }
        }
    }
}
