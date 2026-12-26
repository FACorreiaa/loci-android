package com.fernandocorreia.loci.feature.settings.planning

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fernandocorreia.loci.core.designsystem.component.ChipGrid
import com.fernandocorreia.loci.core.designsystem.component.LociChoiceRow
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociStepperRow
import com.fernandocorreia.loci.core.designsystem.component.LociSwitchRow
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.planning.Span
import com.fernandocorreia.loci.core.domain.planning.TravelProfileOptions

@Composable
internal fun Sections(content: @Composable () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.xxl)) { content() }
}

@Composable
internal fun SwitchRow(@StringRes title: Int, isOn: Boolean, enabled: Boolean = true, onChange: (Boolean) -> Unit) {
    LociSwitchRow(stringResource(title), isOn, onChange, enabled = enabled)
}

@Composable
internal fun OptionGroup(
    @StringRes title: Int,
    options: List<String>,
    chosen: Set<String>,
    onChange: (Set<String>) -> Unit,
) {
    LociGroup(title = stringResource(title)) {
        ChipGrid(options.map { it to TravelProfileOptions.label(it) }, chosen, onChange)
    }
}

@Composable
internal fun OptionRow(@StringRes title: Int, options: List<String>, chosen: String, onSelect: (String) -> Unit) {
    LociChoiceRow(stringResource(title), options, chosen, onSelect) { TravelProfileOptions.label(it) }
}

@Composable
internal fun NumberRow(
    @StringRes title: Int,
    value: Double,
    bounds: Span,
    step: Double,
    onChange: (Double) -> Unit,
) {
    LociStepperRow(
        stringResource(title, value.toInt()),
        canDecrease = value > bounds.from,
        canIncrease = value < bounds.to,
        onStep = { onChange((value + it * step).coerceIn(bounds.from, bounds.to)) },
    )
}

/** Neither end can pass the other. */
@Composable
internal fun SpanRows(
    @StringRes from: Int,
    @StringRes to: Int,
    span: Span,
    bounds: Span,
    step: Double,
    onChange: (Span) -> Unit,
) {
    NumberRow(from, span.from, Span(bounds.from, span.to), step) { onChange(span.copy(from = it)) }
    NumberRow(to, span.to, Span(span.from, bounds.to), step) { onChange(span.copy(to = it)) }
}
