package com.fernandocorreia.loci.core.data.planning

import com.connectrpc.Code
import com.connectrpc.ConnectException
import com.fernandocorreia.loci.core.data.FakeClient
import com.fernandocorreia.loci.core.domain.ApiError
import com.fernandocorreia.loci.core.domain.ApiResult
import com.fernandocorreia.loci.core.domain.planning.AccessDraft
import com.fernandocorreia.loci.core.domain.planning.AccessNeed
import com.fernandocorreia.loci.core.domain.planning.AccessNeeds
import com.fernandocorreia.loci.core.domain.planning.DayTime
import com.fernandocorreia.loci.core.domain.planning.HotelChoices
import com.fernandocorreia.loci.core.domain.planning.Mobility
import com.fernandocorreia.loci.core.domain.planning.Pace
import com.fernandocorreia.loci.core.domain.planning.Slope
import com.fernandocorreia.loci.core.domain.planning.Transport
import com.fernandocorreia.loci.core.domain.planning.TravelProfileDraft
import com.fernandocorreia.proto.loci.common.rangeFilter
import com.fernandocorreia.proto.loci.common.response
import com.fernandocorreia.proto.loci.interest.interest
import com.fernandocorreia.proto.loci.interest.tags
import com.fernandocorreia.proto.loci.profile.CreateUserPreferenceProfileRequest
import com.fernandocorreia.proto.loci.profile.MaxIncline
import com.fernandocorreia.proto.loci.profile.MobilityLevel
import com.fernandocorreia.proto.loci.profile.SearchPace
import com.fernandocorreia.proto.loci.profile.UpdateUserPreferenceProfileRequest
import com.fernandocorreia.proto.loci.profile.UserPreferenceProfile
import com.fernandocorreia.proto.loci.profile.UserPreferenceProfileKt
import com.fernandocorreia.proto.loci.profile.accessibilityNeeds
import com.fernandocorreia.proto.loci.profile.accommodationPreferences
import com.fernandocorreia.proto.loci.profile.activityPreferences
import com.fernandocorreia.proto.loci.profile.copy
import com.fernandocorreia.proto.loci.profile.diningPreferences
import com.fernandocorreia.proto.loci.profile.getUserPreferenceProfilesResponse
import com.fernandocorreia.proto.loci.profile.itineraryPreferences
import com.fernandocorreia.proto.loci.profile.setDefaultProfileRequest
import com.fernandocorreia.proto.loci.profile.userPreferenceProfile
import com.google.protobuf.timestamp
import kotlinx.coroutines.test.runTest
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test

class TravelProfileRepositoryTest {
    private val client = FakeClient()
    private val repository = ConnectTravelProfileRepository(client)

    /** From iOS's `newTravelProfileSendsWebDefaults`. */
    @Test
    fun aNewProfileSendsTheWebsDefaults() = runTest {
        val request = create(TravelProfileDraft(isDefault = true))
        assertEquals("New Profile", request.profileName)
        assertTrue(request.isDefault)
        assertEquals(5.0, request.searchRadiusKm)
        assertEquals(2, request.budgetLevel)
        assertEquals(SearchPace.SEARCH_PACE_MODERATE, request.preferredPace)
        assertEquals(1.0, request.accommodationPreferences.starRating.min)
        assertEquals(500.0, request.accommodationPreferences.priceRangePerNight.max)
        assertTrue(request.diningPreferences.localRecommendations)
        assertEquals("any", request.diningPreferences.chainVsLocal)
        assertEquals(listOf("year_round"), request.activityPreferences.seasonSpecificActivitiesList)
        assertEquals(listOf("spring", "summer"), request.itineraryPreferences.preferredSeasonsList)
        assertEquals("semi_planned", request.itineraryPreferences.spontaneousVsPlanned)
        assertFalse(request.hasAccessibilityNeeds() || request.hasAccessibilityConsentGiven())
    }

    /** From iOS's `travelProfileUpdateSendsIdsAndFullLists`. */
    @Test
    fun anUpdateSendsIdsAndFullLists() = runTest {
        val profile = loaded {
            interests += interest {
                id = "i1"
                name = "Museums"
            }
            tags += tags { id = "t1" }
            dietaryNeeds += "vegan"
            preferredVibes += "quiet"
        }
        val draft = profile.draft
        val request = update(profile, draft.copy(dining = draft.dining.copy(cuisines = setOf("italian"))))
        assertEquals("p1", request.profileId)
        assertEquals(listOf("i1"), request.interestIdsList)
        assertEquals(listOf("t1"), request.tagIdsList)
        assertEquals(listOf("vegan"), request.dietaryNeedsList)
        assertEquals(listOf("quiet"), request.preferredVibesList)
        assertEquals(listOf("italian"), request.diningPreferences.cuisineTypesList)
    }

