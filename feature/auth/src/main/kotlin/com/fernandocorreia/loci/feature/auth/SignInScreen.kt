package com.fernandocorreia.loci.feature.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.autofill.ContentType
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.LineBreak
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociPasswordField
import com.fernandocorreia.loci.core.designsystem.component.LociTextField
import com.fernandocorreia.loci.core.designsystem.component.Lockup
import com.fernandocorreia.loci.core.designsystem.component.Mascot
import com.fernandocorreia.loci.core.designsystem.component.MessageBanner
import com.fernandocorreia.loci.core.designsystem.component.SegmentedTabs
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/** Sign in or create an account. The app leaves it by itself once there is a session. */
@Composable
public fun SignInScreen(modifier: Modifier = Modifier) {
    SignInRoute(modifier)
}

@Composable
private fun SignInRoute(modifier: Modifier = Modifier, viewModel: SignInViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    var forgotPassword by rememberSaveable { mutableStateOf(false) }
    SignInContent(
        state = state,
        fields = viewModel.fields,
        onSwitchMode = viewModel::switchMode,
        onSubmit = viewModel::submit,
        onForgotPassword = { forgotPassword = true },
        modifier = modifier,
    )
    if (state.asksForCode) {
        MfaSheet(state.isLoading, state.codeError, onSubmit = viewModel::submitCode, onCancel = viewModel::cancelCode)
    }
    if (forgotPassword) ForgotPasswordSheet(onDismiss = { forgotPassword = false })
}

@Composable
internal fun SignInContent(
    state: SignInState,
    fields: SignInFields,
    onSwitchMode: (Boolean) -> Unit,
    onSubmit: () -> Unit,
    onForgotPassword: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(modifier.fillMaxSize(), color = LociTheme.colors.background) {
        Box(
            // The keyboard outside the scroll: inside it, the field being typed in counts as visible underneath.
            Modifier.imePadding().verticalScroll(rememberScrollState()).safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                Modifier.widthIn(max = 480.dp).padding(LociTheme.spacing.xxl),
                verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.xxl),
            ) {
                Header()
                SegmentedTabs(
                    options = listOf(stringResource(R.string.sign_in), stringResource(R.string.create_account)),
                    selected = if (state.isSignUp) 1 else 0,
                    onSelect = { onSwitchMode(it == 1) },
                )
                FormMessage(state.message)
                Form(state, fields, onSubmit, onForgotPassword)
            }
        }
    }
}

@Composable
private fun Header() {
    Column(
        Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.md),
    ) {
        Mascot(width = 120.dp, idle = true)
        Lockup(Modifier.semantics { heading() })
        Text(
            stringResource(R.string.tagline),
            style = MaterialTheme.typography.bodyMedium.copy(lineBreak = LineBreak.Heading),
            color = LociTheme.colors.mutedForeground,
            textAlign = TextAlign.Center,
        )
    }
}

/** A failed sign-in is felt and spoken, not only shown, and the form scrolls to it: the keyboard may be in the way. */
@Composable
internal fun FormMessage(message: Message?) {
    if (message == null) return
    val haptics = LocalHapticFeedback.current
    val place = remember { BringIntoViewRequester() }
    LaunchedEffect(message) {
        if (message.isError) haptics.performHapticFeedback(HapticFeedbackType.Reject)
        place.bringIntoView()
    }
    MessageBanner(message.text.asString(), message.isError, Modifier.bringIntoViewRequester(place))
}

@Composable
private fun Form(state: SignInState, fields: SignInFields, onSubmit: () -> Unit, onForgotPassword: () -> Unit) {
    val send = KeyboardActionHandler { onSubmit() }
    val confirm = remember { FocusRequester() }
    // Not the default "next": from a hardware keyboard that is the button that shows the password.
    val toConfirm = KeyboardActionHandler { confirm.requestFocus() }
    // Each row brings its own space, so a row that is not shown leaves none.
    val row = Modifier.padding(bottom = LociTheme.spacing.lg)
    Column {
        OnlyWhen(state.isSignUp) {
            LociTextField(
                fields.username,
                stringResource(R.string.username),
                DesignR.drawable.ic_person,
                modifier = row,
                placeholder = stringResource(R.string.username_hint),
                contentType = ContentType.NewUsername,
            )
        }
        LociTextField(
            fields.email,
            stringResource(R.string.email),
            DesignR.drawable.ic_mail,
            modifier = row,
            placeholder = stringResource(R.string.email_hint),
            keyboardType = KeyboardType.Email,
            contentType = if (state.isSignUp) ContentType.EmailAddress else ContentType.Username,
        )
        LociPasswordField(
            fields.password,
            stringResource(R.string.password),
            // The link below it is 48 dp high to tap, which is space enough.
            modifier = if (state.isSignUp) row else Modifier,
            placeholder = if (state.isSignUp) stringResource(R.string.password_new_hint) else "",
            imeAction = if (state.isSignUp) ImeAction.Next else ImeAction.Go,
            contentType = if (state.isSignUp) ContentType.NewPassword else ContentType.Password,
            onImeAction = if (state.isSignUp) toConfirm else send,
        )
        OnlyWhen(state.isSignUp) {
            LociPasswordField(
                fields.confirm,
                stringResource(R.string.password_confirm),
                modifier = row.focusRequester(confirm),
                placeholder = stringResource(R.string.password_confirm_hint),
                imeAction = ImeAction.Go,
                contentType = ContentType.NewPassword,
                onImeAction = send,
            )
        }
        OnlyWhen(!state.isSignUp) {
            Box(row.fillMaxWidth(), contentAlignment = Alignment.CenterEnd) {
                TextButton(onForgotPassword) {
                    Text(stringResource(R.string.forgot_password), style = MaterialTheme.typography.labelMedium)
                }
            }
        }
        LociButton(
            stringResource(if (state.isSignUp) R.string.create_account else R.string.sign_in),
            onClick = onSubmit,
            isLoading = state.isLoading,
        )
    }
}

/** What only one of the two modes has. With animations off it fades and nothing moves. */
@Composable
private fun OnlyWhen(isShown: Boolean, content: @Composable () -> Unit) {
    val still = LociTheme.reduceMotion
    AnimatedVisibility(
        visible = isShown,
        enter = if (still) fadeIn() else fadeIn() + expandVertically(),
        exit = if (still) fadeOut() else fadeOut() + shrinkVertically(),
    ) {
        content()
    }
}
