package com.fernandocorreia.loci.core.domain.planning

/** What the form offers, in the server's own words: the same lists as iOS and the web's `TravelProfiles.tsx`. */
public object TravelProfileOptions {
    public val ACCOMMODATION: List<String> = listOf("hotel", "hostel", "apartment", "guesthouse", "resort", "boutique")
    public val AMENITIES: List<String> =
        listOf(
            "wifi",
            "parking",
            "pool",
            "gym",
            "spa",
            "breakfast",
            "pet_friendly",
            "business_center",
            "concierge",
        )
    public val CUISINES: List<String> =
        listOf("italian", "asian", "mediterranean", "mexican", "indian", "french", "american", "local_specialty")
    public val SERVICE: List<String> =
        listOf("fine_dining", "casual", "fast_casual", "street_food", "buffet", "takeaway")
    public val CHAINS: List<String> = listOf("any", "local_only", "chains_ok", "chains_preferred")
    public val ACTIVITIES: List<String> =
        listOf(
            "museums",
            "nightlife",
            "shopping",
            "nature",
            "sports",
            "arts",
            "history",
            "food_tours",
            "adventure",
        )
    public val EFFORT: List<String> = listOf("low", "moderate", "high", "extreme")
    public val PLACE: List<String> = listOf("indoor", "outdoor", "mixed", "weather_dependent")
    public val PLANNING: List<String> = listOf("structured", "flexible", "spontaneous")
    public val TIMING: List<String> = listOf("strict_schedule", "loose_schedule", "completely_flexible")
    public val SEASONS: List<String> = listOf("spring", "summer", "fall", "winter")

    public val RADIUS_KM: Span = Span(from = 1.0, to = 100.0)
    public val STARS: Span = Span(from = 1.0, to = 5.0)
    public val NIGHTLY_PRICE: Span = Span(from = 0.0, to = 5000.0)
    public val MEAL_PRICE: Span = Span(from = 0.0, to = 1000.0)
    public const val MAX_BUDGET: Int = 5
    public const val MAX_NAME: Int = 200

    /** `local_specialty` as "Local specialty". The options are the server's, so their names are too. */
    public fun label(option: String): String = option.replace('_', ' ').replaceFirstChar { it.uppercaseChar() }
}
