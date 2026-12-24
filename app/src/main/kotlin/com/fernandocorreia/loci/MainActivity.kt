package com.fernandocorreia.loci

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import com.fernandocorreia.loci.core.domain.ApplicationScope
import com.fernandocorreia.loci.core.session.Sessions
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var sessions: Sessions
    @Inject @ApplicationScope lateinit var scope: CoroutineScope

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            val phase by sessions.phase.collectAsStateWithLifecycle()
            LociTheme { RootScreen(phase, onSignOut = { scope.launch { sessions.signOut() } }) }
        }
    }
}
