package com.japygo.shiftsleep.domain.usecase

import com.japygo.shiftsleep.domain.model.AdjustmentType
import com.japygo.shiftsleep.domain.model.SleepAdjustment
import com.japygo.shiftsleep.domain.model.AdjustmentReason
import javax.inject.Inject

class MainSleepAdjustmentUseCase @Inject constructor() {

    operator fun invoke(sleepDebt: Int, isNapTaken: Boolean): SleepAdjustment {
        // 1. If Nap Taken -> Maintain
        if (isNapTaken) {
            return SleepAdjustment(
                type = AdjustmentType.MAINTAIN,
                reason = AdjustmentReason.NapRecovered
            )
        }

        // 2. Sleep Debt Logic
        return when {
            sleepDebt >= 90 -> {
                val advance = (sleepDebt * 0.5).toInt()
                SleepAdjustment(
                    type = AdjustmentType.ADVANCE,
                    advanceMinutes = advance,
                    reason = AdjustmentReason.HighDebt(sleepDebt, advance)
                )
            }
            sleepDebt in 30..89 -> {
                SleepAdjustment(
                    type = AdjustmentType.ADVANCE,
                    advanceMinutes = 30,
                    reason = AdjustmentReason.ModerateDebt
                )
            }
            else -> {
                SleepAdjustment(
                    type = AdjustmentType.MAINTAIN,
                    reason = AdjustmentReason.Optimal
                )
            }
        }
    }
}
