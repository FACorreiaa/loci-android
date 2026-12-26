package com.fernandocorreia.loci.core.designsystem.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.toggleable
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.disabled
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.R
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme

/** What a locked part of a form fades to. */
internal const val DISABLED = 0.5f

/** A line of a [LociGroup] that is on or off. The whole line is the switch. */
@Composable
public fun LociSwitchRow(
    title: String,
    isOn: Boolean,
    onChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    subtitle: String? = null,
    enabled: Boolean = true,
) {
    Row(
        modifier
            .fillMaxWidth()
            .toggleable(isOn, enabled, Role.Switch, onValueChange = onChange)
            .alpha(if (enabled) 1f else DISABLED)
            .heightIn(min = 52.dp)
            .padding(horizontal = LociTheme.spacing.lg, vertical = LociTheme.spacing.sm),
        horizontalArrangement = Arrangement.spacedBy(LociTheme.spacing.lg),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = LociTheme.colors.mutedForeground)
            }
        }
        LociSwitch(isOn, onChange = null)
    }
}

/** A switch on its own, for a line that also opens something. Without [onChange] the line around it is the switch. */
@Composable
public fun LociSwitch(isOn: Boolean, onChange: ((Boolean) -> Unit)?, modifier: Modifier = Modifier) {
    val colors = LociTheme.colors
    Switch(
        isOn,
        onChange,
        modifier,
        colors =
            SwitchDefaults.colors(
                checkedThumbColor = colors.onPrimary,
                checkedTrackColor = colors.primary,
                uncheckedThumbColor = colors.mutedForeground,
                uncheckedTrackColor = colors.muted,
                uncheckedBorderColor = colors.mutedForeground,
            ),
    )
}

/** A number, written into [title], with a button on each side of it. [onStep] gets -1 or 1. */
@Composable
public fun LociStepperRow(
    title: String,
    canDecrease: Boolean,
    canIncrease: Boolean,
    onStep: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier.fillMaxWidth().heightIn(min = 52.dp).padding(start = LociTheme.spacing.lg, end = LociTheme.spacing.xs),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, Modifier.weight(1f), style = MaterialTheme.typography.bodyLarge)
        IconButton({ onStep(-1) }, enabled = canDecrease) {
            Icon(painterResource(R.drawable.ic_remove), stringResource(R.string.less, title))
        }
        IconButton({ onStep(1) }, enabled = canIncrease) {
            Icon(painterResource(R.drawable.ic_add), stringResource(R.string.more, title))
        }
    }
}

/** One of several choices, of which only the chosen one shows until the line is tapped. */
@Composable
public fun <T> LociChoiceRow(
    title: String,
    options: List<T>,
    selected: T,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    label: @Composable (T) -> String,
) {
    var isOpen by remember { mutableStateOf(false) }
    val locked = if (enabled) Modifier else Modifier.alpha(DISABLED).semantics { disabled() }
    Box(modifier) {
        LociRow(
            title,
            locked,
            subtitle = label(selected),
            onClick = if (enabled) ({ isOpen = true }) else null,
        ) {
            Icon(painterResource(R.drawable.ic_arrow_drop_down), null, tint = LociTheme.colors.mutedForeground)
        }
        DropdownMenu(isOpen, onDismissRequest = { isOpen = false }, containerColor = LociTheme.colors.card) {
            options.forEach { option ->
                DropdownMenuItem(
                    text = { Text(label(option), style = MaterialTheme.typography.bodyLarge) },
                    onClick = {
                        isOpen = false
                        onSelect(option)
                    },
                    trailingIcon =
                        if (option == selected) {
                            { Icon(painterResource(R.drawable.ic_check), stringResource(R.string.chosen)) }
                        } else {
                            null
                        },
                )
            }
        }
    }
}
