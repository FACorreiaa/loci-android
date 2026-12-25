package com.fernandocorreia.loci.di

import java.time.ZoneId
import java.util.TimeZone
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class DeviceClockTest {
    private val before = TimeZone.getDefault()

    @AfterEach fun restore() = TimeZone.setDefault(before)

    @Test
    fun followsThePhoneToAnotherZone() {
        TimeZone.setDefault(TimeZone.getTimeZone("Europe/Lisbon"))
        assertEquals(ZoneId.of("Europe/Lisbon"), DeviceClock.zone)
        TimeZone.setDefault(TimeZone.getTimeZone("Asia/Tokyo"))
        assertEquals(ZoneId.of("Asia/Tokyo"), DeviceClock.zone)
    }
}
