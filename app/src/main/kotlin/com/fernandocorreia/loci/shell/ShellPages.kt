package com.fernandocorreia.loci.shell

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.R
import com.fernandocorreia.loci.core.designsystem.component.EmptyState
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociButtonStyle
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.link.AppLink
import com.fernandocorreia.loci.core.domain.link.AppTab
import com.fernandocorreia.loci.feature.auth.ConfirmEmailScreen
import com.fernandocorreia.loci.feature.auth.ResetPasswordScreen

/** The page of a [Route]. What a later slice builds says so until then, as iOS did. */
@Composable
internal fun ShellPage(route: Route, username: String, onBack: () -> Unit, onSignOut: () -> Unit) {
    when (route) {
        is Route.Root ->
            if (route.tab == AppTab.Profile) ProfilePage(username, onSignOut) else ComingSoon(route.tab.title)
        is Route.Results -> ComingSoon(R.string.page_results, onBack)
        is Route.Page ->
            when (val link = route.link) {
                is AppLink.ResetPassword -> ResetPasswordScreen(link.token, isSignedIn = true, onDone = onBack)
                is AppLink.ConfirmEmail -> ConfirmEmailScreen(link.token, onDone = onBack)
                else -> ComingSoon(link.title, onBack)
            }
    }
}

@Composable
internal fun ComingSoon(@StringRes title: Int, onBack: (() -> Unit)? = null) {
    Page(stringResource(title), onBack) {
        EmptyState(stringResource(title), message = stringResource(R.string.coming_soon))
    }
}

/** Holds Sign out until the You hub (1C). */
@Composable
internal fun ProfilePage(username: String, onSignOut: () -> Unit) {
    // Telling the server can take a few seconds, and then this page goes away.
    var isSigningOut by remember { mutableStateOf(false) }
    Page(stringResource(R.string.tab_profile), onBack = null) {
        EmptyState(stringResource(R.string.signed_in_as, username), message = stringResource(R.string.coming_soon)) {
            LociButton(
                stringResource(R.string.sign_out),
                onClick = {
                    isSigningOut = true
                    onSignOut()
                },
                modifier = Modifier.widthIn(max = 240.dp),
                style = LociButtonStyle.Secondary,
                isLoading = isSigningOut,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun Page(title: String, onBack: (() -> Unit)?, content: @Composable () -> Unit) {
    Scaffold(
        containerColor = LociTheme.colors.background,
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(title, style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    if (onBack != null) {
                        IconButton(onBack) {
                            Icon(painterResource(R.drawable.ic_arrow_back), stringResource(R.string.back))
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = LociTheme.colors.background),
            )
        },
    ) { padding ->
        Column(
            Modifier.fillMaxSize().padding(padding).verticalScroll(rememberScrollState()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            content()
        }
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
