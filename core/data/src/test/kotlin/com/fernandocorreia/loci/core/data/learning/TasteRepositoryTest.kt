package com.fernandocorreia.loci.core.data.learning

import com.fernandocorreia.loci.core.data.FakeClient
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.proto.loci.recommendation.personalizationSettings
import com.fernandocorreia.proto.loci.recommendation.resetTasteProfileRequest
import com.fernandocorreia.proto.loci.recommendation.resetTasteProfileResponse
import com.fernandocorreia.proto.loci.recommendation.tasteProfile
import com.fernandocorreia.proto.loci.recommendation.tasteTrait
import com.fernandocorreia.proto.loci.recommendation.updatePersonalizationSettingsRequest
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TasteRepositoryTest {
    private val client = FakeClient()
    private val repository = ConnectTasteRepository(client)

    @Test
    fun readsTheSwitches() = runTest {
        client.replies["GetPersonalizationSettings"] = personalizationSettings { contributeAggregate = true }
        val expected = Personalisation(isOn = false, contributes = true)
        assertEquals(ApiResult.Ok(expected), repository.personalisation())
    }

    /** The server stores all of them each time, and takes a missing one for off. */
    @Test
    fun savesBothSwitchesAndThatTheNoticeWasSeen() = runTest {
        client.replies["UpdatePersonalizationSettings"] = personalizationSettings { personalizationEnabled = true }
        val saved = Personalisation(isOn = true, contributes = false)
        assertEquals(ApiResult.Ok(saved), repository.save(saved))
        val request = updatePersonalizationSettingsRequest {
            personalizationEnabled = true
            disclosureSeen = true
        }
        assertEquals(listOf<Any>(request), client.sent)
    }

    @Test
    fun readsWhatWasLearned() = runTest {
        client.replies["GetTasteProfile"] = tasteProfile {
            feedbackCount = 7
            traits += tasteTrait {
                key = "museum"
                label = "Museum"
                score = 0.8
            }
            traits += tasteTrait {
                key = "nightclub"
                label = "Nightclub"
                score = -0.5
            }
        }
        val traits = listOf(TasteTrait("museum", "Museum", 0.8), TasteTrait("nightclub", "Nightclub", -0.5))
        assertEquals(ApiResult.Ok(Taste(traits, signals = 7)), repository.taste())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun aResetFinishesWhenThePageCloses() = runTest {
        client.replies["ResetTasteProfile"] = resetTasteProfileResponse { success = true }
        val reply = CompletableDeferred<Unit>()
        client.before = { reply.await() }
        var result: ApiResult<Unit>? = null
        val page = launch { result = repository.reset() }
        runCurrent()
        page.cancel()
        reply.complete(Unit)
        page.join()
        assertEquals(ApiResult.Ok(Unit), result)
        assertEquals(listOf<Any>(resetTasteProfileRequest { confirmation = "RESET" }), client.sent)
    }
}
