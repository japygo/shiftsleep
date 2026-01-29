package com.japygo.shiftsleep.domain.model

import java.time.LocalTime

data class NapPrescription(
    val duration: Int,
    val type: NapType,
    val time: LocalTime,
    val reason: NapReason
)

sealed interface NapReason {
    data object MicroAlertness : NapReason
    data object MicroFatigue : NapReason
    data object PowerRecovery : NapReason
    data object FullRestoration : NapReason
    data object Prophylactic : NapReason
}
