package com.fernandocorreia.loci.shell

import androidx.annotation.StringRes
import androidx.compose.runtime.Composable
import androidx.compose.ui.res.stringResource
import com.fernandocorreia.loci.BuildConfig
import com.fernandocorreia.loci.R
import com.fernandocorreia.loci.core.designsystem.component.EmptyState
import com.fernandocorreia.loci.core.designsystem.component.LociPage
import com.fernandocorreia.loci.core.designsystem.component.PageCenter
import com.fernandocorreia.loci.core.domain.link.AppLink
import com.fernandocorreia.loci.core.domain.link.AppTab
import com.fernandocorreia.loci.feature.auth.ConfirmEmailScreen
import com.fernandocorreia.loci.feature.auth.ResetPasswordScreen
import com.fernandocorreia.loci.feature.settings.AccountDataScreen
import com.fernandocorreia.loci.feature.settings.AccountProfileScreen
import com.fernandocorreia.loci.feature.settings.HubScreen
import com.fernandocorreia.loci.feature.settings.RegionScreen
import com.fernandocorreia.loci.feature.settings.SecurityFormScreen
import com.fernandocorreia.loci.feature.settings.SecurityScreen
import com.fernandocorreia.loci.feature.settings.SettingsPage
import com.fernandocorreia.loci.feature.settings.SettingsScreen
import com.fernandocorreia.loci.feature.settings.personal.MemoryScreen
import com.fernandocorreia.loci.feature.settings.personal.StandingTasksScreen
import com.fernandocorreia.loci.feature.settings.personal.TasteScreen
import com.fernandocorreia.loci.feature.settings.planning.InterestsScreen
import com.fernandocorreia.loci.feature.settings.planning.TagsScreen
import com.fernandocorreia.loci.feature.settings.planning.TravelProfileScreen
import com.fernandocorreia.loci.feature.settings.planning.TravelProfilesScreen

/** The page of a [Route], and [hub] on Profile. What a later slice builds says so until then, as iOS did. */
@Composable
internal fun ShellPage(route: Route, state: ShellState, hub: @Composable () -> Unit) {
    val onBack = { state.close(route) }
    when (route) {
        is Route.Root -> if (route.tab == AppTab.Profile) hub() else ComingSoon(route.tab.title)
        is Route.Results -> ComingSoon(R.string.page_results, onBack)
        is Route.Section -> ComingSoon(route.section.title, onBack)
        Route.Settings -> SettingsScreen(onOpen = { state.push(route, Route.Setting(it)) }, onBack = onBack)
        is Route.Setting ->
            when (route.page) {
                SettingsPage.Profile -> AccountProfileScreen(onBack)
                SettingsPage.Region -> RegionScreen(onBack)
                SettingsPage.Security ->
                    SecurityScreen(onOpen = { state.push(route, Route.Security(it)) }, onBack = onBack)
                SettingsPage.Data -> AccountDataScreen(onBack)
                SettingsPage.TravelProfiles ->
                    TravelProfilesScreen(onOpen = { state.push(route, Route.TravelProfile(it)) }, onBack = onBack)
                SettingsPage.Interests -> InterestsScreen(onBack)
                SettingsPage.Tags -> TagsScreen(onBack)
                SettingsPage.Taste -> TasteScreen(onBack)
                SettingsPage.Memory -> MemoryScreen(onBack)
                SettingsPage.StandingTasks -> StandingTasksScreen(onBack)
                else -> ComingSoon(route.page.title, onBack)
            }
        is Route.Security -> SecurityFormScreen(route.form, onBack)
        is Route.TravelProfile -> TravelProfileScreen(route.id, onBack)
        is Route.Page ->
            when (val link = route.link) {
                is AppLink.ResetPassword -> ResetPasswordScreen(link.token, isSignedIn = true, onDone = onBack)
                is AppLink.ConfirmEmail -> ConfirmEmailScreen(link.token, onDone = onBack)
                else -> ComingSoon(link.title, onBack)
            }
    }
}

/** Profile's first page. */
@Composable
internal fun Hub(username: String, state: ShellState, onSignOut: () -> Unit) {
    val here = Route.Root(AppTab.Profile)
    HubScreen(
        username = username,
        version = "${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})",
        onOpen = { state.push(here, Route.Section(it)) },
        onOpenSettings = { state.push(here, Route.Settings) },
        onSignOut = onSignOut,
    )
}

@Composable
internal fun ComingSoon(@StringRes title: Int, onBack: (() -> Unit)? = null) {
    LociPage(stringResource(title), onBack = onBack) { padding ->
        PageCenter(padding) { EmptyState(stringResource(title), message = stringResource(R.string.coming_soon)) }
    }
}

@get:StringRes
private val AppLink.title: Int
    get() =
        when (this) {
            is AppLink.PlaceList -> R.string.page_list
            is AppLink.Pack -> R.string.page_pack
            is AppLink.Trip,
            is AppLink.TripDay,
            is AppLink.SharedTrip,
            is AppLink.FriendTrip -> R.string.page_trip
            is AppLink.Invite,
            is AppLink.TripInvite -> R.string.page_invite
            is AppLink.Shared -> R.string.page_shared
            is AppLink.User,
            AppLink.Friends,
            AppLink.FollowRequests -> R.string.page_friends
            is AppLink.TripRecap,
            is AppLink.YearRecap,
            is AppLink.SharedRecap -> R.string.page_recap
            AppLink.Recents -> R.string.page_recents
            AppLink.Contribute -> R.string.page_contribute
            AppLink.Leaderboard -> R.string.page_leaderboard
            AppLink.Progress -> R.string.page_progress
            AppLink.Achievements -> R.string.page_achievements
            AppLink.Nearby -> R.string.page_nearby
            is AppLink.Plan -> R.string.tab_discover
            is AppLink.ResetPassword,
            is AppLink.ConfirmEmail -> R.string.tab_profile
        }
