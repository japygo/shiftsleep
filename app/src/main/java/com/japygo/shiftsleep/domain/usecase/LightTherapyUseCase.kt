package com.japygo.shiftsleep.domain.usecase

import com.japygo.shiftsleep.domain.model.LightTherapyAdvice
import com.japygo.shiftsleep.domain.model.LightTherapyReason
import com.japygo.shiftsleep.domain.model.LightTherapyTiming
import com.japygo.shiftsleep.domain.model.LightTherapyType
import com.japygo.shiftsleep.domain.model.ShiftCategory
import javax.inject.Inject

class LightTherapyUseCase @Inject constructor() {

    operator fun invoke(
        currentShift: ShiftCategory,
        nextShift: ShiftCategory
    ): LightTherapyAdvice {
        return when {
            // Night -> Day Transition: Seek light immediately upon waking to advance phase
            currentShift == ShiftCategory.NIGHT && nextShift == ShiftCategory.DAY -> {
                LightTherapyAdvice(
                    timing = LightTherapyTiming.WakeUp,
                    durationMinutes = 15,
                    type = LightTherapyType.SEEK_LIGHT,
                    reason = LightTherapyReason.CircadianAdvance
                )
            }
            
            // Day -> Night Transition: Seek light in evening to delay phase
            currentShift == ShiftCategory.DAY && nextShift == ShiftCategory.NIGHT -> {
                LightTherapyAdvice(
                    timing = LightTherapyTiming.Evening,
                    durationMinutes = 30,
                    type = LightTherapyType.SEEK_LIGHT,
                    reason = LightTherapyReason.CircadianDelay
                )
            }
            
            // Currently on Night Shift (Post-work): Avoid light to preserve melatonin
            currentShift == ShiftCategory.NIGHT -> {
                 LightTherapyAdvice(
                    timing = LightTherapyTiming.PostWork,
                    durationMinutes = 0, // Until sleep
                    type = LightTherapyType.AVOID_LIGHT,
                    reason = LightTherapyReason.MelatoninPreservation
                )
            }
            
            // Default (Day/Evening shifts): Morning light for alertness
            else -> {
                LightTherapyAdvice(
                    timing = LightTherapyTiming.WakeUp,
                    durationMinutes = 15,
                    type = LightTherapyType.SEEK_LIGHT,
                    reason = LightTherapyReason.Alertness
                )
            }
        }
    }
}
