package com.fernandocorreia.loci.core.data.planning

import com.fernandocorreia.loci.core.data.FakeClient
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.proto.loci.common.response
import com.fernandocorreia.proto.loci.interest.createInterestRequest
import com.fernandocorreia.proto.loci.interest.deleteInterestRequest
import com.fernandocorreia.proto.loci.interest.getInterestsRequest
import com.fernandocorreia.proto.loci.interest.getInterestsResponse
import com.fernandocorreia.proto.loci.interest.interest
import com.fernandocorreia.proto.loci.interest.updateInterestRequest
import com.fernandocorreia.proto.loci.tags.createTagRequest
import com.fernandocorreia.proto.loci.tags.createTagResponse
import com.fernandocorreia.proto.loci.tags.deleteTagRequest
import com.fernandocorreia.proto.loci.tags.deleteTagResponse
import com.fernandocorreia.proto.loci.tags.getTagsResponse
import com.fernandocorreia.proto.loci.tags.tag
import com.fernandocorreia.proto.loci.tags.updateTagRequest
import com.fernandocorreia.proto.loci.tags.updateTagResponse
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class LabelRepositoryTest {
    private val client = FakeClient()
    private val repository = ConnectLabelRepository(client)

    @Test
    fun readsWhoseItIs() = runTest {
        client.replies["GetTags"] = getTagsResponse {
            tags += tag {
                id = "t1"
                name = "Slow mornings"
                description = "No plans before ten"
                tagType = "pace"
                source = "personal"
                active = true
            }
            tags += tag {
                id = "t2"
                name = "Vegan"
                source = "global"
            }
        }
        val own = TravelLabel("t1", "Slow mornings", "No plans before ten", "pace", isActive = true, LabelOrigin.Own)
        val builtIn = TravelLabel("t2", "Vegan", isActive = false, origin = LabelOrigin.BuiltIn)
        assertEquals(ApiResult.Ok(listOf(own, builtIn)), repository.labels(LabelKind.Tag))
        client.replies["GetInterests"] = getInterestsResponse {
            interests += interest {
                id = "i1"
                name = "Jazz"
                active = true
            }
        }
        assertEquals(ApiResult.Ok(listOf(TravelLabel("i1", "Jazz"))), repository.labels(LabelKind.Interest))
        assertEquals(getInterestsRequest { activeOnly = false }, client.sent.last())
    }

    @Test
    fun anInterestLeavesAnEmptyDescriptionOut() = runTest {
        client.replies["CreateInterest"] = response {}
        client.replies["UpdateInterest"] = response {}
        client.replies["DeleteInterest"] = response {}
        repository.create(LabelKind.Interest, LabelText("Jazz"))
        assertEquals(
            createInterestRequest {
                name = "Jazz"
                active = true
            },
            client.sent.last(),
        )
        repository.update(LabelKind.Interest, TravelLabel("i1", "Jazz", "Live", isActive = false))
        assertEquals(
            updateInterestRequest {
                interestId = "i1"
                name = "Jazz"
                description = "Live"
                active = false
            },
            client.sent.last(),
        )
        repository.delete(LabelKind.Interest, "i1")
        assertEquals(deleteInterestRequest { interestId = "i1" }, client.sent.last())
    }

    @Test
    fun aTagSendsItsType() = runTest {
        client.replies["CreateTag"] = createTagResponse {}
        client.replies["UpdateTag"] = updateTagResponse {}
        client.replies["DeleteTag"] = deleteTagResponse {}
        repository.create(LabelKind.Tag, LabelText("Slow", "No rush", "pace"))
        assertEquals(
            createTagRequest {
                name = "Slow"
                description = "No rush"
                tagType = "pace"
                active = true
            },
            client.sent.last(),
        )
        repository.update(LabelKind.Tag, TravelLabel("t1", "Slow", type = "pace", isActive = false))
        assertEquals(
            updateTagRequest {
                tagId = "t1"
                name = "Slow"
                tagType = "pace"
                active = false
            },
            client.sent.last(),
        )
        repository.delete(LabelKind.Tag, "t1")
        assertEquals(deleteTagRequest { tagId = "t1" }, client.sent.last())
    }
}
