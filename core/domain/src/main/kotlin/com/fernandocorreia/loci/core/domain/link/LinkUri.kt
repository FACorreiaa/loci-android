package com.fernandocorreia.loci.core.domain.link

import java.net.URLDecoder
import java.net.URLEncoder

/** A link in parts. Not `java.net.URI`, which refuses a space that iOS and Android both let through. */
internal class LinkUri private constructor(val scheme: String, val host: String, path: String, query: String) {
    val segments: List<String> = path.split('/').filter { it.isNotEmpty() }.map(::decode)
    private val query: List<Pair<String, String>> =
        query.split('&').map { decode(it.substringBefore('=')) to decode(it.substringAfter('=', "")) }

    /** The first value of [name]; null when it is missing or empty. */
    fun value(name: String): String? = query.firstOrNull { it.first == name }?.second?.takeIf { it.isNotEmpty() }

    companion object {
        private val SHAPE = Regex("""([^:/?#]+)://([^/?#]*)([^?#]*)(?:\?([^#]*))?(?:#.*)?""")

        fun parse(link: String): LinkUri? {
            val parts = SHAPE.matchEntire(link)?.groupValues ?: return null
            val host = parts[2].substringAfterLast('@').substringBefore(':').lowercase()
            return LinkUri(parts[1].lowercase(), host, path = parts[3], query = parts[4]).takeIf { host.isNotEmpty() }
        }

        fun encode(text: String): String = URLEncoder.encode(text, "UTF-8").replace("+", "%20")

        /** A plus stays a plus, as on iOS. A broken escape is kept as it was written. */
        private fun decode(text: String): String =
            try {
                URLDecoder.decode(text.replace("+", "%2B"), "UTF-8")
            } catch (expected: IllegalArgumentException) {
                text
            }
    }
}
