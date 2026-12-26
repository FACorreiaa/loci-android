package com.fernandocorreia.loci.core.data.planning

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.proto.loci.interest.InterestServiceClient
import com.fernandocorreia.proto.loci.interest.createInterestRequest
import com.fernandocorreia.proto.loci.interest.deleteInterestRequest
import com.fernandocorreia.proto.loci.interest.getInterestsRequest
import com.fernandocorreia.proto.loci.interest.updateInterestRequest
import com.fernandocorreia.proto.loci.tags.TagsServiceClient
import com.fernandocorreia.proto.loci.tags.createTagRequest
import com.fernandocorreia.proto.loci.tags.deleteTagRequest
import com.fernandocorreia.proto.loci.tags.getTagsRequest
import com.fernandocorreia.proto.loci.tags.updateTagRequest
import javax.inject.Inject

/** Interests and tags, which the server keeps in the same way: built-in ones, and the person's own. */
public enum class LabelKind {
    Interest,
    Tag,
}

public enum class LabelOrigin {
    /** Everyone has it. A person can only switch it on or off. */
    BuiltIn,
    Own,

    /** The server did not say. It never does for interests. */
    Unknown,
}

public data class TravelLabel(
    val id: String,
    val name: String,
    val description: String = "",
    /** Only of a tag. */
    val type: String = "",
    val isActive: Boolean = true,
    val origin: LabelOrigin = LabelOrigin.Unknown,
)

/** What a person types for one. An empty [description] is left out: the server cannot clear it. */
public data class LabelText(val name: String, val description: String = "", val type: String = "")

/**
 * The server answers every refusal here as an internal error, with the database's own words. Never show its sentence.
 */
public interface LabelRepository {
    public suspend fun labels(kind: LabelKind): ApiResult<List<TravelLabel>>

    /** It starts switched on. */
    public suspend fun create(kind: LabelKind, text: LabelText): ApiResult<Unit>

    /** All of [label]. For a built-in one the server takes only the switch; for a tag, not the description. */
    public suspend fun update(kind: LabelKind, label: TravelLabel): ApiResult<Unit>

    /** Only one of the person's own. */
    public suspend fun delete(kind: LabelKind, id: String): ApiResult<Unit>
}

internal class ConnectLabelRepository @Inject constructor(client: ProtocolClientInterface) : LabelRepository {
    private val interests = InterestServiceClient(client)
    private val tags = TagsServiceClient(client)

    override suspend fun labels(kind: LabelKind): ApiResult<List<TravelLabel>> =
        when (kind) {
            LabelKind.Interest ->
                interests.getInterests(getInterestsRequest { activeOnly = false }).toResult().map { reply ->
                    reply.interestsList.map {
                        TravelLabel(it.id, it.name, it.description, isActive = it.active, origin = origin(it.source))
                    }
                }
            LabelKind.Tag ->
                tags.getTags(getTagsRequest {}).toResult().map { reply ->
                    reply.tagsList.map {
                        TravelLabel(it.id, it.name, it.description, it.tagType, it.active, origin(it.source))
                    }
                }
        }

    override suspend fun create(kind: LabelKind, text: LabelText): ApiResult<Unit> =
        when (kind) {
            LabelKind.Interest -> {
                val request = createInterestRequest {
                    name = text.name
                    if (text.description.isNotEmpty()) description = text.description
                    active = true
                }
                interests.createInterest(request).toResult().map {}
            }
            LabelKind.Tag -> {
                val request = createTagRequest {
                    name = text.name
                    description = text.description
                    tagType = text.type
                    active = true
                }
                tags.createTag(request).toResult().map {}
            }
        }

    override suspend fun update(kind: LabelKind, label: TravelLabel): ApiResult<Unit> =
        when (kind) {
            LabelKind.Interest -> {
                val request = updateInterestRequest {
                    interestId = label.id
                    name = label.name
                    if (label.description.isNotEmpty()) description = label.description
                    active = label.isActive
                }
                interests.updateInterest(request).toResult().map {}
            }
            LabelKind.Tag -> {
                val request = updateTagRequest {
                    tagId = label.id
                    name = label.name
                    description = label.description
                    tagType = label.type
                    active = label.isActive
                }
                tags.updateTag(request).toResult().map {}
            }
        }

    override suspend fun delete(kind: LabelKind, id: String): ApiResult<Unit> =
        when (kind) {
            LabelKind.Interest -> interests.deleteInterest(deleteInterestRequest { interestId = id }).toResult().map {}
            LabelKind.Tag -> tags.deleteTag(deleteTagRequest { tagId = id }).toResult().map {}
        }

    private fun origin(source: String) =
        when (source) {
            "global" -> LabelOrigin.BuiltIn
            "custom",
            "personal" -> LabelOrigin.Own
            else -> LabelOrigin.Unknown
        }
}
