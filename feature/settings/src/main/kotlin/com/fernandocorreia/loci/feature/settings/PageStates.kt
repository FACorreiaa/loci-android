package com.fernandocorreia.loci.feature.settings

import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.component.EmptyState
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.PageCenter
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.text.asString
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/** Before a page has something to show: a spinner, or why it could not load. Never an empty form that would save. */
@Composable
internal fun NotLoaded(problem: UiText?, onRetry: () -> Unit, padding: PaddingValues, modifier: Modifier = Modifier) {
    PageCenter(padding, modifier) {
        if (problem == null) {
            CircularProgressIndicator(color = LociTheme.colors.primary)
        } else {
            EmptyState(problem.asString()) {
                LociButton(stringResource(DesignR.string.try_again), onRetry, Modifier.widthIn(max = 240.dp))
            }
        }
    }
}

@Composable
internal fun SaveAction(isSaving: Boolean, isEnabled: Boolean, onSave: () -> Unit) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (isSaving) {
            CircularProgressIndicator(Modifier.size(24.dp), color = LociTheme.colors.primary, strokeWidth = 2.dp)
        }
        TextButton(onSave, enabled = isEnabled && !isSaving) { Text(stringResource(R.string.save)) }
    }
}
