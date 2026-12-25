package com.fernandocorreia.loci.feature.settings

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.LociRow
import com.fernandocorreia.loci.core.designsystem.component.PageColumn
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.text.asString
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/** Password, address, second factor and devices. */
@Composable
public fun SecurityScreen(onOpen: (SecurityForm) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    SecurityContent(onOpen, onBack, modifier) {
        TwoFactorRoute()
        DevicesRoute()
    }
}

@Composable
internal fun SecurityContent(
    onOpen: (SecurityForm) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    groups: @Composable () -> Unit,
) {
    LociPage(stringResource(R.string.page_security), modifier, onBack) { padding ->
        PageColumn(padding) {
            LociGroup {
                SecurityForm.entries.forEach { form -> LociRow(stringResource(form.title), onClick = { onOpen(form) }) }
            }
            groups()
        }
    }
}

/** In place of a group's rows while they load, or why they did not. */
@Composable
internal fun RowsNotLoaded(problem: UiText?, onRetry: () -> Unit) {
    if (problem == null) {
        Box(Modifier.fillMaxWidth().padding(LociTheme.spacing.lg), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(Modifier.size(24.dp), color = LociTheme.colors.primary, strokeWidth = 2.dp)
        }
    } else {
        LociRow(problem.asString(), subtitle = stringResource(DesignR.string.try_again), onClick = onRetry)
    }
}
