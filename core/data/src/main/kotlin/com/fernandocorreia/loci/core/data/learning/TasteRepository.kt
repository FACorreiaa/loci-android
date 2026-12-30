package com.fernandocorreia.loci.core.data.learning

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.proto.loci.recommendation.PersonalizationSettings
import com.fernandocorreia.proto.loci.recommendation.RecommendationServiceClient
import com.fernandocorreia.proto.loci.recommendation.getPersonalizationSettingsRequest
import com.fernandocorreia.proto.loci.recommendation.getTasteProfileRequest
import com.fernandocorreia.proto.loci.recommendation.resetTasteProfileRequest
import com.fernandocorreia.proto.loci.recommendation.updatePersonalizationSettingsRequest
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** [isOn] lets the server learn from what the person does and use it; [contributes] lets it count in city trends. */
public data class Personalisation(val isOn: Boolean, val contributes: Boolean)

/** A kind of place. [score] goes from -1 to 1: below zero is something the person avoids. */
public data class TasteTrait(val key: String, val label: String, val score: Double)

/** [signals] is how many of the person's actions the server has kept. */
public data class Taste(val traits: List<TasteTrait> = emptyList(), val signals: Int = 0)

/** The server answers a failure here with the database's own words. Never show its sentence. */
public interface TasteRepository {
    public suspend fun personalisation(): ApiResult<Personalisation>

    /** Both switches, every time: of two saves on their way at once, the one that lands last wins. */
    public suspend fun save(personalisation: Personalisation): ApiResult<Personalisation>

    public suspend fun taste(): ApiResult<Taste>

    /** Deletes what was learned and the actions behind it. Finishes even when nobody waits for it any more. */
    public suspend fun reset(): ApiResult<Unit>
}

internal class ConnectTasteRepository @Inject constructor(client: ProtocolClientInterface) : TasteRepository {
    private val recommendations = RecommendationServiceClient(client)

    override suspend fun personalisation(): ApiResult<Personalisation> =
        recommendations.getPersonalizationSettings(getPersonalizationSettingsRequest {}).toResult().map { it.read() }

    override suspend fun save(personalisation: Personalisation): ApiResult<Personalisation> {
        val request = updatePersonalizationSettingsRequest {
            personalizationEnabled = personalisation.isOn
            contributeAggregate = personalisation.contributes
            disclosureSeen = true
        }
        return recommendations.updatePersonalizationSettings(request).toResult().map { it.read() }
    }

    override suspend fun taste(): ApiResult<Taste> =
        recommendations.getTasteProfile(getTasteProfileRequest {}).toResult().map { reply ->
            Taste(reply.traitsList.map { TasteTrait(it.key, it.label, it.score) }, reply.feedbackCount)
        }

    override suspend fun reset(): ApiResult<Unit> =
        withContext(NonCancellable) {
            recommendations.resetTasteProfile(resetTasteProfileRequest { confirmation = "RESET" }).toResult().map {}
        }

    private fun PersonalizationSettings.read() = Personalisation(personalizationEnabled, contributeAggregate)
}
