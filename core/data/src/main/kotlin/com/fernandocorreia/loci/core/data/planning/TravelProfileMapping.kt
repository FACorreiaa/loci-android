package com.fernandocorreia.loci.core.data.planning

import com.fernandocorreia.loci.core.domain.planning.AccessChange
import com.fernandocorreia.loci.core.domain.planning.AccessDraft
import com.fernandocorreia.loci.core.domain.planning.ActivityChoices
import com.fernandocorreia.loci.core.domain.planning.DayTime
import com.fernandocorreia.loci.core.domain.planning.DiningChoices
import com.fernandocorreia.loci.core.domain.planning.HotelChoices
import com.fernandocorreia.loci.core.domain.planning.Pace
import com.fernandocorreia.loci.core.domain.planning.PlanningChoices
import com.fernandocorreia.loci.core.domain.planning.SearchChoices
import com.fernandocorreia.loci.core.domain.planning.Transport
import com.fernandocorreia.loci.core.domain.planning.TravelProfileDraft
import com.fernandocorreia.proto.loci.profile.AccommodationPreferences
import com.fernandocorreia.proto.loci.profile.ActivityPreferences
import com.fernandocorreia.proto.loci.profile.CreateUserPreferenceProfileRequest
import com.fernandocorreia.proto.loci.profile.DayPreference
import com.fernandocorreia.proto.loci.profile.DiningPreferences
import com.fernandocorreia.proto.loci.profile.ItineraryPreferences
import com.fernandocorreia.proto.loci.profile.SearchPace
import com.fernandocorreia.proto.loci.profile.TransportPreference
import com.fernandocorreia.proto.loci.profile.UpdateUserPreferenceProfileRequest
import com.fernandocorreia.proto.loci.profile.UserPreferenceProfile
import com.fernandocorreia.proto.loci.profile.createUserPreferenceProfileRequest
import com.fernandocorreia.proto.loci.profile.updateUserPreferenceProfileRequest

/** What iOS and the web call a profile without a name. */
private const val UNNAMED = "New Profile"

internal fun UserPreferenceProfile.toDraft(): TravelProfileDraft =
    TravelProfileDraft(
            name = profileName,
            isDefault = isDefault,
            search = toSearch(),
            hotels = if (hasAccommodationPreferences()) accommodationPreferences.toChoices() else HotelChoices(),
            dining = if (hasDiningPreferences()) diningPreferences.toChoices() else DiningChoices(),
            activities = if (hasActivityPreferences()) activityPreferences.toChoices() else ActivityChoices(),
            planning = if (hasItineraryPreferences()) itineraryPreferences.toChoices() else PlanningChoices(),
            // Needs without a time of consent are none we may show or keep.
            access =
                AccessDraft.of(
                    if (hasAccessibilityNeeds() && accessibilityNeeds.hasConsentAt()) accessibilityNeeds.toNeeds()
                    else null
                ),
        )
        .withinBounds()

internal fun TravelProfileDraft.toCreateRequest(): CreateUserPreferenceProfileRequest {
    val draft = this
    val access = draft.access.change
    return createUserPreferenceProfileRequest {
        profileName = draft.name.trim().ifEmpty { UNNAMED }
        isDefault = draft.isDefault
        searchRadiusKm = draft.search.radiusKm
        budgetLevel = draft.search.budget
        preferredTime = draft.search.dayTime.toProto()
        preferredPace = draft.search.pace.toProto()
        preferredTransport = draft.search.transport.toProto()
        preferAccessiblePois = draft.search.accessible
        preferOutdoorSeating = draft.search.outdoorSeating
        preferDogFriendly = draft.search.dogFriendly
        tagIds += draft.search.tagIds.sorted()
        interestIds += draft.search.interestIds.sorted()
        accommodationPreferences = draft.hotels.onto(AccommodationPreferences.getDefaultInstance())
        diningPreferences = draft.dining.onto(DiningPreferences.getDefaultInstance())
        activityPreferences = draft.activities.onto(ActivityPreferences.getDefaultInstance())
        itineraryPreferences = draft.planning.onto(ItineraryPreferences.getDefaultInstance())
        if (access is AccessChange.Save) {
            accessibilityNeeds = access.needs.toProto()
            accessibilityConsentGiven = access.withConsent
        }
    }
}

