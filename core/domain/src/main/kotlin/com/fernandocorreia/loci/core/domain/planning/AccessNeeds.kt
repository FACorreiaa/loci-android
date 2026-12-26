package com.fernandocorreia.loci.core.domain.planning

public enum class Mobility {
    None,
    LimitedWalking,
    WalkingAid,
    ManualWheelchair,
    PowerWheelchair,
    Scooter,
}

/** The steepest slope that is fine, from any to gentle. */
public enum class Slope {
    Any,
    Steeper,
    Moderate,
    Gentle,
}

/** A need that is there or not. */
public enum class AccessNeed {
    StepFree,
    Seating,
    AccessibleToilet,
    NoCobbles,
    LowVision,
    Blind,
    DeafOrHardOfHearing,
    SensorySensitive,
    QuietTimes,
    PredictablePlan,
    FatigueOrPain,
    ServiceAnimal,
    Stroller,
    Companion,
}

/**
 * What a traveller needs, never why. This is health data under GDPR Article 9: it is kept in memory only, never logged,
 * and sent only as [AccessDraft.change] says.
 */
public data class AccessNeeds(
    val mobility: Mobility = Mobility.None,
    /** Minutes between two stops. 0 is no limit. */
    val walkPerStop: Int = 0,
    /** Minutes in a whole day. 0 is no limit. */
    val walkPerDay: Int = 0,
    val slope: Slope = Slope.Any,
    /** Minutes between two seated rests. 0 is no need. */
    val restEvery: Int = 0,
    val needs: Set<AccessNeed> = emptySet(),
    val notes: String = "",
) {
    /** As it is sent. The server refuses longer notes. */
    public val cleaned: AccessNeeds
        get() = copy(notes = notes.trim().take(MAX_NOTES))

    /** Whether it says anything. The server counts the same: no mobility need and any slope are no needs. */
    public val isActive: Boolean
        get() = cleaned != AccessNeeds()

    /** Wheels mean routes without steps, as on the server. */
    public val isStepFree: Boolean
        get() =
            AccessNeed.StepFree in needs ||
                AccessNeed.Stroller in needs ||
                mobility in setOf(Mobility.ManualWheelchair, Mobility.PowerWheelchair, Mobility.Scooter)

    public companion object {
        public const val MAX_NOTES: Int = 500
        public val PER_STOP: List<Int> = listOf(0, 5, 10, 15, 20, 30, 45, 60)
        public val PER_DAY: List<Int> = listOf(0, 30, 60, 90, 120, 180, 240)
        public val REST: List<Int> = listOf(0, 20, 30, 45, 60, 90)
    }
}
