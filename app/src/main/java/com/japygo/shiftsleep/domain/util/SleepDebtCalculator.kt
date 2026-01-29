package com.japygo.shiftsleep.domain.util

import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import javax.inject.Inject
import kotlin.math.max

class SleepDebtCalculator @Inject constructor() {

    data class DebtResult(
        val totalDebtMinutes: Int,
        val severity: DebtSeverity
    )

    enum class DebtSeverity {
        MILD, MODERATE, SEVERE, CRITICAL
    }

    fun calculate(recentSessions: List<SleepSessionEntity>): DebtResult {
        // Calculate accrued debt from last 7 days
        // Assumption: Target was 8 hours (480 mins) if session.targetSleepMinutes not accurate
        // PRD says: Cumulative effect is non-linear, but for calculation we sum up deficits.
        
        var totalDeficit = 0
        var consecutiveLowSleep = 0
        
        // Sort by date desc
        val sortedSessions = recentSessions.sortedByDescending { it.startTime }
        
        // Take up to 7 distinct days (approx)
        val sessionsToAnalyze = sortedSessions.take(7)
        
        for (session in sessionsToAnalyze) {
            val target = if (session.targetSleepMinutes > 0) session.targetSleepMinutes else 480
            val actual = session.durationMinutes.toInt()
            val deficit = max(0, target - actual)
            totalDeficit += deficit
            
            if (deficit > 60) { // Less than Target - 1h
                consecutiveLowSleep++
            } else {
                consecutiveLowSleep = 0 // Reset if good sleep found (simplified)
            }
        }

        val totalHours = totalDeficit / 60.0
        
        val severity = when {
            totalHours >= 10 || consecutiveLowSleep >= 5 -> DebtSeverity.CRITICAL
            totalHours >= 6 || consecutiveLowSleep >= 3 -> DebtSeverity.SEVERE
            totalHours >= 3 -> DebtSeverity.MODERATE
            else -> DebtSeverity.MILD
        }
        
        return DebtResult(totalDeficit, severity)
    }
}
