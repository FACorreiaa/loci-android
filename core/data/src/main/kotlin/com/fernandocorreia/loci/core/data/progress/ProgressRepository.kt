package com.fernandocorreia.loci.core.data.progress

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.proto.loci.gamification.FieldProfile
import com.fernandocorreia.proto.loci.gamification.GamificationServiceClient
import com.fernandocorreia.proto.loci.gamification.getFieldProfileRequest
import javax.inject.Inject

/** What the person earned by exploring. */
public interface ProgressRepository {
    public suspend fun fieldProfile(): ApiResult<FieldProfile>
}

internal class ConnectProgressRepository @Inject constructor(client: ProtocolClientInterface) : ProgressRepository {
    private val gamification = GamificationServiceClient(client)

    override suspend fun fieldProfile(): ApiResult<FieldProfile> =
        gamification.getFieldProfile(getFieldProfileRequest {}).toResult().map { it.profile }
}
