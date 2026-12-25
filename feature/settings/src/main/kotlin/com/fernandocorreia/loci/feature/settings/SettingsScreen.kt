package com.fernandocorreia.loci.feature.settings

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.LociRow
import com.fernandocorreia.loci.core.designsystem.component.PageColumn

/** Every settings page. There is none for the plan: the app sells nothing. */
@Composable
public fun SettingsScreen(onOpen: (SettingsPage) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    LociPage(stringResource(R.string.settings), modifier, onBack) { padding ->
        PageColumn(padding) {
            SettingsPage.entries
                .groupBy { it.group }
                .forEach { (group, pages) ->
                    LociGroup(title = stringResource(group)) {
                        pages.forEach { page ->
                            LociRow(
                                stringResource(page.title),
                                icon = page.icon,
                                subtitle = page.hint?.let { stringResource(it) },
                                onClick = { onOpen(page) },
                            )
                        }
                    }
                }
        }
    }
}
