package com.fernandocorreia.loci

import androidx.activity.compose.BackHandler
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.updateTransition
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.LocalViewModelStoreOwner
import androidx.lifecycle.viewmodel.compose.rememberViewModelStoreOwner
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.link.AppLink
import com.fernandocorreia.loci.core.domain.link.OpenedLink
import com.fernandocorreia.loci.core.session.SessionPhase
import com.fernandocorreia.loci.core.session.SignOutReason
import com.fernandocorreia.loci.feature.auth.ConfirmEmailScreen
import com.fernandocorreia.loci.feature.auth.ResetPasswordScreen
import com.fernandocorreia.loci.feature.auth.SignInScreen
import com.fernandocorreia.loci.shell.Hub
import com.fernandocorreia.loci.shell.Shell
import com.fernandocorreia.loci.shell.ShellPage
import com.fernandocorreia.loci.shell.ShellState
import com.fernandocorreia.loci.shell.rememberShellState

/** The session decides what the app shows, and [link] what it opens on. */
@Composable
internal fun RootScreen(
    phase: SessionPhase,
    link: OpenedLink?,
    onLinkOpen: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier,
    hub: @Composable (String, ShellState) -> Unit = { username, state -> Hub(username, state, onSignOut) },
) {
    Surface(modifier.fillMaxSize(), color = LociTheme.colors.background) {
        // One screen per account: a new username must not throw away the tabs' pages.
        updateTransition(phase, label = "root").Crossfade(contentKey = { it.screen }) { shown ->
            when (shown) {
                SessionPhase.Launching -> Unit
                is SessionPhase.SignedOut -> SignedOut(shown.reason, (link as? OpenedLink.Page)?.link, onLinkOpen)
                is SessionPhase.SignedIn -> OwnState { SignedIn(link, onLinkOpen) { hub(shown.username, it) } }
            }
        }
    }
}

private val SessionPhase.screen: String
    get() =
        when (this) {
            SessionPhase.Launching -> "launching"
            is SessionPhase.SignedOut -> "signed-out"
            is SessionPhase.SignedIn -> "user-$userId"
        }

/** The two links of our emails open without a session. Any other waits for the sign-in. */
@Composable
private fun SignedOut(reason: SignOutReason?, link: AppLink?, onLinkOpen: () -> Unit) {
    key(link?.takeIf { it.isAuthEdge }) {
        OwnState {
            when (link) {
                is AppLink.ResetPassword -> {
                    BackHandler(onBack = onLinkOpen)
                    ResetPasswordScreen(link.token, isSignedIn = false, onDone = onLinkOpen)
                }
                is AppLink.ConfirmEmail -> {
                    BackHandler(onBack = onLinkOpen)
                    ConfirmEmailScreen(link.token, onDone = onLinkOpen)
                }
                else -> SignInScreen(reason)
            }
        }
    }
}

@Composable
private fun SignedIn(link: OpenedLink?, onLinkOpen: () -> Unit, hub: @Composable (ShellState) -> Unit) {
    val state = rememberShellState()
    val taken by rememberUpdatedState(onLinkOpen)
    LaunchedEffect(link) {
        if (link != null) {
            state.open(link)
            taken()
        }
    }
    Shell(state) { route -> ShellPage(route, state) { hub(state) } }
}

/**
 * View models inside live as long as [content] is on screen, through a rotation. The activity's own store would hand
 * the next account, or the next email link, what the last one typed.
 */
@Composable
private fun OwnState(content: @Composable () -> Unit) {
    CompositionLocalProvider(LocalViewModelStoreOwner provides rememberViewModelStoreOwner(), content = content)
}
