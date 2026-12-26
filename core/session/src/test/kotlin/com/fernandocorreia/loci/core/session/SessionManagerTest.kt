package com.fernandocorreia.loci.core.session

import com.fernandocorreia.loci.core.domain.SessionEndCleaner
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.currentTime
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class SessionManagerTest {
    private val store = MemoryStore()
    private val server = FakeServer()
    private val log = mutableListOf<String>()
    private val cleaner =
        object : SessionEndCleaner {
            override suspend fun beforeLogout() {
                log += "before"
            }

            override suspend fun clean() {
                log += if (store.session == null) "clean again" else "clean"
            }
        }
    private val cleaners = mutableSetOf<SessionEndCleaner>(cleaner)
    private lateinit var tokens: TokenKeeper

    @Test
    fun opensOnTheStoredSessionWithoutAskingTheServer() = runTest {
        val manager = manager()
        assertEquals(SessionPhase.Launching, manager.phase.value)
        store.session = session(jwt(secondsLeft = -60))
        manager.start()
        assertEquals(SessionPhase.SignedIn("u1", "ana"), manager.phase.value)
        assertTrue(server.refreshes.isEmpty())
    }

    @Test
    fun opensSignedOutWithoutASession() = runTest {
        val manager = manager()
        manager.start()
        assertEquals(SessionPhase.SignedOut(), manager.phase.value)
    }

    @Test
    fun aStoreThatCannotBeReadOpensSignedOutAndKeepsTheData() = runTest {
        store.session = session()
        store.unreadable = true
        val manager = manager()
        manager.start()
        assertEquals(SessionPhase.SignedOut(), manager.phase.value)
        assertEquals(session(), store.session)
    }

    @Test
    fun keepsANewSession() = runTest {
        val manager = manager()
        assertTrue(manager.signedIn(session(), isNewUser = true))
        assertEquals(SessionPhase.SignedIn("u1", "ana", isNewUser = true), manager.phase.value)
        assertEquals(session(), store.session)
    }

    @Test
    fun aNewUsernameIsStoredWithTheSameTokens() = runTest {
        val manager = signedIn()
        manager.renamed("anna")
        assertEquals(SessionPhase.SignedIn("u1", "anna"), manager.phase.value)
        assertEquals(session().copy(username = "anna"), store.session)
    }

    @Test
    fun aNewUsernameWithoutASessionChangesNothing() = runTest {
        val manager = manager()
        manager.start()
        manager.renamed("anna")
        assertEquals(SessionPhase.SignedOut(), manager.phase.value)
        assertNull(store.session)
    }

    @Test
    fun aSessionThatCannotBeStoredIsNotASignIn() = runTest {
        val manager = manager()
        manager.start()
        store.unreadable = true
        assertFalse(manager.signedIn(session(), isNewUser = false))
        assertEquals(SessionPhase.SignedOut(), manager.phase.value)
    }

    @Test
    fun signOutTellsTheServerAndForgetsInOrder() = runTest {
        server.onLogout = { _, refresh -> log += "logout $refresh" }
        val manager = signedIn()
        manager.signOut()
        assertEquals(listOf("before", "clean", "logout r1", "clean again"), log)
        assertEquals(SessionPhase.SignedOut(), manager.phase.value)
        assertNull(store.session)
        manager.signOut()
        assertEquals(4, log.size, "a second sign-out has nothing to do")
    }

    @Test
    fun aPasswordChangeSignsOutLikeAnyOtherAndSaysWhy() = runTest {
        server.onLogout = { _, _ -> log += "logout" }
        val manager = signedIn()
        manager.signOut(SignOutReason.PasswordChanged)
        assertEquals(listOf("before", "clean", "logout", "clean again"), log)
        assertEquals(SessionPhase.SignedOut(SignOutReason.PasswordChanged), manager.phase.value)
    }

    /** With the session already dead on the server, the refresh that logging out needs is refused. */
    @Test
    fun theReasonSurvivesARefusedRefreshOnTheWayOut() = runTest {
        server.onRefresh = { TokenRefreshResult.Rejected }
        val manager = manager()
        manager.signedIn(session(jwt(secondsLeft = -60)), isNewUser = false)
        manager.signOut(SignOutReason.PasswordChanged)
        runCurrent()
        assertEquals(SessionPhase.SignedOut(SignOutReason.PasswordChanged), manager.phase.value)
        assertNull(store.session)
    }

    @Test
    fun aDeletedAccountHasNothingToTellTheServer() = runTest {
        server.onLogout = { _, _ -> log += "logout" }
        val manager = signedIn()
        manager.signOut(SignOutReason.AccountDeleted)
        assertEquals(listOf("clean", "clean again"), log)
        assertEquals(SessionPhase.SignedOut(SignOutReason.AccountDeleted), manager.phase.value)
        assertNull(store.session)
    }

    @Test
    fun logoutSendsTheRefreshTokenThatIsGoodAfterRefreshing() = runTest {
        server.onRefresh = { TokenRefreshResult.Refreshed("new", "r2") }
        server.onLogout = { access, refresh -> log += "$access $refresh" }
        val manager = manager()
        manager.signedIn(session(jwt(secondsLeft = -60)), isNewUser = false)
        manager.signOut()
        assertTrue("new r2" in log)
    }

    @Test
    fun aDeadNetworkOnlyDelaysSignOut() = runTest {
        server.onLogout = { _, _ -> awaitCancellation() }
        val manager = signedIn()
        manager.signOut()
        assertEquals(SessionPhase.SignedOut(), manager.phase.value)
        assertTrue(currentTime <= 6_000, "$currentTime ms")
    }

    @Test
    fun oneFailingCleanerDoesNotStopTheRest() = runTest {
        cleaners.clear()
        cleaners +=
            object : SessionEndCleaner {
                override suspend fun beforeLogout() = error("broken")

                override suspend fun clean() = error("broken")
            }
        cleaners += cleaner
        val manager = signedIn()
        manager.signOut()
        assertEquals(listOf("before", "clean", "clean again"), log)
        assertEquals(SessionPhase.SignedOut(), manager.phase.value)
    }

    @Test
    fun aRefusedRefreshEndsTheSessionWithoutLogout() = runTest {
        server.onRefresh = { TokenRefreshResult.Rejected }
        server.onLogout = { _, _ -> log += "logout" }
        val manager = manager()
        manager.signedIn(session(jwt(secondsLeft = -60)), isNewUser = false)
        assertNull(tokens.accessToken())
        runCurrent()
        assertEquals(SessionPhase.SignedOut(), manager.phase.value)
        assertEquals(listOf("clean again"), log)
    }

    @Test
    fun aRefusedRefreshOfAnOlderSessionLeavesTheNewOne() = runTest {
        server.onRefresh = {
            store.session = session(refresh = "other", user = "u2")
            TokenRefreshResult.Rejected
        }
        val manager = manager()
        manager.signedIn(session(jwt(secondsLeft = -60)), isNewUser = false)
        tokens.accessToken()
        runCurrent()
        assertTrue(manager.phase.value is SessionPhase.SignedIn)
        assertEquals("u2", store.session?.userId)
    }

    private suspend fun TestScope.signedIn() = manager().also { it.signedIn(session(), isNewUser = false) }

    private fun TestScope.manager(): SessionManager {
        tokens = TokenKeeper(store, server, clock, backgroundScope)
        return SessionManager(store, tokens, server, { cleaners }, backgroundScope)
    }
}
