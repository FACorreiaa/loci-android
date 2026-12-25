package com.fernandocorreia.loci.feature.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.data.account.AccountDataRepository
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.GroupTitle
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociButtonStyle
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.LociTextField
import com.fernandocorreia.loci.core.designsystem.component.PageColumn
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** Take everything along, or leave for good. */
@Composable
public fun AccountDataScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    AccountDataRoute(onBack, modifier)
}

@Composable
private fun AccountDataRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: AccountDataViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current.applicationContext
    val dialog =
        rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("application/json")) { place ->
            if (place == null) viewModel.cancelled() else viewModel.save { context.write(it, place) }
        }
    val name = state.asksWhereFor
    LaunchedEffect(name) {
        if (name != null) {
            viewModel.asked()
            try {
                dialog.launch(name)
            } catch (expected: ActivityNotFoundException) {
                viewModel.cancelled(R.string.export_no_app)
            }
        }
    }
    AccountDataContent(state, viewModel.confirmation, viewModel::export, viewModel::delete, onBack, modifier)
}

@Composable
internal fun AccountDataContent(
    state: AccountDataState,
    confirmation: TextFieldState,
    onExport: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    LociPage(stringResource(R.string.page_data), modifier, onBack) { padding ->
        PageColumn(padding) {
            Part(R.string.export_title, R.string.export_hint) {
                FormMessage(state.exportMessage)
                LociButton(
                    stringResource(R.string.export),
                    onExport,
                    style = LociButtonStyle.Secondary,
                    isLoading = state.isExporting,
                )
            }
            Part(R.string.delete_title, R.string.delete_hint) {
                FormMessage(state.deleteMessage)
                LociTextField(
                    confirmation,
                    stringResource(R.string.delete_type, AccountDataRepository.CONFIRMATION),
                    icon = null,
                    capitalization = KeyboardCapitalization.Characters,
                    imeAction = ImeAction.Done,
                )
                LociButton(
                    stringResource(R.string.delete),
                    onDelete,
                    style = LociButtonStyle.Danger,
                    isLoading = state.isDeleting,
                    enabled = confirmation.text.toString() == AccountDataRepository.CONFIRMATION,
                )
            }
        }
    }
}

@Composable
private fun Part(@StringRes title: Int, @StringRes hint: Int, content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.md)) {
        GroupTitle(stringResource(title))
        Text(stringResource(hint), style = MaterialTheme.typography.bodyMedium)
        content()
    }
}

/** False when it could not be written; then the empty file the dialog made goes away again. */
private suspend fun Context.write(content: ByteArray, place: Uri): Boolean =
    withContext(Dispatchers.IO) {
        try {
            requireNotNull(contentResolver.openOutputStream(place, "wt")).use { it.write(content) }
            true
        } catch (@Suppress("TooGenericExceptionCaught") expected: Exception) {
            // The place belongs to another app, which fails in its own ways.
            discard(place)
            false
        }
    }

private fun Context.discard(place: Uri) {
    try {
        DocumentsContract.deleteDocument(contentResolver, place)
    } catch (@Suppress("TooGenericExceptionCaught") expected: Exception) {
        // Not every place can delete. Then an empty file stays.
    }
}
