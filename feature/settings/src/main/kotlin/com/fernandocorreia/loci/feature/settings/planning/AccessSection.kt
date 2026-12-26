package com.fernandocorreia.loci.feature.settings.planning

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.GroupTitle
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociButtonStyle
import com.fernandocorreia.loci.core.designsystem.component.LociChoiceRow
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociTextArea
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.planning.AccessDraft
import com.fernandocorreia.loci.core.domain.planning.AccessNeed
import com.fernandocorreia.loci.core.domain.planning.AccessNeeds
import com.fernandocorreia.loci.core.domain.planning.Mobility
import com.fernandocorreia.loci.core.domain.planning.Slope
import com.fernandocorreia.loci.feature.settings.R

/**
 * What the person needs on the way. Health data, so everything is locked until they switch on the consent, which starts
 * off and is a choice of its own. Needs that are stored with consent open unlocked, with a way to delete them.
 */
@Composable
internal fun AccessSection(
    access: AccessDraft,
    notes: TextFieldState,
    onEdit: (AccessDraft) -> Unit,
    onDelete: () -> Unit,
) {
    val needs = access.needs
    val isOpen = access.canEdit
    val onNeeds: (AccessNeeds) -> Unit = { onEdit(access.copy(needs = it)) }
    Sections {
        if (access.stored == null || access.isDeleted) {
            LociGroup(
                title = stringResource(R.string.access_title),
                footer = stringResource(R.string.access_explained),
            ) {
                SwitchRow(R.string.access_consent, access.hasConsent) { onEdit(access.copy(hasConsent = it)) }
            }
        }
        MovingGroup(needs, isOpen, onNeeds)
        LociGroup(title = stringResource(R.string.access_rest_title)) {
            MinutesRow(R.string.access_rest, AccessNeeds.REST, needs.restEvery, isOpen, R.string.access_no_need) {
                onNeeds(needs.copy(restEvery = it))
            }
            NeedRow(R.string.access_seating, AccessNeed.Seating, needs, isOpen, onNeeds)
            NeedRow(R.string.access_toilet, AccessNeed.AccessibleToilet, needs, isOpen, onNeeds)
            NeedRow(R.string.access_fatigue, AccessNeed.FatigueOrPain, needs, isOpen, onNeeds)
        }
        LociGroup(title = stringResource(R.string.access_senses)) {
            NeedRow(R.string.access_low_vision, AccessNeed.LowVision, needs, isOpen, onNeeds)
            NeedRow(R.string.access_blind, AccessNeed.Blind, needs, isOpen, onNeeds)
            NeedRow(R.string.access_deaf, AccessNeed.DeafOrHardOfHearing, needs, isOpen, onNeeds)
            NeedRow(R.string.access_sensory, AccessNeed.SensorySensitive, needs, isOpen, onNeeds)
            NeedRow(R.string.access_quiet, AccessNeed.QuietTimes, needs, isOpen, onNeeds)
            NeedRow(R.string.access_predictable, AccessNeed.PredictablePlan, needs, isOpen, onNeeds)
        }
        LociGroup(title = stringResource(R.string.access_company)) {
            NeedRow(R.string.access_service_animal, AccessNeed.ServiceAnimal, needs, isOpen, onNeeds)
            NeedRow(R.string.access_companion, AccessNeed.Companion, needs, isOpen, onNeeds)
        }
        OwnWords(notes, isOpen)
        if (access.stored != null) Deletion(access.isDeleted, onDelete)
    }
}

