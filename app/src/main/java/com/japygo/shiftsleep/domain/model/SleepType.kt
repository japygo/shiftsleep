package com.japygo.shiftsleep.domain.model

enum class SleepType {
    NORMAL,
    RECOVERY,    // 회복 수면 (Off day after Night)
    PROPHYLACTIC, // 예방적 수면 (Before Night shift)
    TRANSITION,   // 전환 수면 (Phase shifting)
    NAP,
    ANCHOR_SLEEP
}
