package com.fernandocorreia.loci.core.domain.account

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

/** iOS: the rules in `EntitlementsTests`. Its store is `PlanRepositoryTest`, its wording `HubScreenTest`. */
class EntitlementsTest {
    private fun plan(plan: String, lists: Pair<Int, Int> = 3 to 5, places: Pair<Int, Int> = 12 to 50) =
        Entitlements(plan, lists.first, lists.second, places.first, places.second)

    @Test
    fun unknownPlanIsFree() {
        assertFalse(plan("").isPro)
        assertFalse(plan("free").isPro)
        assertFalse(plan("enterprise").isPro)
        assertTrue(plan("premium_annual").isPro)
        assertTrue(plan("Pro").isPro)
    }

    @Test
    fun remainingIsNullWhenUnlimited() {
        val pro = plan("pro", lists = 7 to -1, places = 80 to -1)
        assertNull(pro.listsRemaining)
        assertNull(pro.placesRemaining)
        val free = plan("free", places = 60 to 50)
        assertEquals(2, free.listsRemaining)
        assertEquals(0, free.placesRemaining, "over the limit never goes negative")
    }
}
