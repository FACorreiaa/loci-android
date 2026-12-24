package com.fernandocorreia.loci.core.domain

import java.time.Instant
import java.util.Base64
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import org.junit.jupiter.params.ParameterizedTest
import org.junit.jupiter.params.provider.ValueSource

class JwtInspectorTest {
    @Test
    fun readsExpiryAndUser() {
        val token = jwt("""{"exp":1800000000,"userId":"u1","sub":"other"}""")
        assertEquals(Instant.ofEpochSecond(1_800_000_000), JwtInspector.expiresAt(token))
        assertEquals("u1", JwtInspector.userId(token))
    }

    @Test
    fun fallsBackToSub() {
        assertEquals("u2", JwtInspector.userId(jwt("""{"sub":"u2"}""")))
    }

    @ParameterizedTest
    @ValueSource(strings = ["", "one", "a.!!.c", "a.bm90IGpzb24.c", "a.W10.c"])
    fun nonsenseSaysNothing(token: String) {
        assertNull(JwtInspector.expiresAt(token))
        assertNull(JwtInspector.userId(token))
    }

    @Test
    fun missingOrImpossibleExpiryIsNull() {
        assertNull(JwtInspector.expiresAt(jwt("{}")))
        assertNull(JwtInspector.expiresAt(jwt("""{"exp":null}""")))
        assertNull(JwtInspector.expiresAt(jwt("""{"exp":1e300}""")))
    }

    private fun jwt(payload: String): String =
        "e30." + Base64.getUrlEncoder().withoutPadding().encodeToString(payload.toByteArray()) + "."
}
