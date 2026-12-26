package com.fernandocorreia.loci.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.theme.LociColors
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/** The full-width button of a form. While [isLoading] it shows a spinner and ignores taps, in its own colours. */
@Composable
public fun LociButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: LociButtonStyle = LociButtonStyle.Primary,
    isLoading: Boolean = false,
    enabled: Boolean = true,
) {
    val primary = style == LociButtonStyle.Primary
    Button(
        onClick = { if (!isLoading) onClick() },
        modifier = modifier.fillMaxWidth().heightIn(min = 50.dp),
        enabled = enabled,
        shape = MaterialTheme.shapes.medium,
        colors =
            ButtonDefaults.buttonColors(
                containerColor = if (primary) LociColors.PrimaryFill else LociTheme.colors.card,
                contentColor =
                    when (style) {
                        LociButtonStyle.Primary -> Color.White
                        LociButtonStyle.Secondary -> LociTheme.colors.foreground
                        LociButtonStyle.Danger -> LociTheme.colors.destructive
                    },
            ),
        border =
            when (style) {
                LociButtonStyle.Primary -> null
                LociButtonStyle.Secondary -> BorderStroke(1.dp, LociTheme.colors.mutedForeground)
                LociButtonStyle.Danger -> BorderStroke(1.dp, LociTheme.colors.destructive)
            },
        contentPadding = PaddingValues(horizontal = LociTheme.spacing.lg, vertical = LociTheme.spacing.md),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(LociTheme.spacing.sm),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (isLoading) {
                CircularProgressIndicator(Modifier.size(18.dp), color = LocalContentColor.current, strokeWidth = 2.dp)
            }
            Text(text, style = MaterialTheme.typography.labelLarge, textAlign = TextAlign.Center)
        }
    }
}