@Composable
private fun MovingGroup(needs: AccessNeeds, isOpen: Boolean, onEdit: (AccessNeeds) -> Unit) {
    LociGroup(title = stringResource(R.string.access_moving)) {
        LociChoiceRow(
            stringResource(R.string.access_mobility),
            Mobility.entries,
            needs.mobility,
            onSelect = { onEdit(needs.copy(mobility = it)) },
            enabled = isOpen,
        ) {
            stringResource(it.label)
        }
        MinutesRow(R.string.access_walk_stop, AccessNeeds.PER_STOP, needs.walkPerStop, isOpen) {
            onEdit(needs.copy(walkPerStop = it))
        }
        MinutesRow(R.string.access_walk_day, AccessNeeds.PER_DAY, needs.walkPerDay, isOpen) {
            onEdit(needs.copy(walkPerDay = it))
        }
        NeedRow(R.string.access_step_free, AccessNeed.StepFree, needs, isOpen, onEdit)
        NeedRow(R.string.access_stroller, AccessNeed.Stroller, needs, isOpen, onEdit)
        if (needs.isStepFree) {
            LociChoiceRow(
                stringResource(R.string.access_slopes),
                Slope.entries,
                needs.slope,
                onSelect = { onEdit(needs.copy(slope = it)) },
                enabled = isOpen,
            ) {
                stringResource(it.label)
            }
        }
        NeedRow(R.string.access_cobbles, AccessNeed.NoCobbles, needs, isOpen, onEdit)
    }
}

@Composable
private fun NeedRow(
    @StringRes title: Int,
    need: AccessNeed,
    needs: AccessNeeds,
    isOpen: Boolean,
    onEdit: (AccessNeeds) -> Unit,
) {
    SwitchRow(title, need in needs.needs, isOpen) {
        onEdit(needs.copy(needs = if (it) needs.needs + need else needs.needs - need))
    }
}

/** With [none] for 0. A number from elsewhere that is not in [options] is offered too. */
@Composable
private fun MinutesRow(
    @StringRes title: Int,
    options: List<Int>,
    chosen: Int,
    isOpen: Boolean,
    @StringRes none: Int = R.string.access_no_limit,
    onSelect: (Int) -> Unit,
) {
    LociChoiceRow(stringResource(title), (options + chosen).distinct().sorted(), chosen, onSelect, enabled = isOpen) {
        if (it == 0) stringResource(none) else stringResource(R.string.access_minutes, it)
    }
}

@Composable
private fun OwnWords(notes: TextFieldState, isOpen: Boolean) {
    val count = notes.text.length
    val spoken = stringResource(R.string.access_count_spoken, count, AccessNeeds.MAX_NOTES)
    Column(verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.md)) {
        GroupTitle(stringResource(R.string.access_own_words))
        LociTextArea(
            notes,
            stringResource(R.string.access_notes),
            maxLength = AccessNeeds.MAX_NOTES,
            enabled = isOpen,
        )
        Text(
            stringResource(R.string.access_count, count, AccessNeeds.MAX_NOTES),
            Modifier.fillMaxWidth().semantics { contentDescription = spoken },
            style = MaterialTheme.typography.bodySmall,
            color = LociTheme.colors.mutedForeground,
            textAlign = TextAlign.End,
        )
    }
}

@Composable
private fun Deletion(isDeleted: Boolean, onDelete: () -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(LociTheme.spacing.md)) {
        if (isDeleted) {
            // It comes into view: the consent is back above, and pushes everything down.
            FormMessage(Message(UiText.Resource(R.string.access_deleted), isError = false))
        } else {
            LociButton(stringResource(R.string.access_delete), onDelete, style = LociButtonStyle.Danger)
        }
        Text(
            stringResource(R.string.access_delete_hint),
            style = MaterialTheme.typography.bodySmall,
            color = LociTheme.colors.mutedForeground,
        )
    }
}

@get:StringRes
private val Mobility.label: Int
    get() =
        when (this) {
            Mobility.None -> R.string.mobility_none
            Mobility.LimitedWalking -> R.string.mobility_limited
            Mobility.WalkingAid -> R.string.mobility_aid
            Mobility.ManualWheelchair -> R.string.mobility_manual_wheelchair
            Mobility.PowerWheelchair -> R.string.mobility_power_wheelchair
            Mobility.Scooter -> R.string.mobility_scooter
        }

@get:StringRes
private val Slope.label: Int
    get() =
        when (this) {
            Slope.Any -> R.string.slope_any
            Slope.Steeper -> R.string.slope_steeper
            Slope.Moderate -> R.string.slope_moderate
            Slope.Gentle -> R.string.slope_gentle
        }
