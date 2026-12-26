package com.fernandocorreia.loci.feature.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociButtonStyle
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociRow
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle

@Composable
internal fun DevicesRoute(viewModel: DevicesViewModel = hiltViewModel()) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    DevicesGroup(state, viewModel::load, viewModel::end, viewModel::endOthers)
}

@Composable
internal fun DevicesGroup(
    state: DevicesState,
    onRetry: () -> Unit,
    onEnd: (String) -> Unit,
    onEndOthers: () -> Unit,
) {
    val rows = state.rows
    Column(verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.lg)) {
        FormMessage(state.message)
        LociGroup(title = stringResource(R.string.devices)) {
            if (rows == null) {
                RowsNotLoaded(state.problem, onRetry)
            } else {
                rows.forEach { row -> Device(row, canEnd = state.canEnd && !row.isCurrent && !state.isBusy, onEnd) }
            }
        }
        if (state.canEnd && rows.orEmpty().size > 1) {
            LociButton(
                stringResource(R.string.devices_end_others),
                onEndOthers,
                style = LociButtonStyle.Danger,
                isLoading = state.isBusy,
            )
        }
    }
}

@Composable
private fun Device(row: DeviceRow, canEnd: Boolean, onEnd: (String) -> Unit) {
    val locale = LocalConfiguration.current.locales[0]
    val name = row.name ?: stringResource(R.string.device_unknown)
    val since = row.since?.let { DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale).format(it) }
    val here = if (row.isCurrent) stringResource(R.string.device_this) else null
    LociRow(
        name,
        subtitle = listOfNotNull(here, since).joinToString(" · ").ifEmpty { null },
        trailing =
            if (canEnd) {
                {
                    val spoken = stringResource(R.string.device_end_spoken, name)
                    TextButton({ onEnd(row.id) }, Modifier.semantics { contentDescription = spoken }) {
                        Text(stringResource(R.string.sign_out), color = LociTheme.colors.destructive)
                    }
                }
            } else {
                null
            },
    )
}
