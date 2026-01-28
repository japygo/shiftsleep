package com.japygo.shiftsleep.domain.model

enum class AdjustmentType {
    MAINTAIN,
    ADVANCE,
    DELAY
}

data class SleepAdjustment(
    val type: AdjustmentType = AdjustmentType.MAINTAIN,
    val advanceMinutes: Int = 0,
    val reason: AdjustmentReason
)

sealed interface AdjustmentReason {
    data object NapRecovered : AdjustmentReason
    data class HighDebt(val debt: Int, val advance: Int) : AdjustmentReason
    data object ModerateDebt : AdjustmentReason
    data object Optimal : AdjustmentReason
}
