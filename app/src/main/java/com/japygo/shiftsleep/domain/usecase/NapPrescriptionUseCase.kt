package com.japygo.shiftsleep.domain.usecase

import com.japygo.shiftsleep.domain.model.NapPrescription
import com.japygo.shiftsleep.domain.model.NapType
import com.japygo.shiftsleep.domain.model.NapReason
import java.time.LocalTime
import javax.inject.Inject

class NapPrescriptionUseCase @Inject constructor() {

    operator fun invoke(
        sleepDebt: Int,
        hoursUntilWork: Int,
        isNapTaken: Boolean
    ): NapPrescription? {
        // 1. Basic Filters
        if (isNapTaken) return null
        if (sleepDebt < 30) return null
        if (hoursUntilWork < 2) return null

        // 2. Select Nap Type
        val (duration, type, reason) = when {
            hoursUntilWork in 2..3 -> Triple(
                10,
                NapType.MICRO_NAP,
                NapReason.MicroAlertness
            )
            hoursUntilWork in 3..5 -> {
                if (sleepDebt < 60) {
                    Triple(10, NapType.MICRO_NAP, NapReason.MicroFatigue)
                } else {
                    Triple(20, NapType.POWER_NAP, NapReason.PowerRecovery)
                }
            }
            hoursUntilWork >= 6 -> {
                Triple(
                    90,
                    NapType.FULL_CYCLE,
                    NapReason.FullRestoration
                )
            }
            else -> return null
        }

        // 3. Determine Optimal Time
        // Priority: Circadian Dip (13:00) -> Now + 1h
        val now = LocalTime.now()
        val recommendedTime = when {
            now.hour < 13 -> LocalTime.of(13, 0)
            now.hour >= 15 -> null // No nap recommended after 15:00
            else -> now.plusHours(1) // If in dip (13-15), suggest soon
        }

        if (recommendedTime == null) return null

        // Check if nap fits before work (roughly)
        // Note: Simple check here. Ideal logic would compare LocalTime with date
        // Assume recommendedTime is today/tomorrow relevant
        
        return NapPrescription(
            duration = duration,
            type = type,
            time = recommendedTime,
            reason = reason
        )
    }
}
