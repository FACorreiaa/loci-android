package com.fernandocorreia.loci.core.domain.account

import java.time.ZoneId

public enum class Units(public val code: String) {
    Metric("metric"),
    Imperial("imperial"),
}

/** Where the person is at home: the zone of their trip days, and how distances and prices are written. */
public data class Region(val timeZone: String, val units: Units, val currency: String) {
    public companion object {
        public const val DEFAULT_CURRENCY: String = "EUR"

        /** The ones iOS and the web offer, in their order. */
        public val CURRENCIES: List<String> = listOf("EUR", "GBP", "USD", "CHF", "JPY", "CAD", "AUD", "BRL")

        /** What the server has, with its defaults for what was never set and [phoneZone] for the zone. */
        public fun of(timeZone: String, units: String, currency: String, phoneZone: ZoneId): Region =
            Region(
                timeZone = timeZone.ifEmpty { phoneZone.id },
                units = Units.entries.firstOrNull { it.code == units } ?: Units.Metric,
                currency = currency.ifEmpty { DEFAULT_CURRENCY },
            )
    }
}

public object TimeZones {
    /** Zones named after a place, plus UTC. The rest are old names and fixed offsets, which nobody lives in. */
    public val ALL: List<String> by lazy {
        ZoneId.getAvailableZoneIds()
            .filter { id -> id == "UTC" || ('/' in id && NOT_PLACES.none(id::startsWith)) }
            .sorted()
    }

    private val NOT_PLACES = listOf("Etc/", "SystemV/")

    /** "new york" finds `America/New_York`. */
    public fun matching(query: String): List<String> {
        val words = label(query.trim())
        return if (words.isEmpty()) ALL else ALL.filter { label(it).contains(words, ignoreCase = true) }
    }

    public fun label(id: String): String = id.replace('_', ' ')
}
