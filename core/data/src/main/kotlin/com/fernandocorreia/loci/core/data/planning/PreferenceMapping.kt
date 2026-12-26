package com.fernandocorreia.loci.core.data.planning

import com.fernandocorreia.loci.core.domain.planning.ActivityChoices
import com.fernandocorreia.loci.core.domain.planning.DiningChoices
import com.fernandocorreia.loci.core.domain.planning.HotelChoices
import com.fernandocorreia.loci.core.domain.planning.PlanningChoices
import com.fernandocorreia.loci.core.domain.planning.Span
import com.fernandocorreia.loci.core.domain.planning.TravelProfileOptions
import com.fernandocorreia.proto.loci.common.RangeFilter
import com.fernandocorreia.proto.loci.common.rangeFilter
import com.fernandocorreia.proto.loci.profile.AccommodationPreferences
import com.fernandocorreia.proto.loci.profile.ActivityPreferences
import com.fernandocorreia.proto.loci.profile.DiningPreferences
import com.fernandocorreia.proto.loci.profile.ItineraryPreferences
import com.fernandocorreia.proto.loci.profile.copy

internal fun AccommodationPreferences.toChoices(): HotelChoices {
    val new = HotelChoices()
    return HotelChoices(
        types = accommodationTypeList.toSet(),
        stars = starRating.toSpan(new.stars),
        nightlyPrice = priceRangePerNight.toSpan(new.nightlyPrice),
        amenities = amenitiesList.toSet(),
    )
}

/** On top of [stored]: what the form does not show stays, and what was never set gets the web's default. */
internal fun HotelChoices.onto(stored: AccommodationPreferences): AccommodationPreferences {
    val choices = this
    return stored.copy {
        accommodationType.clear()
        accommodationType += choices.types.sorted()
        starRating = choices.stars.toProto()
        priceRangePerNight = choices.nightlyPrice.toProto()
        amenities.clear()
        amenities += choices.amenities.sorted()
        chainPreference = chainPreference.ifBlank { "any" }
        bookingFlexibility = bookingFlexibility.ifBlank { "any" }
    }
}

internal fun DiningPreferences.toChoices(): DiningChoices {
    val new = DiningChoices()
    return DiningChoices(
        cuisines = cuisineTypesList.toSet(),
        service = serviceStyleList.toSet(),
        price = priceRangePerPerson.toSpan(new.price),
        chains = chainVsLocal.ifBlank { new.chains },
        michelin = michelinRated,
        localTips = localRecommendations,
        organic = organicPreference,
    )
}

internal fun DiningChoices.onto(stored: DiningPreferences): DiningPreferences {
    val choices = this
    return stored.copy {
        cuisineTypes.clear()
        cuisineTypes += choices.cuisines.sorted()
        serviceStyle.clear()
        serviceStyle += choices.service.sorted()
        priceRangePerPerson = choices.price.toProto()
        chainVsLocal = choices.chains
        michelinRated = choices.michelin
        localRecommendations = choices.localTips
        organicPreference = choices.organic
    }
}

internal fun ActivityPreferences.toChoices(): ActivityChoices {
    val new = ActivityChoices()
    return ActivityChoices(
        categories = activityCategoriesList.toSet(),
        effort = physicalActivityLevel.ifBlank { new.effort },
        place = indoorOutdoorPreference.ifBlank { new.place },
        educational = educationalPreference,
        photography = photographyOpportunities,
        avoidsCrowds = avoidCrowds,
    )
}

internal fun ActivityChoices.onto(stored: ActivityPreferences): ActivityPreferences {
    val choices = this
    return stored.copy {
        activityCategories.clear()
        activityCategories += choices.categories.sorted()
        physicalActivityLevel = choices.effort
        indoorOutdoorPreference = choices.place
        culturalImmersionLevel = culturalImmersionLevel.ifBlank { "moderate" }
        mustSeeVsHiddenGems = mustSeeVsHiddenGems.ifBlank { "mixed" }
        if (stored.seasonSpecificActivitiesList.isEmpty()) seasonSpecificActivities += "year_round"
        educationalPreference = choices.educational
        photographyOpportunities = choices.photography
        avoidCrowds = choices.avoidsCrowds
    }
}

internal fun ItineraryPreferences.toChoices(): PlanningChoices {
    val new = PlanningChoices()
    return PlanningChoices(
        style = planningStyle.ifBlank { new.style },
        timing = timeFlexibility.ifBlank { new.timing },
        seasons = preferredSeasonsList.toSet(),
        avoidsPeakSeason = avoidPeakSeason,
    )
}

internal fun PlanningChoices.onto(stored: ItineraryPreferences): ItineraryPreferences {
    val choices = this
    return stored.copy {
        planningStyle = choices.style
        timeFlexibility = choices.timing
        preferredSeasons.clear()
        preferredSeasons += TravelProfileOptions.SEASONS.filter { it in choices.seasons }
        avoidPeakSeason = choices.avoidsPeakSeason
        preferredPace = preferredPace.ifBlank { "moderate" }
        morningVsEvening = morningVsEvening.ifBlank { "flexible" }
        weekendVsWeekday = weekendVsWeekday.ifBlank { "any" }
        adventureVsRelaxation = adventureVsRelaxation.ifBlank { "balanced" }
        spontaneousVsPlanned = spontaneousVsPlanned.ifBlank { "semi_planned" }
    }
}

private fun RangeFilter.toSpan(unset: Span) =
    Span(from = if (hasMin()) min else unset.from, to = if (hasMax()) max else unset.to)

private fun Span.toProto(): RangeFilter {
    val span = this
    return rangeFilter {
        min = span.from
        max = span.to
    }
}
