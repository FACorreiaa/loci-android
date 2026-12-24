package com.fernandocorreia.loci

import androidx.compose.animation.Crossfade
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.session.SessionPhase
import com.fernandocorreia.loci.feature.auth.SignInScreen

/** The session decides what the app shows. */
@Composable
internal fun RootScreen(phase: SessionPhase, onSignOut: () -> Unit, modifier: Modifier = Modifier) {
    Surface(modifier.fillMaxSize(), color = LociTheme.colors.background) {
        Crossfade(phase, label = "root") { shown ->
            when (shown) {
                SessionPhase.Launching -> Unit
                SessionPhase.SignedOut -> SignInScreen()
                is SessionPhase.SignedIn -> SignedInScreen(shown.username, onSignOut)
            }
        }
    }
}
