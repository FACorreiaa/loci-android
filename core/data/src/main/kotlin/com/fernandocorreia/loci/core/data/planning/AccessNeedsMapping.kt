package com.fernandocorreia.loci.core.data.planning

import com.fernandocorreia.loci.core.domain.planning.AccessNeed
import com.fernandocorreia.loci.core.domain.planning.AccessNeeds
import com.fernandocorreia.loci.core.domain.planning.Mobility
import com.fernandocorreia.loci.core.domain.planning.Slope
import com.fernandocorreia.proto.loci.profile.AccessibilityNeeds
import com.fernandocorreia.proto.loci.profile.AccessibilityNeedsKt
import com.fernandocorreia.proto.loci.profile.MaxIncline
import com.fernandocorreia.proto.loci.profile.MobilityLevel
import com.fernandocorreia.proto.loci.profile.accessibilityNeeds

internal fun AccessibilityNeeds.toNeeds(): AccessNeeds =
    AccessNeeds(
        mobility =
            when (mobility) {
                MobilityLevel.MOBILITY_LEVEL_LIMITED_WALKING -> Mobility.LimitedWalking
                MobilityLevel.MOBILITY_LEVEL_WALKING_AID -> Mobility.WalkingAid
                MobilityLevel.MOBILITY_LEVEL_MANUAL_WHEELCHAIR -> Mobility.ManualWheelchair
                MobilityLevel.MOBILITY_LEVEL_POWER_WHEELCHAIR -> Mobility.PowerWheelchair
                MobilityLevel.MOBILITY_LEVEL_MOBILITY_SCOOTER -> Mobility.Scooter
                else -> Mobility.None
            },
        walkPerStop = maxWalkMinutesPerLeg,
        walkPerDay = maxWalkMinutesPerDay,
        slope =
            when (maxIncline) {
                MaxIncline.MAX_INCLINE_PCT_10 -> Slope.Steeper
                MaxIncline.MAX_INCLINE_PCT_6 -> Slope.Moderate
                MaxIncline.MAX_INCLINE_PCT_3 -> Slope.Gentle
                else -> Slope.Any
            },
        restEvery = restEveryMinutes,
        needs = AccessNeed.entries.filter { has(it) }.toSet(),
        notes = notes,
    )

internal fun AccessNeeds.toProto(): AccessibilityNeeds {
    val needs = this
    return accessibilityNeeds {
        mobility =
            when (needs.mobility) {
                Mobility.None -> MobilityLevel.MOBILITY_LEVEL_NONE
                Mobility.LimitedWalking -> MobilityLevel.MOBILITY_LEVEL_LIMITED_WALKING
                Mobility.WalkingAid -> MobilityLevel.MOBILITY_LEVEL_WALKING_AID
                Mobility.ManualWheelchair -> MobilityLevel.MOBILITY_LEVEL_MANUAL_WHEELCHAIR
                Mobility.PowerWheelchair -> MobilityLevel.MOBILITY_LEVEL_POWER_WHEELCHAIR
                Mobility.Scooter -> MobilityLevel.MOBILITY_LEVEL_MOBILITY_SCOOTER
            }
        maxWalkMinutesPerLeg = needs.walkPerStop
        maxWalkMinutesPerDay = needs.walkPerDay
        maxIncline =
            when (needs.slope) {
                Slope.Any -> MaxIncline.MAX_INCLINE_ANY
                Slope.Steeper -> MaxIncline.MAX_INCLINE_PCT_10
                Slope.Moderate -> MaxIncline.MAX_INCLINE_PCT_6
                Slope.Gentle -> MaxIncline.MAX_INCLINE_PCT_3
            }
        restEveryMinutes = needs.restEvery
        needs.needs.forEach { set(it) }
        notes = needs.notes
    }
}

private fun AccessibilityNeeds.has(need: AccessNeed): Boolean =
    when (need) {
        AccessNeed.StepFree -> stepFreeOnly
        AccessNeed.Seating -> needsSeatingAtStops
        AccessNeed.AccessibleToilet -> needsAccessibleToilet
        AccessNeed.NoCobbles -> avoidCobbles
        AccessNeed.LowVision -> lowVision
        AccessNeed.Blind -> blind
        AccessNeed.DeafOrHardOfHearing -> deafOrHardOfHearing
        AccessNeed.SensorySensitive -> sensorySensitive
        AccessNeed.QuietTimes -> prefersQuietTimes
        AccessNeed.PredictablePlan -> needsPredictablePlan
        AccessNeed.FatigueOrPain -> fatigueOrChronicPain
        AccessNeed.ServiceAnimal -> serviceAnimal
        AccessNeed.Stroller -> stroller
        AccessNeed.Companion -> travellingWithCompanion
    }

private fun AccessibilityNeedsKt.Dsl.set(need: AccessNeed) {
    when (need) {
        AccessNeed.StepFree -> stepFreeOnly = true
        AccessNeed.Seating -> needsSeatingAtStops = true
        AccessNeed.AccessibleToilet -> needsAccessibleToilet = true
        AccessNeed.NoCobbles -> avoidCobbles = true
        AccessNeed.LowVision -> lowVision = true
        AccessNeed.Blind -> blind = true
        AccessNeed.DeafOrHardOfHearing -> deafOrHardOfHearing = true
        AccessNeed.SensorySensitive -> sensorySensitive = true
        AccessNeed.QuietTimes -> prefersQuietTimes = true
        AccessNeed.PredictablePlan -> needsPredictablePlan = true
        AccessNeed.FatigueOrPain -> fatigueOrChronicPain = true
        AccessNeed.ServiceAnimal -> serviceAnimal = true
        AccessNeed.Stroller -> stroller = true
        AccessNeed.Companion -> travellingWithCompanion = true
    }
}
