package com.fernandocorreia.loci.feature.auth

import androidx.annotation.DrawableRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/** A short form over the sign-in screen: an icon, what it is for, the fields, and a way out. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun FormSheet(
    @DrawableRes icon: Int,
    title: String,
    message: String,
    dismissLabel: String,
    onDismiss: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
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
            Icon(painterResource(icon), null, Modifier.size(48.dp), tint = LociTheme.colors.accent)
            Text(
                title,
                Modifier.semantics { heading() },
                style = MaterialTheme.typography.titleLarge,
                textAlign = TextAlign.Center,
            )
            Text(
                message,
                style = MaterialTheme.typography.bodyMedium,
                color = LociTheme.colors.mutedForeground,
                textAlign = TextAlign.Center,
            )
            content()
            TextButton(onDismiss) { Text(dismissLabel) }
        }
    }
}
