package com.fernandocorreia.loci

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.fernandocorreia.loci.core.designsystem.theme.LociTheme
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        // A rotation, or the app brought back, comes with the intent it was first opened with.
        if (savedInstanceState == null) open(intent)
        setContent {
            val phase by viewModel.phase.collectAsStateWithLifecycle()
            val link by viewModel.link.collectAsStateWithLifecycle()
            LociTheme { RootScreen(phase, link, onLinkOpen = viewModel::taken, onSignOut = viewModel::signOut) }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        open(intent)
    }

    /** Opened from the list of recent apps, a closed app gets its old intent again: that link was already read. */
    private fun open(intent: Intent) {
        val isRepeat = intent.flags and Intent.FLAG_ACTIVITY_LAUNCHED_FROM_HISTORY != 0
        if (!isRepeat) intent.dataString?.let(viewModel::open)
    }
}
