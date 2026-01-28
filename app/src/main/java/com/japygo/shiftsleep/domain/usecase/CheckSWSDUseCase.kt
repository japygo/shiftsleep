package com.japygo.shiftsleep.domain.usecase

import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.domain.model.SWSDType
import javax.inject.Inject

class CheckSWSDUseCase @Inject constructor() {
    operator fun invoke(recentSessions: List<SleepSessionEntity>): SWSDType {
        // Evaluate last 7 sessions at most
        val sessions = recentSessions.take(7)
        if (sessions.isEmpty()) return SWSDType.NONE

        val scores = sessions.map { it.sleepScore }
        val lowScoreDays = scores.count { it < 60 }
        val averageScore = scores.average()

        return when {
            lowScoreDays >= 5 -> SWSDType.HIGH_RISK
            averageScore < 65 -> SWSDType.MEDIUM_RISK
            else -> SWSDType.NONE
        }
    }
}
