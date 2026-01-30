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
        
        var currentDebt = 0.0
        var consecutiveLowSleep = 0
        val decayFactor = 0.9 // Decay older debt by 10% daily
        
        // Calculate chronologically to apply decay correctly
        val sessionsChronological = recentSessions.sortedBy { it.startTime }
        val sessionsToAnalyze = sessionsChronological.takeLast(7) // Analyze last 7 items
        
        for (session in sessionsToAnalyze) {
            val target = if (session.targetSleepMinutes > 0) session.targetSleepMinutes else 480
            val actual = session.durationMinutes.toInt()
            val deficit = max(0, target - actual)
            
            // Apply exponential decay to previous debt and add new deficit
            currentDebt = (currentDebt * decayFactor) + deficit
            
            if (deficit > 60) { // Less than Target - 1h
                consecutiveLowSleep++
            } else {
                consecutiveLowSleep = 0 // Reset if good sleep found (simplified)
            }
        }

        val totalDeficit = currentDebt.toInt()

        val totalHours = totalDeficit / 60.0
        
        val severity = when {
            totalHours >= 10 || consecutiveLowSleep >= 5 -> DebtSeverity.CRITICAL
            totalHours >= 6 || consecutiveLowSleep >= 3 -> DebtSeverity.SEVERE
            totalHours >= 3 -> DebtSeverity.MODERATE
            else -> DebtSeverity.MILD
        }
        return DebtResult(totalDeficit, severity)
    }

    data class PerformanceEstimate(
        val cognitiveImpairmentPercent: Int,
        val equivalentWakeHours: Float,
        val bacEquivalent: Float,
        val accidentRiskMultiplier: Float
    )

    fun estimatePerformance(totalDebtMinutes: Int): PerformanceEstimate {
        val totalHoursDebt = totalDebtMinutes / 60f

        // Dawson & Reid (1997) & Van Dongen et al. (2003) base equivalents
        val equivalentWakeHours = when {
            totalHoursDebt >= 10 -> 24f  // 10h debt approx 24h wake
            totalHoursDebt >= 6 -> 20f
            totalHoursDebt >= 3 -> 17f
            else -> 16f + (totalHoursDebt / 3f)
        }

        val bacEquivalent = when {
            equivalentWakeHours >= 24 -> 0.10f
            equivalentWakeHours >= 20 -> 0.08f
            equivalentWakeHours >= 17 -> 0.05f
            else -> (equivalentWakeHours / 17f) * 0.03f
        }

        return PerformanceEstimate(
            cognitiveImpairmentPercent = (totalHoursDebt / 12f * 100).toInt().coerceAtMost(100),
            equivalentWakeHours = equivalentWakeHours,
            bacEquivalent = bacEquivalent,
            accidentRiskMultiplier = 1f + (totalHoursDebt / 5f)
        )
    }

    data class RecoveryPlan(
        val urgency: UrgencyLevel,
        val recoveryDays: Int,
        val recommendation: String,
        val targetRecoveryHours: Float,
        val healthWarning: String?
    )

    enum class UrgencyLevel {
        LOW, MEDIUM, HIGH, CRITICAL
    }

    data class SleepDebtHistory(
        val totalDebt: Int,
        val dailyDebts: List<Int>,
        val consecutiveLowScoreDays: Int
    )

    data class WorkSchedule(
        val date: java.time.LocalDate,
        val isOffDay: Boolean
    )

    fun prescribeRecoveryPlan(
        debtHistory: SleepDebtHistory,
        upcomingSchedule: List<WorkSchedule>
    ): RecoveryPlan {
        val severity = when {
            debtHistory.totalDebt >= 600 || debtHistory.consecutiveLowScoreDays >= 5 -> UrgencyLevel.CRITICAL
            debtHistory.totalDebt >= 360 || debtHistory.consecutiveLowScoreDays >= 3 -> UrgencyLevel.HIGH
            debtHistory.totalDebt >= 180 -> UrgencyLevel.MEDIUM
            else -> UrgencyLevel.LOW
        }

        val nextOffDayIndex = upcomingSchedule.indexOfFirst { it.isOffDay }
        val daysUntilOff = if (nextOffDayIndex == -1) 7 else nextOffDayIndex

        return when (severity) {
            UrgencyLevel.CRITICAL -> RecoveryPlan(
                urgency = UrgencyLevel.CRITICAL,
                recoveryDays = 3,
                recommendation = "Immediate recovery required. Aim for 9+ hours sleep.",
                targetRecoveryHours = 9.0f,
                healthWarning = "High risk of accidents and cognitive decline."
            )
            UrgencyLevel.HIGH -> RecoveryPlan(
                urgency = UrgencyLevel.HIGH,
                recoveryDays = 2,
                recommendation = "Prioritize sleep. Add 1 hour to your normal sleep time.",
                targetRecoveryHours = 8.5f,
                healthWarning = "Significant performance drop expected."
            )
            UrgencyLevel.MEDIUM -> RecoveryPlan(
                urgency = UrgencyLevel.MEDIUM,
                recoveryDays = 1,
                recommendation = "Try to go to bed 30 minutes earlier.",
                targetRecoveryHours = 8.0f,
                healthWarning = null
            )
            UrgencyLevel.LOW -> RecoveryPlan(
                urgency = UrgencyLevel.LOW,
                recoveryDays = 0,
                recommendation = "Maintain your current schedule.",
                targetRecoveryHours = 7.5f,
                healthWarning = null
            )
        }
    }
}
