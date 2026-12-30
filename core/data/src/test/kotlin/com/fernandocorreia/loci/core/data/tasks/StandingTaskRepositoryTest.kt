package com.fernandocorreia.loci.core.data.tasks

import com.fernandocorreia.loci.core.data.FakeClient
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.proto.loci.chat.deleteWatchRequest
import com.fernandocorreia.proto.loci.chat.deleteWatchResponse
import com.fernandocorreia.proto.loci.chat.listWatchesRequest
import com.fernandocorreia.proto.loci.chat.listWatchesResponse
import com.fernandocorreia.proto.loci.chat.watch
import com.google.protobuf.timestamp
import java.time.Instant
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class StandingTaskRepositoryTest {
    private val client = FakeClient()
    private val repository = ConnectStandingTaskRepository(client)

    /** From iOS's `loadListsEveryWatch`: of every conversation, so the request names none. */
    @Test
    fun listsEveryTask() = runTest {
        client.replies["ListWatches"] = listWatchesResponse {
            watches += watch {
                id = "w1"
                title = "Rain in Lisbon"
                scheduleHuman = "Every day at 08:00"
                spec = "Say if it will rain"
                enabled = true
                nextRunAt = timestamp { seconds = 3_600 }
            }
            watches += watch { id = "w2" }
        }
        val rain =
            StandingTask(
                "w1",
                "Rain in Lisbon",
                "Every day at 08:00",
                "Say if it will rain",
                isOn = true,
                nextRun = Instant.ofEpochSecond(3_600),
            )
        val bare = StandingTask("w2", title = "", schedule = "", spec = "", isOn = false, nextRun = null)
        assertEquals(ApiResult.Ok(listOf(rain, bare)), repository.tasks())
        assertEquals(listOf<Any>(listWatchesRequest {}), client.sent)
    }

    @Test
    fun stopsOne() = runTest {
        client.replies["DeleteWatch"] = deleteWatchResponse {}
        assertEquals(ApiResult.Ok(Unit), repository.stop("w1"))
        assertEquals(listOf<Any>(deleteWatchRequest { id = "w1" }), client.sent)
    }
}
