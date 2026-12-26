package com.fernandocorreia.loci.core.network

import com.connectrpc.BidirectionalStreamInterface
import com.connectrpc.ClientOnlyStreamInterface
import com.connectrpc.Code
import com.connectrpc.Headers
import com.connectrpc.MethodSpec
import com.connectrpc.ProtocolClientInterface
import com.connectrpc.ResponseMessage
import com.connectrpc.ServerOnlyStreamInterface
import com.connectrpc.UnaryBlockingCall
import com.connectrpc.http.Cancelable

/**
 * Puts the access token on every call, unless the caller set `Authorization` itself. A unary call that comes back
 * `UNAUTHENTICATED` is repeated once with a new token, if it [repeats]. A stream is not: whoever reads it opens it
 * again.
 */
public class AuthorizedClient(
    private val delegate: ProtocolClientInterface,
    private val tokens: TokenSource,
    private val repeats: Boolean = true,
) : ProtocolClientInterface {
    override suspend fun <Input : Any, Output : Any> unary(
        request: Input,
        headers: Headers,
        methodSpec: MethodSpec<Input, Output>,
    ): ResponseMessage<Output> {
        val token = tokenFor(headers)
        val first = delegate.unary(request, token?.let { headers.withToken(it) } ?: headers, methodSpec)
        val refused = (first as? ResponseMessage.Failure)?.cause?.code == Code.UNAUTHENTICATED
        val replacement = if (repeats && refused && token != null) tokens.replacementFor(token) else null
        return replacement?.let { delegate.unary(request, headers.withToken(it), methodSpec) } ?: first
    }

    override suspend fun <Input : Any, Output : Any> stream(
        headers: Headers,
        methodSpec: MethodSpec<Input, Output>,
    ): BidirectionalStreamInterface<Input, Output> = delegate.stream(authorized(headers), methodSpec)

    override suspend fun <Input : Any, Output : Any> serverStream(
        headers: Headers,
        methodSpec: MethodSpec<Input, Output>,
    ): ServerOnlyStreamInterface<Input, Output> = delegate.serverStream(authorized(headers), methodSpec)

    override suspend fun <Input : Any, Output : Any> clientStream(
        headers: Headers,
        methodSpec: MethodSpec<Input, Output>,
    ): ClientOnlyStreamInterface<Input, Output> = delegate.clientStream(authorized(headers), methodSpec)

    override fun <Input : Any, Output : Any> unary(
        request: Input,
        headers: Headers,
        methodSpec: MethodSpec<Input, Output>,
        onResult: (ResponseMessage<Output>) -> Unit,
    ): Cancelable = throw UnsupportedOperationException(SUSPEND_ONLY)

    override fun <Input : Any, Output : Any> unaryBlocking(
        request: Input,
        headers: Headers,
        methodSpec: MethodSpec<Input, Output>,
    ): UnaryBlockingCall<Output> = throw UnsupportedOperationException(SUSPEND_ONLY)

    private suspend fun authorized(headers: Headers): Headers =
        tokenFor(headers)?.let { headers.withToken(it) } ?: headers

    private suspend fun tokenFor(headers: Headers): String? =
        if (headers.keys.any { it.equals(AUTHORIZATION, ignoreCase = true) }) null else tokens.accessToken()

    private fun Headers.withToken(token: String): Headers = this + (AUTHORIZATION to listOf("Bearer $token"))

    private companion object {
        const val AUTHORIZATION = "Authorization"
        const val SUSPEND_ONLY = "Use the suspending call: this one would leave without a token"
    }
}
