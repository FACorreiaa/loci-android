package s1app

import android.app.Activity
import android.os.Bundle
import android.util.Log
import com.connectrpc.ProtocolClientConfig
import com.connectrpc.ResponseMessage
import com.connectrpc.extensions.GoogleJavaLiteProtobufStrategy
import com.connectrpc.impl.ProtocolClient
import com.connectrpc.okhttp.ConnectOkHttpClient
import com.connectrpc.simpleTimeouts
import com.fernandocorreia.proto.loci.bundle.v1.BundleServiceClient
import com.fernandocorreia.proto.loci.bundle.v1.listBundlesRequest
import com.fernandocorreia.proto.loci.chat.StreamEvent
import com.fernandocorreia.proto.loci.chat.chatRequest
import com.fernandocorreia.proto.loci.entitlement.v1.EntitlementServiceClient
import com.fernandocorreia.proto.loci.entitlement.v1.getEntitlementsRequest
import com.fernandocorreia.proto.loci.statistics.StatisticsServiceClient
import com.fernandocorreia.proto.loci.statistics.streamMainPageStatisticsRequest
import java.time.Duration
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import okhttp3.OkHttpClient

/** S1 on a device, shrunk by R8. Results go to logcat under S1R8. */
class MainActivity : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        MainScope().launch(Dispatchers.IO) {
            check("local", ::local)
            check("unary", ::unary)
            check("error", ::error)
            check("stream", ::stream)
            Log.i(TAG, "finished")
        }
    }

    private suspend fun check(name: String, body: suspend () -> String) {
        runCatching { body() }
            .onSuccess { Log.i(TAG, "$name ok: $it") }
            .onFailure { Log.e(TAG, "$name FAILED", it) }
    }

    /** The biggest message in the app, there and back, with nothing on the network. */
    private suspend fun local(): String {
        val request = chatRequest {
            message = "Porto"
            cityName = "Porto"
        }
        val back = com.fernandocorreia.proto.loci.chat.ChatRequest.parseFrom(request.toByteArray())
        check(back == request)
        return "${StreamEvent.parseFrom(ByteArray(0)).payloadCase}"
    }

    private suspend fun unary(): String =
        when (val answer = BundleServiceClient(client).listBundles(listBundlesRequest {})) {
            is ResponseMessage.Success -> "${answer.message.serializedSize} bytes"
            is ResponseMessage.Failure -> throw answer.cause
        }

    private suspend fun error(): String =
        when (val answer = EntitlementServiceClient(client).getEntitlements(getEntitlementsRequest {})) {
            is ResponseMessage.Success -> error("signed out, yet it answered")
            is ResponseMessage.Failure -> "${answer.cause.code}"
        }

    private suspend fun stream(): String {
        val stream = StatisticsServiceClient(client).streamMainPageStatistics()
        stream.sendAndClose(streamMainPageStatisticsRequest { updateIntervalSeconds = 1 }).getOrThrow()
        val first = stream.responseChannel().receive()
        stream.receiveClose()
        return "${first.payloadCase}"
    }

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

    private companion object {
        const val TAG = "S1R8"
    }
}
