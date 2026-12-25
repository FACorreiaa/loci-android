package com.fernandocorreia.loci.core.designsystem.component

import androidx.annotation.DrawableRes
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/** Rows that belong together, on one card, with their name above and a note below. */
@Composable
public fun LociGroup(
    modifier: Modifier = Modifier,
    title: String? = null,
    footer: String? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(modifier, verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.sm)) {
        if (title != null) GroupTitle(title, Modifier.padding(horizontal = LociTheme.spacing.lg))
        LociCard(
            Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(vertical = LociTheme.spacing.xs),
            content = content,
        )
        if (footer != null) {
            Text(
                footer,
                Modifier.padding(horizontal = LociTheme.spacing.lg),
                style = MaterialTheme.typography.bodySmall,
                color = LociTheme.colors.mutedForeground,
            )
        }
    }
}

/** TalkBack jumps from one of these to the next. */
@Composable
public fun GroupTitle(text: String, modifier: Modifier = Modifier) {
    Text(
        text,
        modifier.semantics { heading() },
        style = MaterialTheme.typography.titleSmall,
        color = LociTheme.colors.mutedForeground,
    )
}

/** A line of a [LociGroup]. Without [onClick] it only says something. */
@Composable
public fun LociRow(
    title: String,
    modifier: Modifier = Modifier,
    @DrawableRes icon: Int? = null,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null,
    trailing: (@Composable () -> Unit)? = null,
) {
    val tapped =
        if (onClick == null) modifier.semantics(mergeDescendants = true) {}
        else modifier.clickable(role = Role.Button, onClick = onClick)
    Row(
        tapped
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .padding(horizontal = LociTheme.spacing.lg, vertical = LociTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(LociTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (icon != null) Icon(painterResource(icon), null, Modifier.size(24.dp), tint = LociTheme.colors.primary)
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = LociTheme.colors.mutedForeground,
                )
            }
        }
        trailing?.invoke()
    }
}

/** One of several choices, of which one holds. */
@Composable
public fun LociRadioRow(title: String, isSelected: Boolean, onSelect: () -> Unit, modifier: Modifier = Modifier) {
    Row(
        modifier
            .fillMaxWidth()
            .selectable(isSelected, role = Role.RadioButton, onClick = onSelect)
            .heightIn(min = 52.dp)
            .padding(horizontal = LociTheme.spacing.lg, vertical = LociTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(LociTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        RadioButton(
            isSelected,
            onClick = null,
            colors =
                RadioButtonDefaults.colors(
                    selectedColor = LociTheme.colors.primary,
                    unselectedColor = LociTheme.colors.mutedForeground,
                ),
        )
        Text(title, style = MaterialTheme.typography.bodyLarge)
    }
}
