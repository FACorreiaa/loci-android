package com.fernandocorreia.loci.feature.settings

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.foundation.text.input.rememberTextFieldState
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.LociRadioRow
import com.fernandocorreia.loci.core.designsystem.component.LociRow
import com.fernandocorreia.loci.core.designsystem.component.LociTextField
import com.fernandocorreia.loci.core.designsystem.component.PageColumn
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.account.Region
import com.fernandocorreia.loci.core.domain.account.TimeZones
import com.fernandocorreia.loci.core.domain.account.Units

/** The zone of the person's trip days, and how distances and prices are written. */
@Composable
public fun RegionScreen(onBack: () -> Unit, modifier: Modifier = Modifier) {
    RegionRoute(onBack, modifier)
}

@Composable
private fun RegionRoute(
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: RegionViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    RegionContent(state, viewModel::choose, viewModel::load, viewModel::save, onBack, modifier)
}

@Composable
internal fun RegionContent(
    state: RegionState,
    onChoose: (Region) -> Unit,
    onRetry: () -> Unit,
    onSave: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var picksZone by rememberSaveable { mutableStateOf(false) }
    val region = state.chosen
    LociPage(
        stringResource(R.string.page_region),
        modifier,
        onBack,
        actions = { SaveAction(state.isSaving, state.hasChanges, onSave) },
    ) { padding ->
        if (region == null) {
            NotLoaded(state.problem, onRetry, padding)
        } else {
            PageColumn(padding) {
                FormMessage(state.message)
                LociGroup(footer = stringResource(R.string.time_zone_hint)) {
                    LociRow(
                        stringResource(R.string.time_zone),
                        subtitle = TimeZones.label(region.timeZone),
                        icon = R.drawable.ic_schedule,
                        onClick = { picksZone = true },
                    )
                }
                LociGroup(title = stringResource(R.string.units)) {
                    Units.entries.forEach { units ->
                        val name = if (units == Units.Metric) R.string.units_metric else R.string.units_imperial
                        LociRadioRow(
                            stringResource(name),
                            isSelected = units == region.units,
                            onSelect = { onChoose(region.copy(units = units)) },
                        )
                    }
                }
                LociGroup(title = stringResource(R.string.currency)) {
                    // One set elsewhere stays in the list, or saving the units would seem to change it.
                    (Region.CURRENCIES + region.currency).distinct().forEach { code ->
                        LociRadioRow(
                            currencyName(code)?.let { stringResource(it) } ?: code,
                            isSelected = code == region.currency,
                            onSelect = { onChoose(region.copy(currency = code)) },
                        )
                    }
                }
            }
            if (picksZone) {
                TimeZoneSheet(
                    region.timeZone,
                    onPick = {
                        picksZone = false
                        onChoose(region.copy(timeZone = it))
                    },
                    onDismiss = { picksZone = false },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimeZoneSheet(selected: String, onPick: (String) -> Unit, onDismiss: () -> Unit) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState =
            rememberBottomSheetState(
                initialValue = SheetValue.Hidden,
                enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded),
            ),
        containerColor = LociTheme.colors.background,
        contentColor = LociTheme.colors.foreground,
    ) {
        TimeZoneList(selected, onPick)
    }
}

@Composable
internal fun TimeZoneList(
    selected: String,
    onPick: (String) -> Unit,
    modifier: Modifier = Modifier,
    query: TextFieldState = rememberTextFieldState(),
) {
    val text = query.text.toString()
    val zones = remember(text) { TimeZones.matching(text) }
    Column(modifier.fillMaxHeight(SHEET_HEIGHT).imePadding()) {
        LociTextField(
            query,
            stringResource(R.string.time_zone),
            icon = R.drawable.ic_language,
            modifier = Modifier.padding(horizontal = LociTheme.spacing.lg),
            placeholder = stringResource(R.string.time_zone_search),
            imeAction = ImeAction.Search,
        )
        if (zones.isEmpty()) {
            Text(
                stringResource(R.string.time_zone_none),
                Modifier.padding(LociTheme.spacing.lg).semantics { liveRegion = LiveRegionMode.Polite },
                style = MaterialTheme.typography.bodyMedium,
                color = LociTheme.colors.mutedForeground,
            )
        }
        LazyColumn(Modifier.weight(1f)) {
            items(zones, key = { it }) { zone ->
                LociRadioRow(TimeZones.label(zone), isSelected = zone == selected, onSelect = { onPick(zone) })
            }
        }
    }
}

private const val SHEET_HEIGHT = 0.9f

@StringRes
private fun currencyName(code: String): Int? =
    when (code) {
        "EUR" -> R.string.currency_eur
        "GBP" -> R.string.currency_gbp
        "USD" -> R.string.currency_usd
        "CHF" -> R.string.currency_chf
        "JPY" -> R.string.currency_jpy
        "CAD" -> R.string.currency_cad
        "AUD" -> R.string.currency_aud
        "BRL" -> R.string.currency_brl
        else -> null
    }
