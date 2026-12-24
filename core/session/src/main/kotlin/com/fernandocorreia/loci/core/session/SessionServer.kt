package com.fernandocorreia.loci.core.session

import com.connectrpc.Code
import com.connectrpc.ProtocolClientInterface
import com.connectrpc.ResponseMessage
import com.fernandocorreia.loci.core.network.Bare
import com.fernandocorreia.proto.loci.auth.AuthServiceClient
import com.fernandocorreia.proto.loci.auth.logoutRequest
import com.fernandocorreia.proto.loci.auth.refreshTokenRequest
import javax.inject.Inject

internal sealed interface TokenRefreshResult {
    /** An empty [refreshToken] means the old one still holds. */
    data class Refreshed(val accessToken: String, val refreshToken: String) : TokenRefreshResult

    /** The server refused the refresh token: the session is over. */
    data object Rejected : TokenRefreshResult

    /** The network or the server is in trouble: keep the session and try again later. */
    data object Unavailable : TokenRefreshResult
}

/** The two calls that keep and end a session. Neither goes through the client that would refresh for them. */
internal interface SessionServer {
    suspend fun refresh(refreshToken: String): TokenRefreshResult

    suspend fun logout(accessToken: String, refreshToken: String)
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
        val bearer = mapOf("Authorization" to listOf("Bearer $accessToken"))
        auth.logout(logoutRequest { this.refreshToken = refreshToken }, bearer)
    }

    private companion object {
        val REFUSALS = setOf(Code.UNAUTHENTICATED, Code.INVALID_ARGUMENT, Code.PERMISSION_DENIED, Code.NOT_FOUND)
    }
}
