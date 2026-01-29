package com.japygo.shiftsleep.domain.usecase

import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.domain.model.SWSDType
import javax.inject.Inject

class CheckSWSDUseCase @Inject constructor() {
    operator fun invoke(
        recentSessions: List<SleepSessionEntity>,
        cumulativeDebtMinutes: Int
    ): SWSDType {
        if (recentSessions.isEmpty()) return SWSDType.NONE

        val sessions = recentSessions.take(7)
        val averageActualSleep = sessions.map { it.durationMinutes.toDouble() }.average()
        val lowScoreDays = sessions.count { it.sleepScore < 60 }

        return when {
            // High Risk: Avg sleep < 5h AND significant debt OR persistent low scores
            (averageActualSleep < 300.0 && cumulativeDebtMinutes > 300) || lowScoreDays >= 5 -> SWSDType.HIGH_RISK
            
            // Medium Risk: Avg sleep < 6h OR moderate debt OR some low scores
            averageActualSleep < 360.0 || cumulativeDebtMinutes > 180 || lowScoreDays >= 3 -> SWSDType.MEDIUM_RISK
            
            else -> SWSDType.NONE
        }
    }
}
