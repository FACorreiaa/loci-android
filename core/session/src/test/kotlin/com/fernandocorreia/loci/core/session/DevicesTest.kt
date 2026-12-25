package com.fernandocorreia.loci.core.session

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import java.lang.reflect.Proxy
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DevicesTest {
    private val store = MemoryStore(session())
    private val server = FakeServer()
    private val sent = mutableListOf<String>()
    private lateinit var tokens: TokenKeeper

    @Test
    fun sendsTheTokensThatAreGoodAfterRefreshing() = runTest {
        store.session = session(jwt(secondsLeft = -60))
        server.onRefresh = { TokenRefreshResult.Refreshed("new", "r2") }
        server.onDevices = { access, refresh -> ApiResult.Ok(Unit).also { sent += "$access $refresh" } }
        assertEquals("d1", (devices().list() as ApiResult.Ok).value.single().id)
        assertEquals(listOf("new r2"), sent)
    }

    /** A refresh in between would replace the token the server is about to spare, and sign this phone out too. */
    @Test
    fun noRefreshStartsWhileTheOthersAreSignedOut() = runTest {
        val reply = CompletableDeferred<ApiResult<Unit>>()
        server.onDevices = { _, _ -> reply.await() }
        server.onRefresh = { TokenRefreshResult.Refreshed("new", "r2") }
        val devices = devices()
        val ending = async { devices.endOthers() }
        runCurrent()
        val refreshing = async { tokens.replacementFor(session().accessToken) }
        runCurrent()
        assertTrue(server.refreshes.isEmpty())
        reply.complete(ApiResult.Ok(Unit))
        assertEquals(ApiResult.Ok(Unit), ending.await())
        assertEquals("new", refreshing.await())
    }

    @Test
    fun leavingThePageDoesNotLetTheTokensGo() = runTest {
        val reply = CompletableDeferred<ApiResult<Unit>>()
        server.onDevices = { _, _ -> reply.await() }
        val devices = devices()
        val page = launch { devices.endOthers() }
        runCurrent()
        val leaving = launch { page.cancelAndJoin() }
        launch { tokens.replacementFor(session().accessToken) }
        runCurrent()
        assertTrue(server.refreshes.isEmpty())
        assertFalse(leaving.isCompleted)
        reply.complete(ApiResult.Ok(Unit))
        runCurrent()
        assertEquals(listOf("r1"), server.refreshes)
    }

    @Test
    fun withoutAGoodTokenNothingIsSent() = runTest {
        store.session = session(jwt(secondsLeft = -60))
        server.onDevices = { _, _ -> error("not without a token") }
        assertEquals(ApiResult.Err(ApiError(ApiError.Kind.Offline)), devices().endOthers())
    }

    private fun TestScope.devices(): Devices {
        tokens = TokenKeeper(store, server, clock, backgroundScope)
        return TokenDevices(tokens, server, unused)
    }

    private val unused =
        Proxy.newProxyInstance(javaClass.classLoader, arrayOf(ProtocolClientInterface::class.java)) { _, method, _ ->
            error("${method.name} is not used here")
        } as ProtocolClientInterface
}
