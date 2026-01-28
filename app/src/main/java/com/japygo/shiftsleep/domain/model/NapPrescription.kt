package com.japygo.shiftsleep.domain.model

import java.time.LocalTime

data class NapPrescription(
    val duration: Int,
    val type: NapType,
    val time: LocalTime,
    val message: String
)
