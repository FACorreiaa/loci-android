package com.fernandocorreia.loci.core.designsystem.component

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/** Two or three choices side by side, the chosen one on a card that slides to it. */
@Composable
public fun SegmentedTabs(
    options: List<String>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LociTheme.colors
    val radius = LociTheme.radii.inset
    val position by
        animateFloatAsState(
            targetValue = selected.toFloat(),
            animationSpec = if (LociTheme.reduceMotion) snap() else spring(dampingRatio = 0.8f, stiffness = 320f),
            label = "segment",
        )
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(colors.muted.copy(alpha = 0.5f))
            .padding(4.dp)
            .height(IntrinsicSize.Min)
            .drawBehind {
                val card = size.copy(width = size.width / options.size)
                val steps = if (layoutDirection == LayoutDirection.Rtl) options.lastIndex - position else position
                val corner = CornerRadius(radius.toPx())
                val left = Offset(card.width * steps, 0f)
                drawRoundRect(colors.card, left, card, corner)
                // In Dark the card is almost the colour behind it.
                drawRoundRect(colors.border, left, card, corner, Stroke(1.dp.toPx()))
            }
            .selectableGroup()
    ) {
        options.forEachIndexed { index, option ->
            Box(
                Modifier.weight(1f)
                    .fillMaxHeight()
                    .heightIn(min = 48.dp)
                    .clip(MaterialTheme.shapes.small)
                    .selectable(index == selected, role = Role.Tab) { onSelect(index) }
                    .padding(horizontal = LociTheme.spacing.xs),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    option,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = if (index == selected) colors.foreground else colors.mutedForeground,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}
