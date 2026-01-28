package com.japygo.shiftsleep.domain.model

enum class NapType(val durationMinutes: Int, val description: String) {
    MICRO_NAP(10, "Micro Nap - Quick Alertness"),
    POWER_NAP(20, "Power Nap - Recovery"),
    FULL_CYCLE(90, "Full Cycle - Deep Restoration")
}
