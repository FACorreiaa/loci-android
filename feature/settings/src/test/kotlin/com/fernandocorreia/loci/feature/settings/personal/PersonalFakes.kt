package com.fernandocorreia.loci.feature.settings.personal

import com.fernandocorreia.loci.core.data.learning.ActionKind
import com.fernandocorreia.loci.core.data.learning.Memory
import com.fernandocorreia.loci.core.data.learning.MemoryRepository
import com.fernandocorreia.loci.core.data.learning.Personalisation
import com.fernandocorreia.loci.core.data.learning.RememberedAction
import com.fernandocorreia.loci.core.data.learning.RememberedTrait
import com.fernandocorreia.loci.core.data.learning.Taste
import com.fernandocorreia.loci.core.data.learning.TasteRepository
import com.fernandocorreia.loci.core.data.learning.TasteTrait
import com.fernandocorreia.loci.core.data.tasks.StandingTask
import com.fernandocorreia.loci.core.data.tasks.StandingTaskRepository
import com.fernandocorreia.loci.core.domain.ApiResult
import java.time.Instant

internal val NOW: Instant = Instant.parse("2026-12-30T12:00:00Z")

internal val LEARNED =
    Taste(listOf(TasteTrait("museum", "Museum", 0.8), TasteTrait("nightclub", "Nightclub", -0.5)), signals = 7)

private val FADO = RememberedAction("f1", ActionKind.Favorited, "Museu do Fado", "Lisbon", NOW)
private val MAAT = RememberedAction("f2", ActionKind.Visited, "MAAT", "", NOW.minusSeconds(86_400))
internal val MUSEUM = RememberedTrait("museum", "Museum", 0.8, 2, listOf(FADO, MAAT))
internal val NIGHTCLUB =
    RememberedTrait(
        "nightclub",
        "Nightclub",
        -0.5,
        2,
        listOf(RememberedAction("f3", ActionKind.Skipped, "Lux", "", null)),
    )

internal val RAIN =
    StandingTask(
        "w1",
        "Rain in Lisbon",
        "Every day at 08:00",
        "Say if it will rain in Lisbon today",
        isOn = true,
        nextRun = Instant.parse("2026-12-31T08:00:00Z"),
    )
internal val STRIKES = StandingTask("w2", "Ferry strikes", "Every Monday", spec = "", isOn = false, nextRun = NOW)

/** Keeps the switches as the server does: what a save that worked brought. */
internal class FakeTaste(var kept: Personalisation = Personalisation(isOn = true, contributes = false)) :
    TasteRepository {
    val sent = mutableListOf<Any>()
    var taste = LEARNED
    var onRead: suspend () -> ApiResult<Personalisation> = { ApiResult.Ok(kept) }
    var onTaste: suspend () -> ApiResult<Taste> = { ApiResult.Ok(taste) }

    var answer: suspend () -> ApiResult<Unit> = { ApiResult.Ok(Unit) }

    override suspend fun personalisation(): ApiResult<Personalisation> = onRead()

    override suspend fun save(personalisation: Personalisation): ApiResult<Personalisation> {
        sent += personalisation
        return when (val reply = answer()) {
            is ApiResult.Ok -> {
                kept = personalisation
                ApiResult.Ok(kept)
            }
            is ApiResult.Err -> reply
        }
    }

    override suspend fun taste(): ApiResult<Taste> = onTaste()

    override suspend fun reset(): ApiResult<Unit> {
        sent += "reset"
        return answer()
    }
}

internal class FakeMemory(var memory: Memory = Memory(isLearning = true, listOf(MUSEUM, NIGHTCLUB))) :
    MemoryRepository {
    val sent = mutableListOf<String>()
    var onRead: suspend () -> ApiResult<Memory> = { ApiResult.Ok(memory) }
    var answer: suspend () -> ApiResult<Unit> = { ApiResult.Ok(Unit) }

    override suspend fun memory(): ApiResult<Memory> = onRead()

    override suspend fun forgetTrait(key: String): ApiResult<Unit> {
        sent += "trait $key"
        return answer()
    }

    override suspend fun forgetAction(id: String): ApiResult<Unit> {
        sent += "action $id"
        return answer()
    }
}

internal class FakeStandingTasks(var list: List<StandingTask> = listOf(RAIN, STRIKES)) : StandingTaskRepository {
    val sent = mutableListOf<String>()
    var onList: suspend () -> ApiResult<List<StandingTask>> = { ApiResult.Ok(list) }
    var answer: suspend () -> ApiResult<Unit> = { ApiResult.Ok(Unit) }

    override suspend fun tasks(): ApiResult<List<StandingTask>> = onList()

    override suspend fun stop(id: String): ApiResult<Unit> {
        sent += id
        return answer().also { reply -> if (reply is ApiResult.Ok) list = list.filterNot { it.id == id } }
    }
}
