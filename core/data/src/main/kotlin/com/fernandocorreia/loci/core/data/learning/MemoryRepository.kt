package com.fernandocorreia.loci.core.data.learning

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.proto.loci.memory.Evidence
import com.fernandocorreia.proto.loci.memory.MemoryServiceClient
import com.fernandocorreia.proto.loci.memory.Trait
import com.fernandocorreia.proto.loci.memory.forgetEvidenceRequest
import com.fernandocorreia.proto.loci.memory.forgetTraitRequest
import com.fernandocorreia.proto.loci.memory.getMemoryRequest
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

public enum class ActionKind {
    Saved,
    Favorited,
    Visited,
    Skipped,
    Reordered,
    Exported,
}

/** Something the person did. [kind] is null for one this version does not know; the other fields can be empty. */
public data class RememberedAction(
    val id: String,
    val kind: ActionKind?,
    val place: String,
    val city: String,
    val at: Instant?,
)

/** A kind of place, what the server thinks of it, and the [actions] that made it think so, newest first. */
public data class RememberedTrait(
    val key: String,
    val label: String,
    /** From -1 to 1. Below zero is something the person avoids. */
    val score: Double,
    val count: Int,
    /** Can be empty: the server may have lost them and kept the trait. */
    val actions: List<RememberedAction>,
)

/** [isLearning] is false when the person switched personalisation off. The traits are kept, and not used. */
public data class Memory(val isLearning: Boolean, val traits: List<RememberedTrait>)

/**
 * What the server learned about the person. After either call read it all again: the server counts anew, and another
 * trait may be gone or changed. Both finish even when nobody waits for them any more.
 */
public interface MemoryRepository {
    public suspend fun memory(): ApiResult<Memory>

    /** The actions behind it go too. */
    public suspend fun forgetTrait(key: String): ApiResult<Unit>

    public suspend fun forgetAction(id: String): ApiResult<Unit>
}

internal class ConnectMemoryRepository @Inject constructor(client: ProtocolClientInterface) : MemoryRepository {
    private val memories = MemoryServiceClient(client)

    override suspend fun memory(): ApiResult<Memory> =
        memories.getMemory(getMemoryRequest { includeEvidence = true }).toResult().map { reply ->
            Memory(reply.personalizationEnabled, reply.traitsList.map { it.read() })
        }

    override suspend fun forgetTrait(key: String): ApiResult<Unit> =
        withContext(NonCancellable) { memories.forgetTrait(forgetTraitRequest { traitKey = key }).toResult().map {} }

    override suspend fun forgetAction(id: String): ApiResult<Unit> =
        withContext(NonCancellable) {
            memories.forgetEvidence(forgetEvidenceRequest { feedbackId = id }).toResult().map {}
        }

    private fun Trait.read() = RememberedTrait(key, label, score, evidenceCount5, evidence7List.map { it.read() })

    private fun Evidence.read() =
        RememberedAction(
            id = feedbackId,
            kind = ActionKind.entries.firstOrNull { it.name.equals(event, ignoreCase = true) },
            place = poiName,
            city = cityName,
            at = if (hasOccurredAt()) Instant.ofEpochSecond(occurredAt.seconds) else null,
        )
}
