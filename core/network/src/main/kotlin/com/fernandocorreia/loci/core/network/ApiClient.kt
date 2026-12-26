package com.fernandocorreia.loci.core.network

import com.connectrpc.ProtocolClientConfig
import com.connectrpc.ProtocolClientInterface
import com.connectrpc.extensions.GoogleJavaLiteProtobufStrategy
import com.connectrpc.impl.ProtocolClient
import com.connectrpc.okhttp.ConnectOkHttpClient
import com.connectrpc.simpleTimeouts
import java.time.Duration
import javax.inject.Qualifier
import kotlin.time.Duration.Companion.minutes
import kotlin.time.Duration.Companion.seconds
import okhttp3.OkHttpClient

/** Where the API is and what the app calls itself; Security in Settings shows [userAgent] beside each session. */
public data class ApiConfig(val baseUrl: String, val userAgent: String)

/** The client that adds no token: for signing in, and for refreshing the token itself. */
@Qualifier @Retention(AnnotationRetention.BINARY) public annotation class Bare

/**
 * The client that adds the token and never sends a call twice. For the calls that answer `UNAUTHENTICATED` to a wrong
 * password or code: with the usual client each mistake would count twice towards the lockout.
 */
@Qualifier @Retention(AnnotationRetention.BINARY) public annotation class SendOnce

/**
 * The API over binary protobuf. The library's own limit is 10 seconds for every call, streams included, so both are set
 * here; the ping notices a dead connection that a stream would otherwise wait on.
 */
internal fun apiClient(config: ApiConfig): ProtocolClientInterface {
    val http =
        ConnectOkHttpClient.configureClient(OkHttpClient.Builder())
            .pingInterval(Duration.ofSeconds(PING_SECONDS))
            .addInterceptor { chain ->
                chain.proceed(chain.request().newBuilder().header("User-Agent", config.userAgent).build())
            }
            .build()
    return ProtocolClient(
        ConnectOkHttpClient(http),
        ProtocolClientConfig(
            host = config.baseUrl,
            serializationStrategy = GoogleJavaLiteProtobufStrategy(),
            timeoutOracle = simpleTimeouts(unaryTimeout = 30.seconds, streamTimeout = 10.minutes),
        ),
    )
}

private const val PING_SECONDS = 20L
