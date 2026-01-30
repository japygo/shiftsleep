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
        isNapTaken: Boolean,
        nextShiftCategory: com.japygo.shiftsleep.domain.model.ShiftCategory
    ): NapPrescription? {
        val now = LocalTime.now()

        // 1. Basic Filters
        if (isNapTaken) return null
        if (sleepDebt < 30) return null
        if (hoursUntilWork < 2) return null

        // 2. Logic Split based on Next Shift
        if (nextShiftCategory == com.japygo.shiftsleep.domain.model.ShiftCategory.NIGHT) {
            // Night Shift Logic (Prophylactic Nap)
            // Best time: Late afternoon / Early evening (prior to shift)
            // Typically 14:00 - 18:00 depending on shift start (usually 22:00 or 18:00)
            
            // Allow Naps even after 15:00
            
            val (duration, type) = when {
                hoursUntilWork >= 7 -> 180 to NapType.FULL_CYCLE // Prophylactic Long (3h)
                hoursUntilWork >= 5 -> 120 to NapType.PROPHYLACTIC // Medium (2h)
                else -> 20 to NapType.POWER_NAP
            }
            
            // Recommendation Time: Now + small buffer, or ideal dip if far away
            // For Night shift, usually "Now" or "Soon" is better if before work.
            val recommendedTime = now.plusMinutes(30)
            
            return NapPrescription(
                duration = duration,
                type = type,
                time = recommendedTime,
                reason = NapReason.Prophylactic
            )
        } else {
            // Day/Evening Shift Logic (Standard)
            // Enforce 3 PM rule strictly
             if (now.hour >= 15) return null // No nap recommended after 15:00

             val (duration, type, reason) = when {
                hoursUntilWork in 2..3 -> Triple(10, NapType.MICRO_NAP, NapReason.MicroAlertness)
                hoursUntilWork in 3..5 -> {
                    if (sleepDebt < 60) {
                        Triple(10, NapType.MICRO_NAP, NapReason.MicroFatigue)
                    } else {
                        Triple(20, NapType.POWER_NAP, NapReason.PowerRecovery)
                    }
                }
                hoursUntilWork >= 6 -> Triple(90, NapType.FULL_CYCLE, NapReason.FullRestoration)
                else -> return null
            }
            
            // Priority: Circadian Dip (13:00) -> Now + 1h
            val recommendedTime = when {
                now.hour < 13 -> LocalTime.of(13, 0)
                else -> now.plusHours(1)
            }
            
             return NapPrescription(
                duration = duration,
                type = type,
                time = recommendedTime,
                reason = reason
            )
        }
    }
}