/** Every list goes out in full, because the server replaces them all. The default is left out: see the repository. */
internal fun TravelProfileDraft.toUpdateRequest(stored: UserPreferenceProfile): UpdateUserPreferenceProfileRequest {
    val draft = this
    val name = draft.name.trim()
    return updateUserPreferenceProfileRequest {
        profileId = stored.id
        if (name.isNotEmpty()) profileName = name
        searchRadiusKm = draft.search.radiusKm
        budgetLevel = draft.search.budget
        preferredTime = draft.search.dayTime.toProto()
        preferredPace = draft.search.pace.toProto()
        preferredTransport = draft.search.transport.toProto()
        preferAccessiblePois = draft.search.accessible
        preferOutdoorSeating = draft.search.outdoorSeating
        preferDogFriendly = draft.search.dogFriendly
        preferredVibes += stored.preferredVibesList
        dietaryNeeds += stored.dietaryNeedsList
        tagIds += draft.search.tagIds.sorted()
        interestIds += draft.search.interestIds.sorted()
        accommodationPreferences = draft.hotels.onto(stored.accommodationPreferences)
        diningPreferences = draft.dining.onto(stored.diningPreferences)
        activityPreferences = draft.activities.onto(stored.activityPreferences)
        itineraryPreferences = draft.planning.onto(stored.itineraryPreferences)
        when (val access = draft.access.change) {
            AccessChange.None -> Unit
            AccessChange.Delete -> clearAccessibilityNeeds = true
            is AccessChange.Save -> {
                accessibilityNeeds = access.needs.toProto()
                if (access.withConsent) accessibilityConsentGiven = true
            }
        }
    }
}

private fun UserPreferenceProfile.toSearch() =
    SearchChoices(
        radiusKm = searchRadiusKm,
        budget = budgetLevel,
        dayTime =
            when (preferredTime) {
                DayPreference.DAY_PREFERENCE_DAY -> DayTime.Daytime
                DayPreference.DAY_PREFERENCE_NIGHT -> DayTime.Evening
                else -> DayTime.Any
            },
        pace =
            when (preferredPace) {
                SearchPace.SEARCH_PACE_RELAXED -> Pace.Relaxed
                SearchPace.SEARCH_PACE_MODERATE -> Pace.Moderate
                SearchPace.SEARCH_PACE_FAST -> Pace.Fast
                else -> Pace.Any
            },
        transport =
            when (preferredTransport) {
                TransportPreference.TRANSPORT_PREFERENCE_WALK -> Transport.Walking
                TransportPreference.TRANSPORT_PREFERENCE_PUBLIC -> Transport.Public
                TransportPreference.TRANSPORT_PREFERENCE_CAR -> Transport.Car
                else -> Transport.Any
            },
        accessible = preferAccessiblePois,
        outdoorSeating = preferOutdoorSeating,
        dogFriendly = preferDogFriendly,
        tagIds = tagsList.map { it.id }.toSet(),
        interestIds = interestsList.map { it.id }.toSet(),
    )

private fun DayTime.toProto() =
    when (this) {
        DayTime.Any -> DayPreference.DAY_PREFERENCE_ANY
        DayTime.Daytime -> DayPreference.DAY_PREFERENCE_DAY
        DayTime.Evening -> DayPreference.DAY_PREFERENCE_NIGHT
    }

private fun Pace.toProto() =
    when (this) {
        Pace.Any -> SearchPace.SEARCH_PACE_ANY
        Pace.Relaxed -> SearchPace.SEARCH_PACE_RELAXED
        Pace.Moderate -> SearchPace.SEARCH_PACE_MODERATE
        Pace.Fast -> SearchPace.SEARCH_PACE_FAST
    }

private fun Transport.toProto() =
    when (this) {
        Transport.Any -> TransportPreference.TRANSPORT_PREFERENCE_ANY
        Transport.Walking -> TransportPreference.TRANSPORT_PREFERENCE_WALK
        Transport.Public -> TransportPreference.TRANSPORT_PREFERENCE_PUBLIC
        Transport.Car -> TransportPreference.TRANSPORT_PREFERENCE_CAR
    }
