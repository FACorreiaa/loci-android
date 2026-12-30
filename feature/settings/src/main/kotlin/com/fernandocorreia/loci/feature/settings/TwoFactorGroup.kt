package com.fernandocorreia.loci.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.text.input.KeyboardActionHandler
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.data.account.TwoFactorSetup
import com.fernandocorreia.loci.core.data.account.TwoFactorStatus
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociButtonStyle
import com.fernandocorreia.loci.core.designsystem.component.LociCard
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociQrCode
import com.fernandocorreia.loci.core.designsystem.component.LociRow
import com.fernandocorreia.loci.core.designsystem.component.LociTextField
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import kotlinx.coroutines.launch

private const val SHORTEST_CODE = 6
private const val LONGEST_CODE = 20

@Composable
internal fun TwoFactorRoute(viewModel: TwoFactorViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    TwoFactorGroup(
        state,
        viewModel.code,
        TwoFactorActions(
            onRetry = viewModel::load,
            onBegin = viewModel::begin,
            onCancel = viewModel::cancelSetup,
            onConfirm = viewModel::confirm,
            onRenew = viewModel::renewCodes,
            onTurnOff = viewModel::turnOff,
            onHideCodes = viewModel::hideCodes,
            onNoAuthenticator = viewModel::noAuthenticator,
        ),
    )
}

internal class TwoFactorActions(
    val onRetry: () -> Unit = {},
    val onBegin: () -> Unit = {},
    val onCancel: () -> Unit = {},
    val onConfirm: () -> Unit = {},
    val onRenew: () -> Unit = {},
    val onTurnOff: () -> Unit = {},
    val onHideCodes: () -> Unit = {},
    val onNoAuthenticator: () -> Unit = {},
)

/** Off, being set up, or on; with the recovery codes when there are new ones. */
@Composable
internal fun TwoFactorGroup(state: TwoFactorState, code: TextFieldState, actions: TwoFactorActions) {
    if (state.isHidden) return
    val status = state.status
    val setup = state.setup
    Column(verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.lg)) {
        LociGroup(title = stringResource(R.string.two_factor)) {
            if (status == null) {
                RowsNotLoaded(state.problem, actions.onRetry)
            } else {
                val answer = if (status.isOn) R.string.two_factor_on else R.string.two_factor_off
                LociRow(stringResource(R.string.two_factor_status)) { Value(stringResource(answer)) }
                if (status.isOn) {
                    LociRow(stringResource(R.string.two_factor_codes_left)) { Value(status.codesLeft.toString()) }
                }
            }
        }
        FormMessage(state.message)
        if (state.recoveryCodes.isNotEmpty()) RecoveryCodes(state.recoveryCodes, actions.onHideCodes)
        when {
            status == null -> Unit
            status.isOn -> TurnedOn(status, state.isBusy, code, actions)
            setup != null -> Setup(setup, state.isBusy, code, actions)
            else ->
                LociButton(
                    stringResource(R.string.two_factor_turn_on),
                    actions.onBegin,
                    style = LociButtonStyle.Secondary,
                    isLoading = state.isBusy,
                )
        }
    }
}

@Composable
private fun Value(text: String) {
    Text(text, style = MaterialTheme.typography.bodyMedium, color = LociTheme.colors.mutedForeground)
}

/** Above the button that asked for them, so on a small phone the page has to scroll: they show only this once. */
@Composable
private fun RecoveryCodes(codes: List<String>, onHide: () -> Unit) {
    val top = remember { BringIntoViewRequester() }
    LaunchedEffect(codes) { top.bringIntoView() }
    LociCard(Modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.md)) {
            Text(
                stringResource(R.string.recovery_codes_save),
                Modifier.bringIntoViewRequester(top),
                style = MaterialTheme.typography.bodyMedium,
            )
            SelectionContainer {
                Text(codes.joinToString("\n"), style = LociTheme.textStyles.coordinate, softWrap = false)
            }
            CopyButton(R.string.recovery_codes_copy, codes.joinToString("\n"))
            TextButton(onHide) { Text(stringResource(R.string.recovery_codes_saved)) }
        }
    }
}

@Composable
private fun Setup(setup: TwoFactorSetup, isBusy: Boolean, code: TextFieldState, actions: TwoFactorActions) {
    val opener = LocalUriHandler.current
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.lg),
    ) {
        Text(
            stringResource(R.string.two_factor_setup),
            Modifier.fillMaxWidth(),
            style = MaterialTheme.typography.bodyMedium,
        )
        LociButton(
            stringResource(R.string.two_factor_open_app),
            onClick = {
                try {
                    opener.openUri(setup.uri)
                } catch (expected: IllegalArgumentException) {
                    actions.onNoAuthenticator()
                }
            },
            style = LociButtonStyle.Secondary,
        )
        LociQrCode(setup.uri, stringResource(R.string.two_factor_qr), Modifier.widthIn(max = 200.dp))
        LociCard(Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.md)) {
                Text(stringResource(R.string.two_factor_key), style = MaterialTheme.typography.titleSmall)
                SelectionContainer { Text(setup.secret, style = LociTheme.textStyles.coordinate) }
                CopyButton(R.string.two_factor_key_copy, setup.secret)
            }
        }
        LociTextField(
            code,
            stringResource(R.string.two_factor_code),
            icon = null,
            placeholder = stringResource(R.string.two_factor_code_hint),
            maxLength = LONGEST_CODE,
            keyboardType = KeyboardType.Number,
            imeAction = ImeAction.Go,
            onImeAction = KeyboardActionHandler { if (code.isLongEnough()) actions.onConfirm() },
        )
        LociButton(
            stringResource(R.string.two_factor_confirm),
            actions.onConfirm,
            isLoading = isBusy,
            enabled = code.isLongEnough(),
        )
        TextButton(actions.onCancel) { Text(stringResource(DesignR.string.cancel)) }
    }
}

@Composable
private fun TurnedOn(status: TwoFactorStatus, isBusy: Boolean, code: TextFieldState, actions: TwoFactorActions) {
    Column(verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.md)) {
        LociTextField(
            code,
            stringResource(R.string.two_factor_current_code),
            icon = null,
            placeholder = stringResource(R.string.two_factor_code_hint),
            maxLength = LONGEST_CODE,
            imeAction = ImeAction.Done,
        )
        if (!status.isRequired) {
            Text(
                stringResource(R.string.two_factor_recovery_hint),
                style = MaterialTheme.typography.bodySmall,
                color = LociTheme.colors.mutedForeground,
            )
        }
        LociButton(
            stringResource(R.string.recovery_codes_new),
            actions.onRenew,
            style = LociButtonStyle.Secondary,
            enabled = code.isLongEnough() && !isBusy,
        )
        if (!status.isRequired) {
            LociButton(
                stringResource(R.string.two_factor_turn_off),
                actions.onTurnOff,
                style = LociButtonStyle.Danger,
                enabled = code.isLongEnough() && !isBusy,
            )
        }
    }
}

/** Copies a secret and says so. */
@Composable
private fun CopyButton(@StringRes label: Int, secret: String) {
    val clipboard = LocalClipboard.current
    val scope = rememberCoroutineScope()
    var isCopied by remember(secret) { mutableStateOf(false) }
    LociButton(
        stringResource(if (isCopied) R.string.copied else label),
        onClick = {
            scope.launch {
                clipboard.setSecret(secret)
                isCopied = true
            }
        },
        style = LociButtonStyle.Secondary,
    )
}

private fun TextFieldState.isLongEnough(): Boolean = text.count { !it.isWhitespace() } >= SHORTEST_CODE
