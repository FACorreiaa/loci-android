package com.fernandocorreia.loci

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.fernandocorreia.loci.core.domain.ApplicationScope
import com.fernandocorreia.loci.core.domain.link.AppLink
import com.fernandocorreia.loci.core.domain.link.OpenedLink
import com.fernandocorreia.loci.core.session.SessionPhase
import com.fernandocorreia.loci.core.session.Sessions
import com.fernandocorreia.loci.core.storage.PendingInvite
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

/** The session and the link waiting to open, for the whole activity. */
@HiltViewModel
internal class MainViewModel
@Inject
constructor(
    private val saved: SavedStateHandle,
    private val sessions: Sessions,
    private val invite: PendingInvite,
    @ApplicationScope private val scope: CoroutineScope,
) : ViewModel() {
    private val waiting = MutableStateFlow(saved.get<String>(LINK)?.let(OpenedLink::parse))

    val phase: StateFlow<SessionPhase> = sessions.phase

    /** Opened from outside and not shown yet: most links wait for a sign-in. It outlives the process. */
    val link: StateFlow<OpenedLink?> = waiting.asStateFlow()

    init {
        viewModelScope.launch {
            var last: SessionPhase = SessionPhase.Launching
            sessions.phase.collect { phase ->
                // Only when a session ends: at launch, a link may already wait for the sign-in to come.
                if (last is SessionPhase.SignedIn && phase is SessionPhase.SignedOut) taken()
                last = phase
            }
        }
    }

    /** Nothing happens for a link that is not ours. */
    fun open(text: String) {
        val link = OpenedLink.parse(text) ?: return
        val page = (link as? OpenedLink.Page)?.link
        if (page is AppLink.Invite) scope.launch { invite.remember(page.code) }
        // An email link holds a secret, so it is not written down. The person can tap it again.
        saved[LINK] = text.takeUnless { page?.isAuthEdge == true }
        waiting.value = link
    }

    /** The waiting link is on screen, or was dismissed. */
    fun taken() {
        saved[LINK] = null
        waiting.value = null
    }

    fun signOut() {
        scope.launch { sessions.signOut() }
    }

    private companion object {
        const val LINK = "link"
    }
}
