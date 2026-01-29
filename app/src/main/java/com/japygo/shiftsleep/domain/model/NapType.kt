package com.japygo.shiftsleep.domain.model

enum class NapType(val durationMinutes: Int) {
    MICRO_NAP(10),
    POWER_NAP(20),
    FULL_CYCLE(90),
    PROPHYLACTIC(45)
}
