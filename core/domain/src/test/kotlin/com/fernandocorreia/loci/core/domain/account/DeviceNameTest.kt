package com.fernandocorreia.loci.core.domain.account

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

class DeviceNameTest {
    @Test
    fun namesBrowsersByTheirMostSpecificMark() {
        val mac = "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko)"
        assertEquals("Chrome on macOS", DeviceName.of("$mac Chrome/153.0.0.0 Safari/537.36"))
        assertEquals("Edge on macOS", DeviceName.of("$mac Chrome/153.0.0.0 Safari/537.36 Edg/153.0.0.0"))
        val phone = "Mozilla/5.0 (iPhone; CPU iPhone OS 27_0 like Mac OS X) AppleWebKit/605.1.15 (KHTML, like Gecko)"
        assertEquals("Safari on iPhone", DeviceName.of("$phone Version/27.0 Mobile/15E148 Safari/604.1"))
    }

    @Test
    fun namesThisAppByThePhone() {
        assertEquals("Lugarly on Pixel 9", DeviceName.of("Lugarly/0.1.0 (Android 16; Pixel 9)"))
        assertEquals("Lugarly on SM-S921B (EU)", DeviceName.of("Lugarly/1.0 (Android 17; SM-S921B (EU))"))
    }

    @Test
    fun neverGuesses() {
        assertNull(DeviceName.of("  "))
        assertEquals("curl/8.9", DeviceName.of("curl/8.9"))
        assertEquals("x".repeat(40) + "…", DeviceName.of("x".repeat(60)))
    }
}
