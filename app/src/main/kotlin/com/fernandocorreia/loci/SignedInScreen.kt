package com.fernandocorreia.loci

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.fernandocorreia.loci.core.designsystem.component.EmptyState
import com.fernandocorreia.loci.core.designsystem.component.LociButton
import com.fernandocorreia.loci.core.designsystem.component.LociButtonStyle
import com.fernandocorreia.loci.core.designsystem.component.Logo

/** Stands in for the five tabs until slice 1B. */
@Composable
internal fun SignedInScreen(username: String, onSignOut: () -> Unit, modifier: Modifier = Modifier) {
    // Telling the server can take a few seconds, and then this screen goes away.
    var isSigningOut by remember { mutableStateOf(false) }
    Scaffold(modifier) { padding ->
        Column(
            Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(padding),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Logo()
            EmptyState(
                stringResource(R.string.start_title),
                message = stringResource(R.string.start_message, username),
            ) {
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
}
