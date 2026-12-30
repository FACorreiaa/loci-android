package com.fernandocorreia.loci.core.data.tasks

import com.connectrpc.ProtocolClientInterface
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.map
import com.fernandocorreia.loci.core.network.toResult
import com.fernandocorreia.proto.loci.chat.Watch
import com.fernandocorreia.proto.loci.chat.WatchServiceClient
import com.fernandocorreia.proto.loci.chat.deleteWatchRequest
import com.fernandocorreia.proto.loci.chat.listWatchesRequest
import java.time.Instant
import javax.inject.Inject
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.withContext

/** Something the person asked Lugarly to keep an eye on. [schedule] is in words; [spec] is what it does each time. */
public data class StandingTask(
    val id: String,
    val title: String,
    val schedule: String,
    val spec: String,
    /** False when it is paused. */
    val isOn: Boolean,
    val nextRun: Instant?,
)

/** The server calls them watches. */
public interface StandingTaskRepository {
    /** Those of every conversation, the one that runs next first. */
    public suspend fun tasks(): ApiResult<List<StandingTask>>

    /** For good. Finishes even when nobody waits for it any more. */
    public suspend fun stop(id: String): ApiResult<Unit>
}

internal class ConnectStandingTaskRepository @Inject constructor(client: ProtocolClientInterface) :
    StandingTaskRepository {
    private val watches = WatchServiceClient(client)

    override suspend fun tasks(): ApiResult<List<StandingTask>> =
        watches.listWatches(listWatchesRequest {}).toResult().map { reply -> reply.watchesList.map { it.read() } }

    override suspend fun stop(id: String): ApiResult<Unit> =
        withContext(NonCancellable) {
            val request = deleteWatchRequest { this.id = id }
            watches.deleteWatch(request).toResult().map {}
        }

    private fun Watch.read() =
        StandingTask(
            id = id,
            title = title,
            schedule = scheduleHuman,
            spec = spec,
            isOn = enabled,
            nextRun = if (hasNextRunAt()) Instant.ofEpochSecond(nextRunAt.seconds) else null,
        )
}
