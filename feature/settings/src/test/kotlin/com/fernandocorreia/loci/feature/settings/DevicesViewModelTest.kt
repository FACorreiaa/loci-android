package com.fernandocorreia.loci.feature.settings

import com.fernandocorreia.loci.core.designsystem.R as DesignR
import com.fernandocorreia.loci.core.designsystem.text.Message
import com.fernandocorreia.loci.core.designsystem.text.UiText
import com.fernandocorreia.loci.core.domain.ApiError.Kind
import com.fernandocorreia.proto.loci.auth.deviceSession
import com.google.protobuf.timestamp
import java.time.Clock
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.setMain
import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DevicesViewModelTest {
    private val here = deviceSession {
        id = "here"
        userAgent = "Lugarly/0.1.0 (Android 16; Pixel 9)"
        createdAt = timestamp { seconds = Instant.parse("2026-12-24T23:30:00Z").epochSecond }
        current = true
    }
    private val other = deviceSession { id = "other" }
    private val devices = FakeDevices(listOf(here, other))
    private val clock = Clock.fixed(Instant.EPOCH, ZoneId.of("Europe/Madrid"))
    private val viewModel by lazy { DevicesViewModel(devices, clock) }
    private val state
        get() = viewModel.state.value

    @BeforeEach fun setMain() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @AfterEach fun resetMain() = Dispatchers.resetMain()

    @Test
    fun namesEachDeviceAndDatesItWhereThePhoneIs() {
        val expected =
            listOf(
                DeviceRow("here", "Lugarly on Pixel 9", LocalDate.of(2026, 12, 25), isCurrent = true),
                DeviceRow("other", name = null, since = null, isCurrent = false),
            )
        assertEquals(expected, state.rows)
        assertTrue(state.canEnd)
    }

    @Test
    fun endingOneReadsTheListAgain() {
        viewModel.end("other")
        assertEquals(listOf("other"), devices.sent)
        assertEquals(listOf("here"), state.rows?.map { it.id })
        assertFalse(state.isBusy)
    }

    @Test
    fun aRefusalKeepsTheList() {
        devices.onEnd = { refused(Kind.Offline) }
        viewModel.endOthers()
        assertEquals(Message(UiText.Resource(DesignR.string.error_offline), isError = true), state.message)
        assertEquals(2, state.rows?.size)
    }

    /** Ending this phone by mistake would sign the person out. */
    @Test
    fun noneCanBeEndedWhenTheServerDoesNotKnowWhichIsThisPhone() {
        devices.list = listOf(other, deviceSession { id = "another" })
        assertEquals(2, state.rows?.size)
        assertFalse(state.canEnd)
    }

    @Test
    fun aListThatDidNotLoadSaysWhy() {
        devices.onList = { refused(Kind.Other) }
        assertNull(state.rows)
        assertEquals(UiText.Resource(R.string.devices_load_failed), state.problem)
    }
}
