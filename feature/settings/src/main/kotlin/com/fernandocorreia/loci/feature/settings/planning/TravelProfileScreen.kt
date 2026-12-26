package com.fernandocorreia.loci.feature.settings.planning

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryScrollableTabRow
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.designsystem.component.FormMessage
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.LociTextField
import com.fernandocorreia.loci.core.designsystem.component.PageColumn
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.planning.TravelProfileDraft
import com.fernandocorreia.loci.core.domain.planning.TravelProfileOptions
import com.fernandocorreia.loci.feature.settings.NotLoaded
import com.fernandocorreia.loci.feature.settings.R
import com.fernandocorreia.loci.feature.settings.SaveAction

/** The form of one travel profile; with [id] null, of a new one. */
@Composable
public fun TravelProfileScreen(id: String?, onBack: () -> Unit, modifier: Modifier = Modifier) {
    TravelProfileRoute(id, onBack, modifier)
}

@Composable
private fun TravelProfileRoute(
    id: String?,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TravelProfileViewModel =
        hiltViewModel<TravelProfileViewModel, TravelProfileViewModel.Factory>(creationCallback = { it.create(id) }),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val leave by rememberUpdatedState(onBack)
    LaunchedEffect(state.isDone) { if (state.isDone) leave() }
    TravelProfileContent(
        state,
        viewModel.name,
        viewModel.notes,
        TravelProfileFormActions(viewModel::load, viewModel::edit, viewModel::deleteAccess, viewModel::save, onBack),
        modifier,
    )
}

internal class TravelProfileFormActions(
    val onRetry: () -> Unit = {},
    val onEdit: ((TravelProfileDraft) -> TravelProfileDraft) -> Unit = {},
    val onDeleteAccess: () -> Unit = {},
    val onSave: () -> Unit = {},
    val onBack: () -> Unit = {},
)

internal enum class ProfileTab(@get:StringRes val title: Int) {
    Basic(R.string.tab_basic),
    Hotels(R.string.tab_hotels),
    Dining(R.string.tab_dining),
    Activities(R.string.tab_activities),
    Planning(R.string.tab_planning),
    Access(R.string.tab_access),
}

@Composable
internal fun TravelProfileContent(
    state: TravelProfileState,
    name: TextFieldState,
    notes: TextFieldState,
    actions: TravelProfileFormActions,
    modifier: Modifier = Modifier,
) {
    val draft = state.draft
    var tab by rememberSaveable { mutableStateOf(ProfileTab.Basic) }
    LociPage(
        state.profile?.draft?.name ?: stringResource(R.string.profile_new),
        modifier,
        actions.onBack,
        actions = { SaveAction(state.isSaving, isEnabled = draft != null, actions.onSave) },
    ) { padding ->
        if (draft == null) {
            NotLoaded(state.problem, actions.onRetry, padding)
        } else {
            Column(Modifier.padding(padding).consumeWindowInsets(padding)) {
                ProfileTabs(tab, onSelect = { tab = it })
                // Each starts at its top.
                key(tab) {
                    PageColumn(PaddingValues()) {
                        FormMessage(state.message)
                        when (tab) {
                            ProfileTab.Basic -> {
                                LociTextField(
                                    name,
                                    stringResource(R.string.profile_name),
                                    icon = null,
                                    maxLength = TravelProfileOptions.MAX_NAME,
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Done,
                                )
                                BasicSection(state, draft, actions.onEdit)
                            }
                            ProfileTab.Hotels ->
                                HotelSection(draft.hotels) { hotels -> actions.onEdit { it.copy(hotels = hotels) } }
                            ProfileTab.Dining ->
                                DiningSection(draft.dining) { dining -> actions.onEdit { it.copy(dining = dining) } }
                            ProfileTab.Activities ->
                                ActivitySection(draft.activities) { activities ->
                                    actions.onEdit { it.copy(activities = activities) }
                                }
                            ProfileTab.Planning ->
                                PlanningSection(draft.planning) { planning ->
                                    actions.onEdit { it.copy(planning = planning) }
                                }
                            ProfileTab.Access ->
                                AccessSection(
                                    draft.access,
                                    notes,
                                    onEdit = { access -> actions.onEdit { it.copy(access = access) } },
                                    onDelete = actions.onDeleteAccess,
                                )
                        }
                    }
                }
            }
        }
    }
}

/** They scroll: six do not fit beside each other on a phone. */
@Composable
private fun ProfileTabs(selected: ProfileTab, onSelect: (ProfileTab) -> Unit) {
    val colors = LociTheme.colors
    PrimaryScrollableTabRow(
        selected.ordinal,
        containerColor = colors.background,
        contentColor = colors.primary,
        edgePadding = LociTheme.spacing.lg,
        minTabWidth = 72.dp,
    ) {
        ProfileTab.entries.forEach { tab ->
            Tab(
                tab == selected,
                onClick = { onSelect(tab) },
                text = { Text(stringResource(tab.title), style = MaterialTheme.typography.titleSmall) },
                selectedContentColor = colors.primary,
                unselectedContentColor = colors.mutedForeground,
            )
        }
    }
}
