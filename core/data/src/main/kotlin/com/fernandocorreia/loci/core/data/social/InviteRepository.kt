package com.fernandocorreia.loci.core.data.social

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.proto.loci.social.SocialServiceClient
import com.fernandocorreia.proto.loci.social.getMyInviteRequest
import javax.inject.Inject

/** Whoever opens [url] becomes a friend. [message] is what the server suggests to send with it, or empty. */
public data class InviteLink(val url: String, val message: String)

public interface InviteRepository {
    /** The account's own link. It never expires. */
    public suspend fun mine(): ApiResult<InviteLink>
}

internal class ConnectInviteRepository @Inject constructor(client: ProtocolClientInterface) : InviteRepository {
    private val social = SocialServiceClient(client)

    override suspend fun mine(): ApiResult<InviteLink> =
        social.getMyInvite(getMyInviteRequest {}).toResult().map { InviteLink(it.invite.url, it.invite.shareText) }
}
