package com.japygo.shiftsleep.domain.model

import java.time.LocalDateTime

data class SleepSchedule(
    val startDateTime: LocalDateTime,
    val endDateTime: LocalDateTime,
    val type: SleepType,
    val scientificRationale: String? = null,
    val note: String? = null
)
