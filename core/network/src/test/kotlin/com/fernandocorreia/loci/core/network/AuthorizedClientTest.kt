package com.fernandocorreia.loci.core.network

import com.connectrpc.Code
import com.connectrpc.ResponseMessage
import com.fernandocorreia.proto.loci.auth.AuthServiceClient
import com.fernandocorreia.proto.loci.auth.TokenResponse
import com.fernandocorreia.proto.loci.auth.disableMFARequest
import com.fernandocorreia.proto.loci.auth.getMFAStatusRequest
import com.fernandocorreia.proto.loci.auth.refreshTokenRequest
import com.fernandocorreia.proto.loci.auth.tokenResponse
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.runBlocking
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import mockwebserver3.RecordedRequest
import okio.Buffer
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

/** The real client over a local server, so the headers and the retry are what the API would see. */
class AuthorizedClientTest {
    private val server = MockWebServer()
    private val tokens = FakeTokens()
    private val auth by lazy {
        val config = ApiConfig(server.url("/").toString(), "Lugarly/test")
        AuthServiceClient(AuthorizedClient(apiClient(config), tokens))
    }

    @BeforeEach fun start() = server.start()

    @AfterEach fun stop() = server.close()

    @Test
    fun attachesTheToken() = runBlocking {
        server.enqueue(ok())
        assertTrue(status() is ResponseMessage.Success)
        val request = server.next()
        assertEquals("Bearer t1", request.headers["Authorization"])
        assertEquals("Lugarly/test", request.headers["User-Agent"])
        assertEquals("application/proto", request.headers["Content-Type"])
    }

    @Test
    fun sendsNoneWhenSignedOut() = runBlocking {
        tokens.current = null
        server.enqueue(refused())
        assertEquals(Code.UNAUTHENTICATED, (status() as ResponseMessage.Failure).cause.code)
        assertNull(server.next().headers["Authorization"])
        assertEquals(1, server.requestCount)
    }

    @Test
    fun retriesOnceWithTheNewToken() = runBlocking {
        tokens.next = "t2"
        server.enqueue(refused())
        server.enqueue(refused())
        assertTrue(status() is ResponseMessage.Failure)
        assertEquals("Bearer t1", server.next().headers["Authorization"])
        assertEquals("Bearer t2", server.next().headers["Authorization"])
        assertEquals(2, server.requestCount)
        assertEquals(listOf("t1"), tokens.refused)
    }

    /** A wrong password or code must count once. */
    @Test
    fun sendsOnceWhenItDoesNotRepeat() = runBlocking {
        tokens.next = "t2"
        val config = ApiConfig(server.url("/").toString(), "Lugarly/test")
        val once = AuthServiceClient(AuthorizedClient(apiClient(config), tokens, repeats = false))
        server.enqueue(refused())
        server.enqueue(ok())
        assertTrue(once.disableMFA(disableMFARequest { code = "123456" }) is ResponseMessage.Failure)
        assertEquals("Bearer t1", server.next().headers["Authorization"])
        assertEquals(1, server.requestCount)
        assertTrue(tokens.refused.isEmpty())
    }

    @Test
    fun doesNotRetryWithoutANewToken() = runBlocking {
        server.enqueue(refused())
        assertTrue(status() is ResponseMessage.Failure)
        assertEquals(1, server.requestCount)
    }

    @Test
    fun otherErrorsKeepTheToken() = runBlocking {
        tokens.next = "t2"
        server.enqueue(error(403, "permission_denied"))
        assertTrue(status() is ResponseMessage.Failure)
        assertEquals(1, server.requestCount)
        assertTrue(tokens.refused.isEmpty())
    }

    @Test
    fun aCallersOwnHeaderIsKeptAndNotRetried() = runBlocking {
        tokens.next = "t2"
        server.enqueue(refused())
        auth.getMFAStatus(getMFAStatusRequest {}, mapOf("authorization" to listOf("Bearer own")))
        assertEquals("Bearer own", server.next().headers["Authorization"])
        assertEquals(1, server.requestCount)
    }

    @Test
    fun readsTheReply() = runBlocking {
        val reply = tokenResponse { accessToken = "a" }
        server.enqueue(ok(Buffer().write(reply.toByteArray())))
        val got =
            auth.refreshToken(refreshTokenRequest { refreshToken = "r" }) as ResponseMessage.Success<TokenResponse>
        assertEquals("a", got.message.accessToken)
    }

    private suspend fun status() = auth.getMFAStatus(getMFAStatusRequest {})

    private fun MockWebServer.next(): RecordedRequest = requireNotNull(takeRequest(5, TimeUnit.SECONDS))

    private fun ok(body: Buffer = Buffer()) =
        MockResponse.Builder().addHeader("Content-Type", "application/proto").body(body).build()

    private fun refused() = error(401, "unauthenticated")

    private fun error(status: Int, code: String) =
        MockResponse.Builder()
            .code(status)
            .addHeader("Content-Type", "application/json")
            .body("""{"code":"$code","message":"no"}""")
            .build()

    private class FakeTokens : TokenSource {
        var current: String? = "t1"
        var next: String? = null
        val refused = mutableListOf<String>()

        override suspend fun accessToken(): String? = current

        override suspend fun replacementFor(rejected: String): String? = next.also { refused += rejected }
    }
}
