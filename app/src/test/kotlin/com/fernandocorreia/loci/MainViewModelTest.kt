package com.fernandocorreia.loci

import androidx.lifecycle.SavedStateHandle
import com.fernandocorreia.loci.core.domain.link.AppLink
import com.fernandocorreia.loci.core.domain.link.OpenedLink
import com.fernandocorreia.loci.core.session.SessionPhase
import com.fernandocorreia.loci.core.session.Sessions
import com.fernandocorreia.loci.core.session.SignOutReason
import com.fernandocorreia.loci.core.storage.PendingInvite
import com.fernandocorreia.loci.core.storage.StoredSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val sessions = FakeSessions()
    private val invite = FakeInvite()
    private val saved = SavedStateHandle()
    private val viewModel by lazy { create() }
    private val trip = OpenedLink.Page(AppLink.Trip("t1"))

    @BeforeEach fun setMain() = Dispatchers.setMain(dispatcher)

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun aLinkFromAColdStartWaitsForTheSignIn() {
        viewModel.open("loci://trips/t1")
        sessions.phase.value = SessionPhase.SignedOut()
        assertEquals(trip, viewModel.link.value)
        sessions.phase.value = SessionPhase.SignedIn("u1", "ana")
        assertEquals(trip, viewModel.link.value)
        viewModel.taken()
        assertNull(viewModel.link.value)
    }

    @Test
    fun aWaitingLinkOutlivesTheProcessUntilItIsTaken() {
        viewModel.open("loci://trips/t1")
        val next = create()
        assertEquals(trip, next.link.value)
        next.taken()
        assertNull(create().link.value)
    }

    @Test
    fun theSecretOfAnEmailLinkIsNotWrittenDown() {
        viewModel.open("loci://trips/t1")
        viewModel.open("https://lociai.fyi/auth/reset-password?token=secret")
        assertEquals(OpenedLink.Page(AppLink.ResetPassword("secret")), viewModel.link.value)
        assertNull(create().link.value)
    }

    @Test
    fun aLinkOfTheSessionThatEndedIsForgotten() {
        sessions.phase.value = SessionPhase.SignedIn("u1", "ana")
        viewModel.open("loci://trips/t1")
        sessions.phase.value = SessionPhase.SignedOut()
        assertNull(viewModel.link.value)
    }

    @Test
    fun aForeignLinkChangesNothing() {
        viewModel.open("loci://trips/t1")
        viewModel.open("https://example.com/trips/t2")
        assertEquals(trip, viewModel.link.value)
    }

    @Test
    fun anInviteIsKeptForTheSignUp() {
        viewModel.open("https://lociai.fyi/invite/inv1")
        assertEquals("inv1", invite.kept)
        viewModel.open("https://lociai.fyi/j/trip1")
        assertEquals("inv1", invite.kept, "an invite onto a trip is not one to Lugarly")
    }

    private fun create() = MainViewModel(saved, sessions, invite, CoroutineScope(dispatcher))

    private class FakeSessions : Sessions {
        override val phase = MutableStateFlow<SessionPhase>(SessionPhase.Launching)

        override suspend fun start() = Unit

        override suspend fun signedIn(session: StoredSession, isNewUser: Boolean): Boolean = true

        override suspend fun renamed(username: String) = Unit

        override suspend fun signOut(reason: SignOutReason?) = Unit
    }

    private class FakeInvite : PendingInvite {
        var kept: String? = null

        override suspend fun remember(code: String) {
            kept = code
        }

        override suspend fun code(): String? = kept

        override suspend fun clear() {
            kept = null
        }
    }
}
