package com.fernandocorreia.loci.core.domain

import java.time.DateTimeException
import java.time.Instant
import java.util.Base64
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull

/** Reads an access token's claims without checking its signature: only the server can do that. */
public object JwtInspector {
    /** Null when the token does not say. */
    public fun expiresAt(token: String): Instant? =
        try {
            claim(token, "exp")?.doubleOrNull?.let { Instant.ofEpochSecond(it.toLong()) }
        } catch (expected: DateTimeException) {
            null
        }

    public fun userId(token: String): String? =
        claim(token, "userId")?.contentOrNull ?: claim(token, "sub")?.contentOrNull

    private fun claim(token: String, name: String): JsonPrimitive? = payload(token)?.get(name) as? JsonPrimitive

    private fun payload(token: String): JsonObject? =
        try {
            token.split(".").getOrNull(1)?.let {
                Json.parseToJsonElement(Base64.getUrlDecoder().decode(it).decodeToString()) as? JsonObject
            }
        } catch (expected: IllegalArgumentException) {
            // Not base64, or not JSON: SerializationException is one of these.
            null
        }
}
