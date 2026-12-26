package com.fernandocorreia.loci.core.domain.planning

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test

class TravelProfileDraftTest {
    @Test
    fun numbersTheFormCannotShowAreBroughtInside() {
        val draft =
            TravelProfileDraft(
                    search = SearchChoices(radiusKm = 250.0, budget = 9),
                    hotels = HotelChoices(stars = Span(7.0, 0.0), nightlyPrice = Span(300.0, 100.0)),
                    dining = DiningChoices(price = Span(Double.NaN, Double.POSITIVE_INFINITY)),
                )
                .withinBounds()
        assertEquals(100.0, draft.search.radiusKm)
        assertEquals(5, draft.search.budget)
        assertEquals(Span(1.0, 5.0), draft.hotels.stars)
        assertEquals(Span(100.0, 300.0), draft.hotels.nightlyPrice)
        assertEquals(TravelProfileOptions.MEAL_PRICE, draft.dining.price)
    }

    @Test
    fun whatWasNeverSetGetsTheDefault() {
        val draft = TravelProfileDraft(search = SearchChoices(radiusKm = 0.0, budget = 0)).withinBounds()
        assertEquals(TravelProfileDraft(), draft)
        val broken = TravelProfileDraft(search = SearchChoices(radiusKm = Double.NaN)).withinBounds()
        assertEquals(TravelProfileDraft(), broken)
    }

    @Test
    fun optionsAreNamedAfterTheServersWords() {
        assertEquals("Local specialty", TravelProfileOptions.label("local_specialty"))
        assertEquals("Any", TravelProfileOptions.label("any"))
        assertEquals("", TravelProfileOptions.label(""))
    }
}
