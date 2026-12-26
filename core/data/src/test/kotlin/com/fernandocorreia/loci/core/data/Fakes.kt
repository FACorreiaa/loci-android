package com.fernandocorreia.loci.core.data

import com.connectrpc.BidirectionalStreamInterface
import com.connectrpc.ClientOnlyStreamInterface
import com.connectrpc.ConnectException
import com.connectrpc.Headers
import com.connectrpc.MethodSpec
import com.connectrpc.ProtocolClientInterface
import com.connectrpc.ResponseMessage
import com.connectrpc.ServerOnlyStreamInterface
import com.connectrpc.UnaryBlockingCall
import com.connectrpc.http.Cancelable
import com.fernandocorreia.loci.core.session.SessionPhase
import com.fernandocorreia.loci.core.session.Sessions
import com.fernandocorreia.loci.core.session.SignOutReason
import com.fernandocorreia.loci.core.storage.StoredSession
import kotlinx.coroutines.flow.MutableStateFlow

internal class FakeSessions : Sessions {
    override val phase = MutableStateFlow<SessionPhase>(SessionPhase.SignedOut())
    var kept: Pair<StoredSession, Boolean>? = null
    var keeps = true

    override suspend fun start() = Unit

    override suspend fun signedIn(session: StoredSession, isNewUser: Boolean): Boolean {
        if (keeps) kept = session to isNewUser
        return keeps
    }

    var name: String? = null

    override suspend fun renamed(username: String) {
        name = username
    }

    val signOuts = mutableListOf<SignOutReason?>()

    override suspend fun signOut(reason: SignOutReason?) {
        signOuts += reason
    }
}

/** Replies by method name: a message, or the exception to fail with. */
internal class FakeClient : ProtocolClientInterface {
    val replies = mutableMapOf<String, Any>()
    val sent = mutableListOf<Any>()

    /** Runs before each reply, to hold one back. */
    var before: suspend () -> Unit = {}

    override suspend fun <Input : Any, Output : Any> unary(
        request: Input,
        headers: Headers,
        methodSpec: MethodSpec<Input, Output>,
    ): ResponseMessage<Output> {
        sent += request
        before()
        return when (val reply = replies.getValue(methodSpec.path.substringAfterLast('/'))) {
            is ConnectException -> ResponseMessage.Failure(reply, emptyMap(), emptyMap())
            else -> {
                val message = requireNotNull(methodSpec.responseClass.java.cast(reply))
                ResponseMessage.Success(message, emptyMap(), emptyMap())
            }
        }
    }

    override fun <Input : Any, Output : Any> unary(
        request: Input,
        headers: Headers,
        methodSpec: MethodSpec<Input, Output>,
        onResult: (ResponseMessage<Output>) -> Unit,
    ): Cancelable = error("not used")

    override fun <Input : Any, Output : Any> unaryBlocking(
        request: Input,
        headers: Headers,
        methodSpec: MethodSpec<Input, Output>,
    ): UnaryBlockingCall<Output> = error("not used")

    override suspend fun <Input : Any, Output : Any> stream(
        headers: Headers,
        methodSpec: MethodSpec<Input, Output>,
    ): BidirectionalStreamInterface<Input, Output> = error("not used")

    override suspend fun <Input : Any, Output : Any> serverStream(
        headers: Headers,
        methodSpec: MethodSpec<Input, Output>,
    ): ServerOnlyStreamInterface<Input, Output> = error("not used")

    override suspend fun <Input : Any, Output : Any> clientStream(
        headers: Headers,
        methodSpec: MethodSpec<Input, Output>,
    ): ClientOnlyStreamInterface<Input, Output> = error("not used")
}
