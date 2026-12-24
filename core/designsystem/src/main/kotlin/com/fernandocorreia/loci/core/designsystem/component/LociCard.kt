package com.fernandocorreia.loci.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/** A flat card: the card fill and a 1 dp border, never a shadow. */
@Composable
public fun LociCard(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues = PaddingValues(LociTheme.spacing.lg),
    content: @Composable ColumnScope.() -> Unit,
) {
    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.medium,
        color = LociTheme.colors.card,
        contentColor = LociTheme.colors.foreground,
        border = BorderStroke(1.dp, LociTheme.colors.border),
    ) {
        Column(Modifier.padding(contentPadding), content = content)
    }
}
