package com.japygo.shiftsleep.domain.model

data class LightTherapyAdvice(
    val timing: LightTherapyTiming, // For UI string resource selection
    val durationMinutes: Int,
    val type: LightTherapyType,
    val reason: LightTherapyReason
)

enum class LightTherapyType {
    SEEK_LIGHT,  // Sun icon
    AVOID_LIGHT  // Sunglasses/Moon icon
}

sealed interface LightTherapyTiming {
    data object WakeUp : LightTherapyTiming
    data object Evening : LightTherapyTiming
    data object PostWork : LightTherapyTiming
}

sealed interface LightTherapyReason {
    data object CircadianAdvance : LightTherapyReason // Night -> Day
    data object CircadianDelay : LightTherapyReason   // Day -> Night
    data object Alertness : LightTherapyReason        // General
    data object MelatoninPreservation : LightTherapyReason // Post Night Shift
}
