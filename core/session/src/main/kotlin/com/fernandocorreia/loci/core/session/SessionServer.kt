package com.fernandocorreia.loci.core.session

import com.connectrpc.Code
import com.connectrpc.ProtocolClientInterface
import com.connectrpc.ResponseMessage
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.network.Bare
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.proto.loci.auth.AuthServiceClient
import com.fernandocorreia.proto.loci.auth.DeviceSession
import com.fernandocorreia.proto.loci.auth.listSessionsRequest
import com.fernandocorreia.proto.loci.auth.logoutRequest
import com.fernandocorreia.proto.loci.auth.refreshTokenRequest
import com.fernandocorreia.proto.loci.auth.revokeOtherSessionsRequest
import javax.inject.Inject

internal sealed interface TokenRefreshResult {
    /** An empty [refreshToken] means the old one still holds. */
    data class Refreshed(val accessToken: String, val refreshToken: String) : TokenRefreshResult

    /** The server refused the refresh token: the session is over. */
    data object Rejected : TokenRefreshResult

    /** The network or the server is in trouble: keep the session and try again later. */
    data object Unavailable : TokenRefreshResult
}

/** The calls that carry the refresh token. None goes through the client that would refresh for them. */
internal interface SessionServer {
    suspend fun refresh(refreshToken: String): TokenRefreshResult

    suspend fun logout(accessToken: String, refreshToken: String)

    suspend fun devices(accessToken: String, refreshToken: String): ApiResult<List<DeviceSession>>

    suspend fun endOtherDevices(accessToken: String, refreshToken: String): ApiResult<Unit>
}

internal class ConnectSessionServer @Inject constructor(@Bare client: ProtocolClientInterface) : SessionServer {
    private val auth = AuthServiceClient(client)

    override suspend fun refresh(refreshToken: String): TokenRefreshResult =
        when (val reply = auth.refreshToken(refreshTokenRequest { this.refreshToken = refreshToken })) {
            is ResponseMessage.Success ->
                if (reply.message.accessToken.isEmpty()) TokenRefreshResult.Unavailable
                else TokenRefreshResult.Refreshed(reply.message.accessToken, reply.message.refreshToken)
            is ResponseMessage.Failure ->
                if (reply.cause.code in REFUSALS) TokenRefreshResult.Rejected else TokenRefreshResult.Unavailable
        }

    override suspend fun logout(accessToken: String, refreshToken: String) {
        auth.logout(logoutRequest { this.refreshToken = refreshToken }, bearer(accessToken))
    }

    override suspend fun devices(accessToken: String, refreshToken: String): ApiResult<List<DeviceSession>> =
        auth
            .listSessions(listSessionsRequest { this.refreshToken = refreshToken }, bearer(accessToken))
            .toResult()
            .map { it.sessionsList }

    override suspend fun endOtherDevices(accessToken: String, refreshToken: String): ApiResult<Unit> =
        auth
            .revokeOtherSessions(revokeOtherSessionsRequest { this.refreshToken = refreshToken }, bearer(accessToken))
            .toResult()
            .map {}

    private fun bearer(token: String) = mapOf("Authorization" to listOf("Bearer $token"))

    private companion object {
        val REFUSALS = setOf(Code.UNAUTHENTICATED, Code.INVALID_ARGUMENT, Code.PERMISSION_DENIED, Code.NOT_FOUND)
    }
}
