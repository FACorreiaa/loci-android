package com.fernandocorreia.loci.core.domain.planning

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/**
 * From iOS's `AccessibilityProfileTests`, its first suite. What reaches the message is in
 * `TravelProfileRepositoryTest`.
 */
class AccessDraftTest {
    private val wheelchair =
        AccessNeeds(Mobility.ManualWheelchair, walkPerStop = 10, needs = setOf(AccessNeed.StepFree))
    private val stored = AccessDraft.of(wheelchair)

    @Test
    fun anUntouchedFormSendsNoNeeds() {
        assertFalse(AccessDraft().canEdit, "locked until the person agrees")
        assertEquals(AccessChange.None, AccessDraft().change)
        assertEquals(AccessDraft(), AccessDraft.of(null))
    }

    @Test
    fun needsWithoutConsentAreNeverSent() {
        val typed = AccessDraft(AccessNeeds(Mobility.PowerWheelchair))
        assertEquals(AccessChange.None, typed.change)
    }

    @Test
    fun needsWithConsentAreSentTrimmed() {
        val typed = AccessNeeds(Mobility.ManualWheelchair, notes = "  Transfers need a firm seat  ")
        val sent = typed.copy(notes = "Transfers need a firm seat")
        assertEquals(AccessChange.Save(sent, withConsent = true), AccessDraft(typed, hasConsent = true).change)
    }

    @Test
    fun consentAloneSendsNothing() {
        assertEquals(AccessChange.None, AccessDraft(hasConsent = true).change)
    }

    @Test
    fun storedNeedsOpenUnlockedAndAreNotSentAgain() {
        assertTrue(stored.canEdit)
        assertEquals(wheelchair, stored.needs)
        assertEquals(AccessChange.None, stored.change)
    }

    @Test
    fun anEditKeepsTheStoredConsent() {
        val edited = wheelchair.copy(needs = wheelchair.needs + AccessNeed.AccessibleToilet)
        assertEquals(AccessChange.Save(edited, withConsent = false), stored.copy(needs = edited).change)
    }

    @Test
    fun aDeleteClearsAndLocks() {
        val deleted = stored.delete()
        assertFalse(deleted.canEdit)
        assertEquals(AccessNeeds(), deleted.needs)
        assertEquals(AccessChange.Delete, deleted.change)
        assertEquals(AccessChange.Delete, deleted.copy(hasConsent = true).change, "agreed again, nothing entered")
    }

    @Test
    fun emptyingStoredNeedsDeletesThem() {
        assertEquals(AccessChange.Delete, stored.copy(needs = AccessNeeds()).change)
        assertEquals(AccessChange.Delete, stored.copy(needs = AccessNeeds(notes = "   ")).change)
    }

    @Test
    fun agreeingAgainAfterADeleteSendsTheNewNeeds() {
        val blind = AccessNeeds(needs = setOf(AccessNeed.Blind))
        val again = stored.delete().copy(needs = blind, hasConsent = true)
        assertTrue(again.canEdit)
        assertEquals(AccessChange.Save(blind, withConsent = true), again.change)
    }

    @Test
    fun deletingWhatWasNeverStoredTellsTheServerNothing() {
        val typed = AccessDraft(AccessNeeds(needs = setOf(AccessNeed.Blind)), hasConsent = true)
        assertEquals(AccessDraft(), typed.delete())
        assertEquals(AccessChange.None, typed.delete().change)
    }

    @Test
    fun whatCountsAsANeedIsWhatTheServerCounts() {
        assertFalse(AccessNeeds().isActive)
        assertFalse(AccessNeeds(notes = "   ").isActive)
        val stroller = AccessNeeds(needs = setOf(AccessNeed.Stroller))
        assertTrue(stroller.isActive && stroller.isStepFree)
        assertTrue(AccessNeeds(Mobility.Scooter).isStepFree)
        assertFalse(AccessNeeds(Mobility.WalkingAid).isStepFree)
        assertEquals(AccessNeeds.MAX_NOTES, AccessNeeds(notes = "a".repeat(600)).cleaned.notes.length)
    }
}
