package com.fernandocorreia.loci.core.designsystem.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.R
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/** Any number of choices. [options] are ids with their names; a chosen id that is not among them stays chosen. */
@Composable
public fun ChipGrid(
    options: List<Pair<String, String>>,
    selected: Set<String>,
    onChange: (Set<String>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = LociTheme.colors
    FlowRow(
        modifier.fillMaxWidth().padding(horizontal = LociTheme.spacing.lg, vertical = LociTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(LociTheme.spacing.sm),
    ) {
        options.forEach { (id, name) ->
            val isOn = id in selected
            FilterChip(
                isOn,
                onClick = { onChange(if (isOn) selected - id else selected + id) },
                label = { Text(name, style = MaterialTheme.typography.bodyMedium) },
                leadingIcon =
                    if (isOn) {
                        { Icon(painterResource(R.drawable.ic_check), null, Modifier.size(FilterChipDefaults.IconSize)) }
                    } else {
                        null
                    },
                shape = CircleShape,
                colors =
                    FilterChipDefaults.filterChipColors(
                        containerColor = colors.muted,
                        labelColor = colors.foreground,
                        selectedContainerColor = colors.primary,
                        selectedLabelColor = colors.onPrimary,
                        selectedLeadingIconColor = colors.onPrimary,
                    ),
                border = if (isOn) null else BorderStroke(1.dp, colors.border),
            )
        }
    }
}
