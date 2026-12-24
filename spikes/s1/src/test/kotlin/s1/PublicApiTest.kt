package s1

import com.connectrpc.Code
import com.connectrpc.ProtocolClientConfig
import com.connectrpc.ResponseMessage
import com.connectrpc.extensions.GoogleJavaLiteProtobufStrategy
import com.connectrpc.impl.ProtocolClient
import com.connectrpc.okhttp.ConnectOkHttpClient
import com.connectrpc.protocols.NetworkProtocol
import com.connectrpc.simpleTimeouts
import com.fernandocorreia.proto.loci.bundle.v1.BundleServiceClient
import com.fernandocorreia.proto.loci.bundle.v1.listBundlesRequest
import com.fernandocorreia.proto.loci.entitlement.v1.EntitlementServiceClient
import com.fernandocorreia.proto.loci.entitlement.v1.getEntitlementsRequest
import com.fernandocorreia.proto.loci.statistics.StatisticsServiceClient
import com.fernandocorreia.proto.loci.statistics.streamMainPageStatisticsRequest
import java.time.Duration
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeout
import okhttp3.OkHttpClient
import okhttp3.Protocol

/** S1, signed out: binary protobuf over Connect against production. Reads only. */
class PublicApiTest {
    private var protocol: Protocol? = null

    private val http =
        OkHttpClient.Builder()
            .readTimeout(Duration.ZERO)
            .pingInterval(Duration.ofSeconds(20))
            .addNetworkInterceptor { chain -> chain.proceed(chain.request()).also { protocol = it.protocol } }
            .build()

    private val client =
        ProtocolClient(
            ConnectOkHttpClient(http),
            ProtocolClientConfig(
                host = "https://api.lociai.fyi",
                serializationStrategy = GoogleJavaLiteProtobufStrategy(),
                networkProtocol = NetworkProtocol.CONNECT,
                // The default is 10 s for every call, streams included, and a search runs for minutes.
                timeoutOracle = simpleTimeouts(unaryTimeout = 30.seconds, streamTimeout = 10.minutes),
            ),
        )

    @Test
    fun unary() = runBlocking {
        val answer = BundleServiceClient(client).listBundles(listBundlesRequest {})
        val ok = assertIs<ResponseMessage.Success<*>>(answer, "$answer")
        println("S1 unary ok over $protocol: ${ok.message.toString().take(120)}")
    }

    @Test
    fun errorCarriesItsCode() = runBlocking {
        val answer = EntitlementServiceClient(client).getEntitlements(getEntitlementsRequest {})
        val failure = assertIs<ResponseMessage.Failure<*>>(answer)
        println("S1 error: ${failure.cause.code} '${failure.cause.message}' trailers=${failure.trailers.keys}")
        assertEquals(Code.UNAUTHENTICATED, failure.cause.code)
    }

    /** The server ticks every 30 s at the fastest, so two events prove the stream outlives the 10 s default. */
    @Test
    fun serverStream() = runBlocking {
        val stream = StatisticsServiceClient(client).streamMainPageStatistics()
        stream.sendAndClose(streamMainPageStatisticsRequest { updateIntervalSeconds = 1 }).getOrThrow()
        val started = System.nanoTime()
        val arrivals = mutableListOf<Long>()
        withTimeout(45_000) {
            for (event in stream.responseChannel()) {
                arrivals += (System.nanoTime() - started) / 1_000_000
                println("S1 stream event ${arrivals.size} at ${arrivals.last()} ms: ${event.payloadCase}")
                if (arrivals.size == 2) break
            }
        }
        stream.receiveClose()
        assertEquals(2, arrivals.size)
        assertTrue(arrivals[1] - arrivals[0] > 20_000, "events must arrive as they happen: $arrivals")
    }
}