    @Test
    fun whatTheFormDoesNotShowGoesBackAsItCame() = runTest {
        val hotels = accommodationPreferences {
            id = "h1"
            accommodationType += "hostel"
            starRating = range(2.0, 4.0)
            priceRangePerNight = range(20.0, 90.0)
            amenities += "wifi"
            roomType += "double"
            chainPreference = "independent"
            cancellationPolicy += "free"
            bookingFlexibility = "flexible"
        }
        val dining = diningPreferences {
            mealTypes += "brunch"
            allergenFree += "nuts"
            dietaryNeeds += "vegan"
            outdoorSeatingPreferred = true
            priceRangePerPerson = range(5.0, 40.0)
            chainVsLocal = "local_only"
        }
        val activities = activityPreferences {
            physicalActivityLevel = "high"
            indoorOutdoorPreference = "outdoor"
            culturalImmersionLevel = "deep"
            mustSeeVsHiddenGems = "gems"
            seasonSpecificActivities += "skiing"
            localEventsInterest += "fado"
        }
        val planning = itineraryPreferences {
            planningStyle = "structured"
            timeFlexibility = "strict_schedule"
            preferredPace = "slow"
            morningVsEvening = "morning"
            weekendVsWeekday = "weekend"
            preferredSeasons += "winter"
            adventureVsRelaxation = "adventure"
            spontaneousVsPlanned = "planned"
        }
        val profile = loaded {
            accommodationPreferences = hotels
            diningPreferences = dining
            activityPreferences = activities
            itineraryPreferences = planning
        }
        val request = update(profile, profile.draft)
        assertEquals(hotels, request.accommodationPreferences)
        assertEquals(dining, request.diningPreferences)
        assertEquals(activities, request.activityPreferences)
        assertEquals(planning, request.itineraryPreferences)
    }

    @Test
    fun aProfileWithNothingSetOpensWithTheDefaults() = runTest {
        val blank = loaded {
            diningPreferences = diningPreferences { chainVsLocal = "" }
            preferredPaceValue = 99
            preferredTimeValue = 99
            preferredTransportValue = 99
        }
        val draft = blank.draft
        assertEquals(TravelProfileDraft().hotels, draft.hotels)
        assertEquals("any", draft.dining.chains)
        assertEquals(5.0, draft.search.radiusKm)
        assertEquals(2, draft.search.budget)
        assertEquals(
            Triple(DayTime.Any, Pace.Any, Transport.Any),
            draft.search.run { Triple(dayTime, pace, transport) },
        )
        // An unknown choice cannot be written back, so saving must not try.
        assertEquals(SearchPace.SEARCH_PACE_ANY, update(blank, draft).preferredPace)
    }

    @Test
    fun theFormsChoicesReachTheirFields() = runTest {
        val new = TravelProfileDraft()
        val search = new.search.copy(dayTime = DayTime.Evening, pace = Pace.Fast, transport = Transport.Public)
        val draft = new.copy(name = " Porto ", search = search, hotels = HotelChoices(types = setOf("resort", "hotel")))
        val request = create(draft)
        assertEquals("Porto", request.profileName)
        assertEquals(listOf("hotel", "resort"), request.accommodationPreferences.accommodationTypeList)
        val stored = userPreferenceProfile {
            preferredTime = request.preferredTime
            preferredPace = request.preferredPace
            preferredTransport = request.preferredTransport
        }
        assertEquals(search, stored.toDraft().search)
    }

    @Test
    fun becomingTheDefaultIsACallOfItsOwn() = runTest {
        val profile = loaded {}
        client.replies["SetDefaultProfile"] = response {}
        assertFalse(update(profile, profile.draft).hasIsDefault())
        val request = update(profile, profile.draft.copy(isDefault = true), calls = 2)
        assertFalse(request.hasIsDefault())
        assertEquals(setDefaultProfileRequest { profileId = "p1" }, client.sent.last())
        val default = profile.copy(draft = profile.draft.copy(isDefault = true))
        update(default, default.draft)
    }

    @Test
    fun aRefusedSaveDoesNotChangeTheDefault() = runTest {
        val profile = loaded {}
        client.replies["UpdateUserPreferenceProfile"] = ConnectException(Code.NOT_FOUND, "1 of 1 interest ids")
        val reply = repository.update(profile, profile.draft.copy(isDefault = true))
        assertEquals(ApiError.Kind.NotFound, (reply as ApiResult.Err).error.kind)
        assertTrue(client.sent.last() is UpdateUserPreferenceProfileRequest)
    }

    @Test
    fun needsWithoutATimeOfConsentAreIgnored() = runTest {
        val needs = accessibilityNeeds { blind = true }
        assertNull(loaded { accessibilityNeeds = needs }.draft.access.stored)
        val agreed = needs.copy { consentAt = timestamp { seconds = 1 } }
        assertEquals(AccessNeeds(needs = setOf(AccessNeed.Blind)), loaded { accessibilityNeeds = agreed }.stored())
    }

