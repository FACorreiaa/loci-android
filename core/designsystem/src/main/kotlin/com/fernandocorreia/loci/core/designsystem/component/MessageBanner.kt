package com.fernandocorreia.loci.core.designsystem.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.R
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

private const val TINT = 0.08f

/** What happened to a form, above its fields. TalkBack reads it when it appears. */
@Composable
public fun MessageBanner(text: String, isError: Boolean, modifier: Modifier = Modifier) {
    val color = if (isError) LociTheme.colors.destructive else LociTheme.colors.success
    Row(
        modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.medium)
            .background(color.copy(alpha = TINT))
            .padding(LociTheme.spacing.md)
            .semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
        horizontalArrangement = Arrangement.spacedBy(LociTheme.spacing.sm),
    ) {
        Icon(
            painterResource(if (isError) R.drawable.ic_warning else R.drawable.ic_check_circle),
            contentDescription = null,
            modifier = Modifier.size(18.dp),
            tint = color,
        )
        Text(text, style = MaterialTheme.typography.labelMedium, color = color)
    }
}
