package com.fernandocorreia.loci.di

import java.time.Clock
import java.time.Instant
import java.time.ZoneId

/** The phone's time, in the zone the phone is in now: a traveller lands in another one while the app stays open. */
internal object DeviceClock : Clock() {
    override fun getZone(): ZoneId = ZoneId.systemDefault()

    override fun withZone(zone: ZoneId): Clock = Clock.system(zone)

    override fun instant(): Instant = Instant.now()
}
