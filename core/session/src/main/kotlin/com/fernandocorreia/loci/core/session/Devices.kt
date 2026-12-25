package com.fernandocorreia.loci.core.session

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.network.SendOnce
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.proto.loci.auth.AuthServiceClient
import com.fernandocorreia.proto.loci.auth.DeviceSession
import com.fernandocorreia.proto.loci.auth.revokeSessionRequest
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Where the account is signed in. Here and not in `:core:data`: the server knows this phone by its refresh token. */
public interface Devices {
    public suspend fun list(): ApiResult<List<DeviceSession>>

    /** Signs one device out. One that is gone already counts as done. */
    public suspend fun end(id: String): ApiResult<Unit>

    public suspend fun endOthers(): ApiResult<Unit>
}

internal class TokenDevices
@Inject
constructor(
    private val tokens: TokenKeeper,
    private val server: SessionServer,
    @SendOnce client: ProtocolClientInterface,
) : Devices {
    private val auth = AuthServiceClient(client)

    override suspend fun list(): ApiResult<List<DeviceSession>> =
        tokens.hold { server.devices(it.accessToken, it.refreshToken) } ?: unreachable

    override suspend fun end(id: String): ApiResult<Unit> {
        val result = auth.revokeSession(revokeSessionRequest { sessionId = id }).toResult().map {}
        // "Session not found" is UNAUTHENTICATED too.
        val isGone = result is ApiResult.Err && result.error.kind == ApiError.Kind.Unauthorized
        return if (isGone) ApiResult.Ok(Unit) else result
    }

    /**
     * Goes on when the person leaves the page: with the tokens let go, a refresh could overtake the call, and the
     * server would no longer find this phone among the devices to spare.
     */
    override suspend fun endOthers(): ApiResult<Unit> =
        withContext(NonCancellable) {
            tokens.hold { server.endOtherDevices(it.accessToken, it.refreshToken) } ?: unreachable
        }

    private companion object {
        /** A session the server refused ends by itself, so what is left is a server that did not answer. */
        val unreachable = ApiResult.Err(ApiError(ApiError.Kind.Offline))
    }
}
