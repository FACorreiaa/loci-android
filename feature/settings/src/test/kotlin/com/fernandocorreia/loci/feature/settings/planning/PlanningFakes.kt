package com.fernandocorreia.loci.feature.settings.planning

import com.fernandocorreia.loci.core.data.planning.LabelKind
import com.fernandocorreia.loci.core.data.planning.LabelOrigin
import com.fernandocorreia.loci.core.data.planning.LabelRepository
import com.fernandocorreia.loci.core.data.planning.LabelText
import com.fernandocorreia.loci.core.data.planning.TravelLabel
import com.fernandocorreia.loci.core.data.planning.TravelProfile
import com.fernandocorreia.loci.core.data.planning.TravelProfileRepository
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.planning.Pace
import com.fernandocorreia.loci.core.domain.planning.SearchChoices
import com.fernandocorreia.loci.core.domain.planning.TravelProfileDraft

internal val EVERYDAY = TravelProfile("p1", TravelProfileDraft("Everyday", isDefault = true))
internal val WEEKEND =
    TravelProfile("p2", TravelProfileDraft("Weekend", search = SearchChoices(15.0, budget = 3, pace = Pace.Fast)))

internal val SLOW = TravelLabel("t1", "Slow mornings", "No plans before ten", "pace", origin = LabelOrigin.Own)
internal val VEGAN = TravelLabel("t2", "Vegan", type = "diet", isActive = false, origin = LabelOrigin.BuiltIn)
internal val JAZZ = TravelLabel("i1", "Jazz", "Live, late and small")
internal val MUSEUMS = TravelLabel("i2", "Museums")

internal class FakeTravelProfiles(var list: List<TravelProfile> = listOf(EVERYDAY, WEEKEND)) : TravelProfileRepository {
    val sent = mutableListOf<Any>()
    var onList: suspend () -> ApiResult<List<TravelProfile>> = { ApiResult.Ok(list) }
    var answer: suspend () -> ApiResult<Unit> = { ApiResult.Ok(Unit) }

    override suspend fun profiles(): ApiResult<List<TravelProfile>> = onList()

    override suspend fun create(draft: TravelProfileDraft): ApiResult<Unit> {
        sent += draft
        return answer()
    }

    override suspend fun update(profile: TravelProfile, draft: TravelProfileDraft): ApiResult<Unit> {
        sent += profile.id to draft
        return answer()
    }

    override suspend fun makeDefault(id: String): ApiResult<Unit> {
        sent += "default $id"
        return answer().also { reply ->
            if (reply is ApiResult.Ok) list = list.map { it.copy(draft = it.draft.copy(isDefault = it.id == id)) }
        }
    }

    override suspend fun delete(id: String): ApiResult<Unit> {
        sent += "delete $id"
        return answer().also { reply -> if (reply is ApiResult.Ok) list = list.filterNot { it.id == id } }
    }
}

internal class FakeLabels(var lists: Map<LabelKind, List<TravelLabel>> = LABELS) : LabelRepository {
    val sent = mutableListOf<Any>()
    var onList: suspend (LabelKind) -> ApiResult<List<TravelLabel>> = { ApiResult.Ok(lists.getValue(it)) }
    var answer: suspend () -> ApiResult<Unit> = { ApiResult.Ok(Unit) }

    /** As the server does with a built-in interest: it says yes and changes nothing. */
    var ignoresNames = false

    override suspend fun labels(kind: LabelKind): ApiResult<List<TravelLabel>> = onList(kind)

    override suspend fun create(kind: LabelKind, text: LabelText): ApiResult<Unit> {
        sent += text
        return answered(kind) { it + TravelLabel("new", text.name, text.description, text.type) }
    }

    override suspend fun update(kind: LabelKind, label: TravelLabel): ApiResult<Unit> {
        sent += label
        return answered(kind) { list ->
            if (ignoresNames) list else list.map { if (it.id == label.id) label else it }
        }
    }

    override suspend fun delete(kind: LabelKind, id: String): ApiResult<Unit> {
        sent += "delete $id"
        return answered(kind) { list -> list.filterNot { it.id == id } }
    }

    private suspend fun answered(
        kind: LabelKind,
        change: (List<TravelLabel>) -> List<TravelLabel>,
    ): ApiResult<Unit> =
        answer().also { if (it is ApiResult.Ok) lists = lists + (kind to change(lists.getValue(kind))) }
}

private val LABELS = mapOf(LabelKind.Interest to listOf(JAZZ, MUSEUMS), LabelKind.Tag to listOf(SLOW, VEGAN))
