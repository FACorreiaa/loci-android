package com.fernandocorreia.loci.core.data.account

import com.connectrpc.Code
import com.connectrpc.ConnectException
import com.fernandocorreia.loci.core.data.FakeClient
import com.fernandocorreia.loci.core.domain.account.Entitlements
import com.fernandocorreia.proto.loci.entitlement.v1.entitlements
import java.time.Clock
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test

/** iOS: the store cases of `EntitlementsTests` that need neither the file cache nor a feature switch. */
@OptIn(ExperimentalCoroutinesApi::class)
class PlanRepositoryTest {
    private var now = Instant.parse("2026-12-25T12:00:00Z")
    private val clock =
        object : Clock() {
            override fun getZone(): ZoneId = ZoneOffset.UTC

            override fun withZone(zone: ZoneId): Clock = this

            override fun instant(): Instant = now
        }
    private val client = FakeClient()
    private val repository = ConnectPlanRepository(client, clock)

    init {
        client.replies["GetEntitlements"] = entitlements {
            plan = "free"
            listsUsed = 3
            listsLimit = 5
            placesSaved = 12
            placesLimit = -1
        }
    }

    @Test
    fun mapsEveryFieldItShows() = runTest {
        assertNull(repository.plan.value)
        repository.refreshIfStale()
        assertEquals(Entitlements("free", 3, 5, 12, -1), repository.plan.value)
    }

    @Test
    fun asksAtMostOnceInFiveMinutes() = runTest {
        repository.refreshIfStale()
        now = now.plusSeconds(299)
        repository.refreshIfStale()
        assertEquals(1, client.sent.size)
        now = now.plusSeconds(2)
        repository.refreshIfStale()
        assertEquals(2, client.sent.size)
    }

    @Test
    fun aFailureKeepsThePlanAndMayBeTriedAgainAtOnce() = runTest {
        repository.refreshIfStale()
        now = now.plusSeconds(301)
        client.replies["GetEntitlements"] = ConnectException(Code.UNAVAILABLE)
        repository.refreshIfStale()
        assertEquals("free", repository.plan.value?.plan)
        repository.refreshIfStale()
        assertEquals(3, client.sent.size)
    }

    @Test
    fun aSessionEndForgetsThePlanAndTheThrottle() = runTest {
        repository.refreshIfStale()
        repository.clean()
        assertNull(repository.plan.value)
        repository.refreshIfStale()
        assertEquals("free", repository.plan.value?.plan)
    }

    @Test
    fun leavingBeforeTheReplyDoesNotHoldUpTheNextVisit() = runTest {
        client.before = { awaitCancellation() }
        val visit = launch { repository.refreshIfStale() }
        runCurrent()
        visit.cancel()
        client.before = {}
        repository.refreshIfStale()
        assertEquals("free", repository.plan.value?.plan)
    }

    @Test
    fun aReplyThatComesAfterTheSessionEndedIsDropped() = runTest {
        val reply = CompletableDeferred<Unit>()
        client.before = { reply.await() }
        launch { repository.refreshIfStale() }
        runCurrent()
        repository.clean()
        reply.complete(Unit)
        runCurrent()
        assertNull(repository.plan.value)
    }
}
