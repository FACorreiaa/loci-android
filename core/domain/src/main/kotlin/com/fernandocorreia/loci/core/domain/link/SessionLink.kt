package com.fernandocorreia.loci.core.domain.link

import kotlinx.serialization.Serializable

/** The result screens a search lands on. [route] is the web's (`streaming-service.ts`, `getDomainRoute`). */
@Serializable
public enum class SearchDestination(public val route: String) {
    Itinerary("itinerary"),
    Hotels("hotels"),
    Restaurants("restaurants"),
    Activities("activities");

    public companion object {
        /** The server's domain, or a link's `domain`, to a screen. General and itinerary share a page, as on web. */
        public fun ofDomain(domain: String): SearchDestination =
            when (domain.lowercase()) {
                "accommodation",
                "hotels",
                "domain_type_accommodation" -> Hotels
                "dining",
                "restaurants",
                "domain_type_dining" -> Restaurants
                "activities",
                "domain_type_activities" -> Activities
                else -> Itinerary
            }

        internal fun ofRoute(route: String?): SearchDestination? = entries.firstOrNull { it.route == route }
    }
}

/** A search session to open: `/itinerary?sessionId=&cityName=&domain=` and its siblings. */
@Serializable
public data class SessionLink(
    val destination: SearchDestination,
    val sessionId: String,
    val cityName: String? = null,
    val domain: String? = null,
) {
    public val url: String
        get() =
            listOf(SESSION_ID to sessionId, CITY_NAME to cityName, DOMAIN to domain)
                .mapNotNull { (key, value) -> value?.let { "$key=${LinkUri.encode(it)}" } }
                .joinToString("&", prefix = "loci://${destination.route}?")

    /** The same link as a notification carries it. */
    public val data: Map<String, String>
        get() = buildMap {
            put(SESSION_ID, sessionId)
            cityName?.let { put(CITY_NAME, it) }
            put(DOMAIN, domain ?: destination.route)
        }

    public companion object {
        private const val SESSION_ID = "sessionId"
        private const val CITY_NAME = "cityName"
        private const val DOMAIN = "domain"

        /** Web pages with no page of their own here. Their sessions open like an itinerary. */
        private val ITINERARY_ROUTES = setOf("nearme", "chat")

        /** `loci://itinerary?sessionId=…` or `https://lociai.fyi/itinerary?sessionId=…`; null for anything else. */
        public fun parse(link: String): SessionLink? {
            val uri = LinkUri.parse(link)
            val destination = uri?.let(::destination)
            val sessionId = uri?.value(SESSION_ID)
            return if (destination == null || sessionId == null) null
            else SessionLink(destination, sessionId, uri.value(CITY_NAME), uri.value(DOMAIN))
        }

        /** From a notification's data. */
        public fun fromData(data: Map<String, String>): SessionLink? =
            data[SESSION_ID]
                ?.takeIf { it.isNotEmpty() }
                ?.let { id ->
                    val domain = data[DOMAIN]
                    val city = data[CITY_NAME]?.takeIf { it.isNotEmpty() }
                    SessionLink(SearchDestination.ofDomain(domain.orEmpty()), id, city, domain)
                }

        private fun destination(uri: LinkUri): SearchDestination? =
            when {
                uri.scheme == "loci" -> SearchDestination.ofRoute(uri.host)
                uri.scheme != "https" || uri.host !in LinkHosts.WEB -> null
                uri.segments.firstOrNull() in ITINERARY_ROUTES -> SearchDestination.Itinerary
                else -> SearchDestination.ofRoute(uri.segments.firstOrNull())
            }
    }
}

internal object LinkHosts {
    val WEB = setOf("lociai.fyi", "www.lociai.fyi", "lugarly.com", "www.lugarly.com")

    /** Share links are minted on the API's own hosts. */
    val API = setOf("api.lociai.fyi", "api.lugarly.com")
}
