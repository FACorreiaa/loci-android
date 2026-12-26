package com.fernandocorreia.loci.feature.settings.planning

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.data.planning.TravelProfile
import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.component.EmptyState
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociGroup
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.LociRow
import com.fernandocorreia.loci.core.designsystem.component.PageCenter
import com.fernandocorreia.loci.core.designsystem.component.PageColumn
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.planning.Pace
import com.fernandocorreia.loci.feature.settings.NotLoaded
import com.fernandocorreia.loci.feature.settings.R

/** How the person travels, by occasion. [onOpen] gets the id of a profile, or null for a new one. */
@Composable
public fun TravelProfilesScreen(onOpen: (String?) -> Unit, onBack: () -> Unit, modifier: Modifier = Modifier) {
    TravelProfilesRoute(onOpen, onBack, modifier)
}

@Composable
private fun TravelProfilesRoute(
    onOpen: (String?) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TravelProfilesViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    LaunchedEffect(viewModel) { viewModel.refresh() }
    TravelProfilesContent(
        state,
        TravelProfileActions(onOpen, viewModel::makeDefault, viewModel::delete),
        viewModel::refresh,
        onBack,
        modifier,
    )
}

internal class TravelProfileActions(
    val onOpen: (String?) -> Unit = {},
    val onMakeDefault: (String) -> Unit = {},
    val onDelete: (String) -> Unit = {},
)

@Composable
internal fun TravelProfilesContent(
    state: TravelProfilesState,
    actions: TravelProfileActions,
    onRetry: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rows = state.rows
    LociPage(
        stringResource(R.string.page_travel_profiles),
        modifier,
        onBack,
        actions = { if (rows != null) AddAction(R.string.profile_new) { actions.onOpen(null) } },
    ) { padding ->
        when {
            rows == null -> NotLoaded(state.problem, onRetry, padding)
            rows.isEmpty() ->
                PageCenter(padding) {
                    EmptyState(
                        stringResource(R.string.profiles_empty),
                        message = stringResource(R.string.profiles_empty_hint),
                    ) {
                        LociButton(stringResource(R.string.profile_create), { actions.onOpen(null) })
                    }
                }
            else ->
                PageColumn(padding) {
                    FormMessage(state.message)
                    LociGroup { rows.forEach { ProfileRow(it, isBusy = state.isBusy, actions) } }
                }
        }
    }
}

@Composable
internal fun AddAction(@StringRes label: Int, onClick: () -> Unit) {
    IconButton(onClick) { Icon(painterResource(DesignR.drawable.ic_add), stringResource(label)) }
}

@Composable
private fun ProfileRow(profile: TravelProfile, isBusy: Boolean, actions: TravelProfileActions) {
    val search = profile.draft.search
    val summary =
        stringResource(
            R.string.profile_summary,
            search.radiusKm.toInt(),
            euros(search.budget),
            stringResource(search.pace.label),
        )
    LociRow(profile.draft.name, subtitle = summary, onClick = { actions.onOpen(profile.id) }) {
        if (profile.draft.isDefault) {
            Text(
                stringResource(R.string.profile_default),
                style = MaterialTheme.typography.labelMedium,
                color = LociTheme.colors.primary,
            )
        } else {
            ProfileMenu(profile, isBusy, actions)
        }
    }
}

/** Not on the default one: another has to become it first, and the server refuses to delete it. */
@Composable
private fun ProfileMenu(profile: TravelProfile, isBusy: Boolean, actions: TravelProfileActions) {
    var isOpen by remember { mutableStateOf(false) }
    val close = { isOpen = false }
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box {
            IconButton({ isOpen = true }, enabled = !isBusy) {
                Icon(
                    painterResource(R.drawable.ic_more_vert),
                    stringResource(R.string.options_for, profile.draft.name),
                )
            }
            DropdownMenu(isOpen, close, containerColor = LociTheme.colors.card) {
                DropdownMenuItem(
                    { Text(stringResource(R.string.profile_make_default)) },
                    onClick = {
                        close()
                        actions.onMakeDefault(profile.id)
                    },
                )
                DropdownMenuItem(
                    { Text(stringResource(R.string.delete_item), color = LociTheme.colors.destructive) },
                    onClick = {
                        close()
                        actions.onDelete(profile.id)
                    },
                )
            }
        }
    }
}

internal fun euros(budget: Int): String = "€".repeat(budget)

@get:StringRes
internal val Pace.label: Int
    get() =
        when (this) {
            Pace.Any -> R.string.any
            Pace.Relaxed -> R.string.pace_relaxed
            Pace.Moderate -> R.string.pace_moderate
            Pace.Fast -> R.string.pace_fast
        }
