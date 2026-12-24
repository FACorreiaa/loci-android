package com.fernandocorreia.loci.core.session

import com.fernandocorreia.loci.core.storage.StoredSession
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** The first four are iOS's `AuthTokenProviderTests`. */
@OptIn(ExperimentalCoroutinesApi::class)
class TokenKeeperTest {
    private val expired = jwt(secondsLeft = -60)
    private val store = MemoryStore()
    private val server = FakeServer()

    @Test
    fun returnsTheStoredTokenWhileItIsValid() = runTest {
        store.session = session()
        assertEquals(store.session?.accessToken, keeper().accessToken())
        assertTrue(server.refreshes.isEmpty())
    }

    @Test
    fun concurrentCallersShareOneRefresh() = runTest {
        store.session = session(expired)
        val reply = CompletableDeferred<TokenRefreshResult>()
        server.onRefresh = { reply.await() }
        val keeper = keeper()
        val callers = List(8) { async { keeper.accessToken() } }
        runCurrent()
        reply.complete(TokenRefreshResult.Refreshed("new-access", "r2"))
        assertEquals(List(8) { "new-access" }, callers.awaitAll())
        assertEquals(listOf("r1"), server.refreshes)
        assertEquals("r2", store.session?.refreshToken)
    }

    @Test
    fun aRefusedRefreshReportsTheSession() = runTest {
        store.session = session(expired)
        server.onRefresh = { TokenRefreshResult.Rejected }
        val keeper = keeper()
        assertNull(keeper.accessToken())
        assertEquals(store.session, keeper.rejected.first())
    }

    @Test
    fun anUnreachableServerKeepsTheSession() = runTest {
        val before = session(expired)
        store.session = before
        val ended = mutableListOf<StoredSession>()
        val keeper = keeper()
        backgroundScope.launch { keeper.rejected.collect { ended += it } }
        assertNull(keeper.accessToken())
        runCurrent()
        assertTrue(ended.isEmpty())
        assertEquals(before, store.session)
    }

    @Test
    fun refreshesHalfAMinuteEarly() = runTest {
        server.onRefresh = { TokenRefreshResult.Refreshed("new", "r2") }
        store.session = session(jwt(secondsLeft = 31))
        assertEquals(store.session?.accessToken, keeper().accessToken())
        store.session = session(jwt(secondsLeft = 30))
        assertEquals("new", keeper().accessToken())
    }

    @Test
    fun aCallerThatGivesUpDoesNotCancelTheRefresh() = runTest {
        store.session = session(expired)
        val reply = CompletableDeferred<TokenRefreshResult>()
        server.onRefresh = { reply.await() }
        val keeper = keeper()
        val caller = launch { keeper.accessToken() }
        runCurrent()
        caller.cancel()
        reply.complete(TokenRefreshResult.Refreshed("new", "r2"))
        runCurrent()
        assertEquals("r2", store.session?.refreshToken)
    }

    @Test
    fun aRefreshThatEndsAfterSignOutWritesNothing() = runTest {
        store.session = session(expired)
        server.onRefresh = {
            store.session = null
            TokenRefreshResult.Refreshed("new", "r2")
        }
        assertNull(keeper().accessToken())
        assertNull(store.session)
    }

    @Test
    fun aRefreshNeverTouchesTheNextAccount() = runTest {
        val next = session(refresh = "other", user = "u2")
        store.session = session(expired)
        server.onRefresh = {
            store.session = next
            TokenRefreshResult.Refreshed("new", "r2")
        }
        assertNull(keeper().accessToken(), "one account's call must not go out with another's token")
        assertEquals(next, store.session)
    }

    @Test
    fun aTokenAnotherCallReplacedNeedsNoRefresh() = runTest {
        store.session = session()
        assertEquals(store.session?.accessToken, keeper().replacementFor("an older token"))
        assertTrue(server.refreshes.isEmpty())
    }

    @Test
    fun aRefusedTokenThatIsStillStoredIsRefreshed() = runTest {
        store.session = session()
        server.onRefresh = { TokenRefreshResult.Refreshed("new", "") }
        assertEquals("new", keeper().replacementFor(jwt(3600)))
        assertEquals("r1", store.session?.refreshToken, "an empty one in the reply keeps the old one")
    }

    @Test
    fun aStoreThatCannotBeReadGivesNoToken() = runTest {
        store.session = session()
        store.unreadable = true
        assertNull(keeper().accessToken())
    }

    private fun TestScope.keeper() = TokenKeeper(store, server, clock, backgroundScope)
}
