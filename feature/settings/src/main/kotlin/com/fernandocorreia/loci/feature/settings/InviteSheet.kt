package com.fernandocorreia.loci.feature.settings

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.data.social.InviteLink
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.component.EmptyState
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociQrCode
import com.fernandocorreia.loci.core.designsystem.text.asString
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/** The account's invite link: a code to show, and a button to send it with any app that can. */
@Composable
internal fun InviteSheet(onDismiss: () -> Unit, viewModel: InviteViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.load() }
    InviteSheetContent(state, viewModel::load, onDismiss)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun InviteSheetContent(state: InviteState, onRetry: () -> Unit, onDismiss: () -> Unit) {
    val invite = state.invite
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        containerColor = LociTheme.colors.background,
        contentColor = LociTheme.colors.foreground,
    ) {
        Column(
            Modifier.verticalScroll(rememberScrollState())
                .fillMaxWidth()
                .padding(horizontal = LociTheme.spacing.xl)
                .padding(bottom = LociTheme.spacing.xl),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.lg),
        ) {
            Text(
                stringResource(R.string.invite_title),
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            when {
                invite != null -> Invite(invite)
                state.problem != null ->
                    EmptyState(state.problem.asString()) {
                        LociButton(stringResource(DesignR.string.try_again), onRetry)
                    }
                else -> CircularProgressIndicator(color = LociTheme.colors.primary)
            }
            TextButton(onDismiss) { Text(stringResource(R.string.done)) }
        }
    }
}

@Composable
private fun Invite(invite: InviteLink) {
    val context = LocalContext.current
    val message = invite.message.ifEmpty { stringResource(R.string.invite_message) }
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.lg),
    ) {
        LociQrCode(invite.url, stringResource(R.string.invite_qr), Modifier.widthIn(max = 240.dp))
        Text(
            stringResource(R.string.invite_hint),
            style = MaterialTheme.typography.bodyMedium,
            color = LociTheme.colors.mutedForeground,
            textAlign = TextAlign.Center,
        )
        LociButton(stringResource(R.string.invite), onClick = { context.share("$message ${invite.url}") })
    }
}

/** The system lists the apps that can send it. The app picks no one and sends nothing itself. */
private fun Context.share(text: String) {
    val message = Intent(Intent.ACTION_SEND).setType("text/plain").putExtra(Intent.EXTRA_TEXT, text)
    startActivity(Intent.createChooser(message, null))
}
