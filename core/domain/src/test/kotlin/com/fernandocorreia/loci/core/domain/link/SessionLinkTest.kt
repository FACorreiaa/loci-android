package com.fernandocorreia.loci.core.domain.link

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.CsvSource
import org.junit.jupiter.params.provider.EnumSource
import org.junit.jupiter.params.provider.ValueSource

/** iOS: `SessionLinkTests`. */
class SessionLinkTest {
    @Test
    fun parsesItineraryDeepLink() {
        assertEquals(
            SessionLink(SearchDestination.Itinerary, "abc", "Lisbon", "itinerary"),
            SessionLink.parse("loci://itinerary?sessionId=abc&cityName=Lisbon&domain=itinerary"),
        )
    }

    @ParameterizedTest
    @EnumSource
    fun parsesEveryWebResultRoute(destination: SearchDestination) {
        assertEquals(SessionLink(destination, "s1"), SessionLink.parse("loci://${destination.route}?sessionId=s1"))
    }

    @ParameterizedTest
    @ValueSource(
        strings =
            [
                "loci://oauth2redirect/google?code=x",
                "loci://itinerary?cityName=Lisbon",
                "loci://itinerary?sessionId=",
                "https://example.com/itinerary?sessionId=abc",
                "https://lociai.fyi/pricing",
                "https://lociai.fyi/itinerary",
                "https://lociai.fyi/chat",
                "http://lociai.fyi/itinerary?sessionId=abc",
            ]
    )
    fun ignoresOAuthRedirectAndIncompleteLinks(link: String) {
        assertNull(SessionLink.parse(link))
    }

    @Test
    fun parsesUniversalLinks() {
        assertEquals(
            SessionLink(SearchDestination.Hotels, "abc", "Rome", "hotels"),
            SessionLink.parse("https://lociai.fyi/hotels?sessionId=abc&cityName=Rome&domain=hotels"),
        )
        assertEquals(
            SessionLink(SearchDestination.Itinerary, "abc"),
            SessionLink.parse("https://www.lociai.fyi/itinerary?sessionId=abc"),
        )
        assertEquals(
            SessionLink(SearchDestination.Itinerary, "n1", "nearme"),
            SessionLink.parse("https://lociai.fyi/nearme?sessionId=n1&cityName=nearme"),
        )
        assertEquals(
            SessionLink(SearchDestination.Itinerary, "c1", domain = "chat"),
            SessionLink.parse("https://lociai.fyi/chat?sessionId=c1&cityName=&domain=chat"),
        )
    }

    @Test
    fun roundTripsThroughUrlAndNotificationData() {
        val link = SessionLink(SearchDestination.Hotels, "s 1", "São Paulo", "accommodation")
        assertEquals(link, SessionLink.parse(link.url))
        assertEquals(link, SessionLink.fromData(link.data))
        val odd = link.copy(sessionId = "a+b&c=d%", cityName = "Saint-Rémy #1")
        assertEquals(odd, SessionLink.parse(odd.url))
    }

    @Test
    fun aNotificationWithoutASessionOpensNothing() {
        assertNull(SessionLink.fromData(mapOf("cityName" to "Lisbon")))
        assertNull(SessionLink.fromData(mapOf("sessionId" to "")))
    }

    @ParameterizedTest
    @CsvSource(
        "general, Itinerary",
        "itinerary, Itinerary",
        "accommodation, Hotels",
        "dining, Restaurants",
        "activities, Activities",
        "transport, Itinerary",
        "DOMAIN_TYPE_DINING, Restaurants",
    )
    fun mapsServerDomainsLikeWeb(domain: String, destination: SearchDestination) {
        assertEquals(destination, SearchDestination.ofDomain(domain))
    }
}
