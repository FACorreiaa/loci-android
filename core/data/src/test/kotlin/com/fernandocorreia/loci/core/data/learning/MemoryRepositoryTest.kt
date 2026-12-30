package com.fernandocorreia.loci.core.data.learning

import com.fernandocorreia.loci.core.data.FakeClient
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.proto.loci.memory.evidence as action
import com.fernandocorreia.proto.loci.memory.forgetEvidenceRequest
import com.fernandocorreia.proto.loci.memory.forgetEvidenceResponse
import com.fernandocorreia.proto.loci.memory.forgetTraitRequest
import com.fernandocorreia.proto.loci.memory.forgetTraitResponse
import com.fernandocorreia.proto.loci.memory.getMemoryRequest
import com.fernandocorreia.proto.loci.memory.getMemoryResponse
import com.fernandocorreia.proto.loci.memory.trait
import com.google.protobuf.timestamp
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class MemoryRepositoryTest {
    private val client = FakeClient()
    private val repository = ConnectMemoryRepository(client)

    @Test
    fun readsTraitsWithTheActionsBehindThem() = runTest {
        client.replies["GetMemory"] = getMemoryResponse {
            personalizationEnabled = true
            traits += trait {
                key = "museum"
                label = "Museum"
                score = 0.8
                evidenceCount5 = 2
                evidence7 += action {
                    id = "e1"
                    feedbackId = "f1"
                    event = "favorited"
                    poiName = "Museu do Fado"
                    cityName = "Lisbon"
                    occurredAt = timestamp { seconds = 86_400 }
                }
                evidence7 += action {
                    id = "e2"
                    feedbackId = "f2"
                    event = "teleported"
                }
            }
        }
        val known =
            RememberedAction("f1", ActionKind.Favorited, "Museu do Fado", "Lisbon", Instant.ofEpochSecond(86_400))
        val unknown = RememberedAction("f2", kind = null, place = "", city = "", at = null)
        val memory =
            Memory(isLearning = true, listOf(RememberedTrait("museum", "Museum", 0.8, 2, listOf(known, unknown))))
        assertEquals(ApiResult.Ok(memory), repository.memory())
        assertEquals(listOf<Any>(getMemoryRequest { includeEvidence = true }), client.sent)
    }

    /** A trait is named by its key, an action by its feedback: the evidence has an id too, which the server refuses. */
    @Test
    fun forgetsATraitOrOneAction() = runTest {
        client.replies["ForgetTrait"] = forgetTraitResponse { signalsRemoved = 2 }
        client.replies["ForgetEvidence"] = forgetEvidenceResponse {}
        assertEquals(ApiResult.Ok(Unit), repository.forgetTrait("museum"))
        assertEquals(ApiResult.Ok(Unit), repository.forgetAction("f1"))
        val requests =
            listOf<Any>(forgetTraitRequest { traitKey = "museum" }, forgetEvidenceRequest { feedbackId = "f1" })
        assertEquals(requests, client.sent)
    }
}
