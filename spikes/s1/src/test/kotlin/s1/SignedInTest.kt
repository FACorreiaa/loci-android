package s1

import com.connectrpc.Code
import com.connectrpc.ConnectException
import com.connectrpc.Headers
import com.connectrpc.ProtocolClientConfig
import com.connectrpc.ResponseMessage
import com.connectrpc.extensions.GoogleJavaLiteProtobufStrategy
import com.connectrpc.getOrThrow
import com.connectrpc.impl.ProtocolClient
import com.connectrpc.okhttp.ConnectOkHttpClient
import com.connectrpc.simpleTimeouts
import com.fernandocorreia.proto.loci.auth.AuthServiceClient
import com.fernandocorreia.proto.loci.auth.loginRequest
import com.fernandocorreia.proto.loci.auth.refreshTokenRequest
import com.fernandocorreia.proto.loci.auth.registerRequest
import com.fernandocorreia.proto.loci.chat.ChatRequest
import com.fernandocorreia.proto.loci.chat.ChatServiceClient
import com.fernandocorreia.proto.loci.chat.ClientCapability
import com.fernandocorreia.proto.loci.chat.StreamEvent
import com.fernandocorreia.proto.loci.chat.chatRequest
import com.fernandocorreia.proto.loci.chat.copy
import com.fernandocorreia.proto.loci.entitlement.v1.EntitlementServiceClient
import com.fernandocorreia.proto.loci.entitlement.v1.getEntitlementsRequest
import com.fernandocorreia.proto.loci.user.UserServiceClient
import com.fernandocorreia.proto.loci.user.deleteAccountRequest
import java.time.Duration
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable

/**
 * S1, signed in. Creates an account on production, runs one search, drops the connection in the middle, resumes,
 * and deletes the account. It costs one search, so it only runs when asked: `S1_SIGNED_IN=1`.
 */
@EnabledIfEnvironmentVariable(named = "S1_SIGNED_IN", matches = "1")
class SignedInTest {
    private val client =
        ProtocolClient(
            ConnectOkHttpClient(
                OkHttpClient.Builder().readTimeout(Duration.ZERO).pingInterval(Duration.ofSeconds(20)).build()
            ),
            ProtocolClientConfig(
                host = "https://api.lociai.fyi",
                serializationStrategy = GoogleJavaLiteProtobufStrategy(),
                timeoutOracle = simpleTimeouts(unaryTimeout = 30.seconds, streamTimeout = 10.minutes),
            ),
        )
    private val auth = AuthServiceClient(client)

    @Test
    fun dropAndResume() = runBlocking {
        val id = UUID.randomUUID().toString().take(8)
        val address = "android-s1-$id@example.com"
        val secret = "Aa1!" + UUID.randomUUID()
        auth
            .register(
                registerRequest {
                    username = "android-s1-$id"
                    email = address
                    password = secret
                }
            )
            .getOrThrow()
        val login =
            auth
                .login(
                    loginRequest {
                        email = address
                        password = secret
                    }
                )
                .getOrThrow()
        var bearer = bearer(login.accessToken)
        try {
            val refreshed =
                auth.refreshToken(refreshTokenRequest { refreshToken = login.refreshToken }).getOrThrow()
            assertTrue(refreshed.refreshToken != login.refreshToken, "refresh must rotate")
            val reused = auth.refreshToken(refreshTokenRequest { refreshToken = login.refreshToken })
            println("S1 reused refresh token: ${(reused as? ResponseMessage.Failure)?.cause?.code}")
            bearer = bearer(refreshed.accessToken)

            val plan = EntitlementServiceClient(client).getEntitlements(getEntitlementsRequest {}, bearer).getOrThrow()
            println("S1 entitlements: ${plan.serializedSize} bytes")

            search(bearer)
        } finally {
            val gone =
                UserServiceClient(client).deleteAccount(deleteAccountRequest { confirmation = "DELETE" }, bearer)
            println("S1 account deleted: ${gone is ResponseMessage.Success} ${(gone as? ResponseMessage.Failure)?.cause}")
            assertIs<ResponseMessage.Success<*>>(gone)
        }
    }

    private suspend fun search(bearer: Headers) {
        val request = chatRequest {
            message = "Two quiet museums in Porto"
            cityName = "Porto"
            requestId = UUID.randomUUID().toString()
            timezone = "Europe/Lisbon"
            capabilities += ClientCapability.CLIENT_CAPABILITY_HOTEL_COMPARISON
            capabilities += ClientCapability.CLIENT_CAPABILITY_TRIP_EDIT
        }
        val headers = bearer + ("Loci-Features" to listOf("multi-city"))

        val first = collect(request, headers, stopAfter = 6)
        val session = first.first { it.hasStart() }.start.sessionId
        val last = first.last().eventId
        println("S1 dropped after ${first.size} events, last id set: ${last.isNotEmpty()}")

        val second =
            collect(
                request.copy {
                    sessionId = session
                    resumeToken = last
                },
                headers,
            )
        val keys = first.map(::key).toSet()
        val repeated = second.count { key(it) in keys }
        println("S1 resumed: ${second.size} events, $repeated seen before, end=${second.last().payloadCase}")
        assertEquals(StreamEvent.PayloadCase.COMPLETE, second.last().payloadCase)
        assertEquals(session, second.last().complete.sessionId)
    }

    private fun key(event: StreamEvent) = Triple(event.eventId, event.payloadCase, event.stopIndex)

    private suspend fun collect(request: ChatRequest, headers: Headers, stopAfter: Int = Int.MAX_VALUE): List<StreamEvent> {
        val stream = ChatServiceClient(client).streamChat(headers)
        stream.sendAndClose(request).getOrThrow()
        val started = System.nanoTime()
        val events = mutableListOf<StreamEvent>()
        try {
            withTimeout(240_000) {
                for (event in stream.responseChannel()) {
                    events += event
                    if (events.size >= stopAfter) break
                }
            }
        } catch (failure: ConnectException) {
            println("S1 stream ended with ${failure.code} '${failure.message}' metadata=${failure.metadata.keys}")
            if (failure.code != Code.CANCELED) throw failure
        } finally {
            stream.receiveClose()
        }
        val cases = events.groupingBy { it.payloadCase }.eachCount()
        println("S1 ${events.size} events in ${(System.nanoTime() - started) / 1_000_000} ms: $cases")
        events.filter { it.hasError() }.forEach { println("S1 error event: ${it.error.internalCode}") }
        return events
    }

    private fun bearer(token: String): Headers = mapOf("Authorization" to listOf("Bearer $token"))
}
