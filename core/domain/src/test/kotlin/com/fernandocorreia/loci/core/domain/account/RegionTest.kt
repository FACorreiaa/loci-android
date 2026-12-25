package com.fernandocorreia.loci.core.domain.account

import java.time.ZoneId
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class RegionTest {
    private val lisbon = ZoneId.of("Europe/Lisbon")

    @Test
    fun whatWasNeverSetIsThePhonesZoneMetricAndEuros() {
        assertEquals(Region("Europe/Lisbon", Units.Metric, "EUR"), Region.of("", "", "", lisbon))
        val set = Region.of("America/New_York", "imperial", "USD", lisbon)
        assertEquals(Region("America/New_York", Units.Imperial, "USD"), set)
    }

    @Test
    fun keepsAZoneAndACurrencyWeDoNotOffer() {
        val region = Region.of("Europe/Atlantis", "metric", "SEK", lisbon)
        assertEquals("Europe/Atlantis" to "SEK", region.timeZone to region.currency)
    }

    @Test
    fun findsAZoneByItsCity() {
        assertEquals(listOf("America/New_York"), TimeZones.matching(" new york "))
        assertEquals(TimeZones.ALL, TimeZones.matching(""))
        assertEquals(emptyList<String>(), TimeZones.matching("atlantis"))
    }

    @Test
    fun listsPlacesAndTheServerTakesEachOne() {
        assertTrue("UTC" in TimeZones.ALL && "Europe/Lisbon" in TimeZones.ALL)
        assertTrue(TimeZones.ALL.none { it.startsWith("Etc/") || it == "EST5EDT" })
        val accepted = Regex("^[A-Za-z][A-Za-z0-9+_-]*(/[A-Za-z0-9+_-]+)*$")
        assertEquals(emptyList<String>(), TimeZones.ALL.filterNot { accepted.matches(it) && it.length in 3..64 })
    }
}