    @Test
    fun aSaveMentionsNeedsOnlyWhenTheyChange() = runTest {
        val profile = loaded {
            accessibilityNeeds = accessibilityNeeds {
                blind = true
                consentAt = timestamp { seconds = 1 }
            }
        }
        val access = profile.draft.access
        val same = update(profile, profile.draft)
        assertFalse(same.hasAccessibilityNeeds() || same.hasClearAccessibilityNeeds())
        val edited = update(profile, profile.draft.copy(access = access.copy(needs = AccessNeeds(Mobility.Scooter))))
        assertEquals(MobilityLevel.MOBILITY_LEVEL_MOBILITY_SCOOTER, edited.accessibilityNeeds.mobility)
        assertFalse(edited.hasAccessibilityConsentGiven() || edited.hasClearAccessibilityNeeds())
        val deleted = update(profile, profile.draft.copy(access = access.delete()))
        assertTrue(deleted.clearAccessibilityNeeds)
        assertFalse(deleted.hasAccessibilityNeeds())
        val again = access.delete().copy(needs = AccessNeeds(Mobility.Scooter), hasConsent = true)
        val renewed = update(profile, profile.draft.copy(access = again))
        assertTrue(renewed.accessibilityConsentGiven)
        assertFalse(renewed.hasClearAccessibilityNeeds())
    }

    @Test
    fun aNewProfileSendsNeedsOnlyWithConsent() = runTest {
        val typed = AccessDraft(AccessNeeds(Mobility.PowerWheelchair))
        assertFalse(create(TravelProfileDraft(access = typed)).hasAccessibilityNeeds())
        val agreed = create(TravelProfileDraft(access = typed.copy(hasConsent = true)))
        assertTrue(agreed.accessibilityConsentGiven)
        assertEquals(MobilityLevel.MOBILITY_LEVEL_POWER_WHEELCHAIR, agreed.accessibilityNeeds.mobility)
    }

    /** From iOS's `draftRoundTripsEveryField`: a field dropped here is a need the planner never hears of. */
    @Test
    fun everyNeedReachesItsField() {
        val all = accessibilityNeeds {
            mobility = MobilityLevel.MOBILITY_LEVEL_MOBILITY_SCOOTER
            maxWalkMinutesPerLeg = 15
            maxWalkMinutesPerDay = 90
            stepFreeOnly = true
            maxIncline = MaxIncline.MAX_INCLINE_PCT_6
            restEveryMinutes = 45
            needsSeatingAtStops = true
            needsAccessibleToilet = true
            avoidCobbles = true
            lowVision = true
            blind = true
            deafOrHardOfHearing = true
            sensorySensitive = true
            prefersQuietTimes = true
            needsPredictablePlan = true
            fatigueOrChronicPain = true
            serviceAnimal = true
            stroller = true
            travellingWithCompanion = true
            notes = "Notes"
        }
        assertEquals(all, all.toNeeds().toProto())
        for (need in AccessNeed.entries) {
            assertEquals(setOf(need), AccessNeeds(needs = setOf(need)).toProto().toNeeds().needs)
        }
        for (mobility in Mobility.entries) {
            assertEquals(mobility, AccessNeeds(mobility).toProto().toNeeds().mobility)
        }
        for (slope in Slope.entries) {
            assertEquals(slope, AccessNeeds(slope = slope).toProto().toNeeds().slope)
        }
    }

    private fun TravelProfile.stored() = draft.access.stored

    private fun range(from: Double, to: Double) = rangeFilter {
        min = from
        max = to
    }

    private suspend fun loaded(fields: UserPreferenceProfileKt.Dsl.() -> Unit): TravelProfile {
        val stored: UserPreferenceProfile = userPreferenceProfile {
            id = "p1"
            profileName = "Lisbon"
            fields()
        }
        client.replies["GetUserPreferenceProfiles"] = getUserPreferenceProfilesResponse { profiles += stored }
        return (repository.profiles() as ApiResult.Ok).value.single()
    }

    private suspend fun create(draft: TravelProfileDraft): CreateUserPreferenceProfileRequest {
        client.replies["CreateUserPreferenceProfile"] = response {}
        assertEquals(ApiResult.Ok(Unit), repository.create(draft))
        return client.sent.last() as CreateUserPreferenceProfileRequest
    }

    /** The update it sent. [calls] with the one that changes the default. */
    private suspend fun update(
        profile: TravelProfile,
        draft: TravelProfileDraft,
        calls: Int = 1,
    ): UpdateUserPreferenceProfileRequest {
        client.replies["UpdateUserPreferenceProfile"] = response {}
        val before = client.sent.size
        assertEquals(ApiResult.Ok(Unit), repository.update(profile, draft))
        assertEquals(calls, client.sent.size - before)
        return client.sent[before] as UpdateUserPreferenceProfileRequest
    }
}
