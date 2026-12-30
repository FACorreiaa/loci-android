package com.fernandocorreia.loci.core.designsystem.component

import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.fernandocorreia.loci.core.designsystem.R
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/** Asks before something that cannot be taken back. [confirm] names what will happen, never "OK". */
@Composable
public fun LociConfirmDialog(
    title: String,
    message: String,
    confirm: String,
    onConfirm: () -> Unit,
    onCancel: () -> Unit,
    modifier: Modifier = Modifier,
) {
    AlertDialog(
        onDismissRequest = onCancel,
        confirmButton = { TextButton(onConfirm) { Text(confirm, color = LociTheme.colors.destructive) } },
        modifier = modifier,
        dismissButton = {
            TextButton(onCancel) { Text(stringResource(R.string.cancel), color = LociTheme.colors.foreground) }
        },
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = { Text(message, style = MaterialTheme.typography.bodyMedium) },
        containerColor = LociTheme.colors.card,
        titleContentColor = LociTheme.colors.foreground,
        textContentColor = LociTheme.colors.mutedForeground,
    )
}
