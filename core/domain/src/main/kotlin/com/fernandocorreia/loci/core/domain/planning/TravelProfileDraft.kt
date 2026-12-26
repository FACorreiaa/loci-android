package com.fernandocorreia.loci.core.domain.planning

public enum class DayTime {
    Any,
    Daytime,
    Evening,
}

public enum class Pace {
    Any,
    Relaxed,
    Moderate,
    Fast,
}

public enum class Transport {
    Any,
    Walking,
    Public,
    Car,
}

/**
 * The form of a travel profile. A new one starts with the web's defaults, so the server gets the same from every
 * client. What the server has beyond this stays with the stored profile and goes back unchanged.
 */
public data class TravelProfileDraft(
    val name: String = "",
    val isDefault: Boolean = false,
    val search: SearchChoices = SearchChoices(),
    val hotels: HotelChoices = HotelChoices(),
    val dining: DiningChoices = DiningChoices(),
    val activities: ActivityChoices = ActivityChoices(),
    val planning: PlanningChoices = PlanningChoices(),
    val access: AccessDraft = AccessDraft(),
) {
    /** Every number inside what the form can show. The server may hold others. */
    public fun withinBounds(): TravelProfileDraft {
        val radius = TravelProfileOptions.RADIUS_KM
        return copy(
            search =
                search.copy(
                    radiusKm = if (search.radiusKm > 0) radius.clamp(search.radiusKm) else SearchChoices().radiusKm,
                    budget =
                        if (search.budget > 0) minOf(search.budget, TravelProfileOptions.MAX_BUDGET)
                        else SearchChoices().budget,
                ),
            hotels =
                hotels.copy(
                    stars = hotels.stars.within(TravelProfileOptions.STARS),
                    nightlyPrice = hotels.nightlyPrice.within(TravelProfileOptions.NIGHTLY_PRICE),
                ),
            dining = dining.copy(price = dining.price.within(TravelProfileOptions.MEAL_PRICE)),
        )
    }

    private fun Span.clamp(value: Double) = value.coerceIn(from, to)
}

public data class SearchChoices(
    val radiusKm: Double = 5.0,
    val budget: Int = 2,
    val dayTime: DayTime = DayTime.Any,
    val pace: Pace = Pace.Moderate,
    val transport: Transport = Transport.Any,
    val accessible: Boolean = false,
    val outdoorSeating: Boolean = false,
    val dogFriendly: Boolean = false,
    val tagIds: Set<String> = emptySet(),
    val interestIds: Set<String> = emptySet(),
)

public data class HotelChoices(
    val types: Set<String> = emptySet(),
    val stars: Span = TravelProfileOptions.STARS,
    val nightlyPrice: Span = Span(from = 0.0, to = 500.0),
    val amenities: Set<String> = emptySet(),
)

public data class DiningChoices(
    val cuisines: Set<String> = emptySet(),
    val service: Set<String> = emptySet(),
    val price: Span = Span(from = 0.0, to = 200.0),
    val chains: String = "any",
    val michelin: Boolean = false,
    val localTips: Boolean = true,
    val organic: Boolean = false,
)

public data class ActivityChoices(
    val categories: Set<String> = emptySet(),
    val effort: String = "moderate",
    val place: String = "mixed",
    val educational: Boolean = false,
    val photography: Boolean = false,
    val avoidsCrowds: Boolean = false,
)

public data class PlanningChoices(
    val style: String = "flexible",
    val timing: String = "loose_schedule",
    val seasons: Set<String> = setOf("spring", "summer"),
    val avoidsPeakSeason: Boolean = false,
)
