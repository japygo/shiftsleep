package com.japygo.shiftsleep.domain.util

import com.japygo.shiftsleep.data.local.entity.LogType
import com.japygo.shiftsleep.data.local.entity.SleepLogEntity
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.roundToInt

class SleepScoreCalculator @Inject constructor() {

    companion object {
        // Cole Algorithm / PRD 2.3 Constants
        private const val DEEP_SLEEP_MAX = 0.05f      // m/s²
        private const val LIGHT_SLEEP_MAX = 0.15f     // m/s²
        private const val AWAKE_MIN = 0.15f           // m/s²
        private const val REM_MOVEMENT_MAX = 0.12f    // m/s²
        
        private const val REM_CYCLE_MINUTES = 90
        private const val REM_WINDOW_MINUTES = 20     // 20 min window at the end of cycle
    }

    data class ScoreResult(
        val totalScore: Int,
        val scoreQuantity: Int,
        val scoreEfficiency: Int,
        val scoreDeep: Int,
        val scoreContinuity: Int,
        val scorePenalty: Int,
        val sleepEfficiencyPercent: Int, // 0-100
        val deepSleepPercent: Int,       // 0-100
        val actualSleepMinutes: Int      // Excluding awake time
    )

    fun calculate(
        startTime: LocalDateTime,
        endTime: LocalDateTime,
        logs: List<SleepLogEntity>,
        snoringMinutes: Int,
        noiseEvents: Int,
        targetSleepMinutes: Int = 480, // 8 hours default
        isPreviousDayDebtHigh: Boolean = false
    ): ScoreResult {
        val totalBedMinutes = ChronoUnit.MINUTES.between(startTime, endTime).toInt().coerceAtLeast(1)
        
        // 1. Bucket logs by minute
        val minuteBuckets = Array(totalBedMinutes) { mutableListOf<Float>() }
        logs.filter { it.type == LogType.MOVEMENT }.forEach { log ->
            val min = ChronoUnit.MINUTES.between(startTime, log.timestamp).toInt()
            if (min in 0 until totalBedMinutes) {
                minuteBuckets[min].add(log.value)
            }
        }

        // 2. Classify each minute
        var awakeMinutes = 0
        var deepMinutes = 0
        var remMinutes = 0
        var lightMinutes = 0

        val minuteStages = IntArray(totalBedMinutes) // 0: Awake, 1: Light, 2: Deep, 3: REM

        for (i in 0 until totalBedMinutes) {
            val maxMovement = minuteBuckets[i].maxOrNull() ?: 0f
            val cyclePosition = i % REM_CYCLE_MINUTES
            val isRemWindow = cyclePosition > (REM_CYCLE_MINUTES - REM_WINDOW_MINUTES)

            minuteStages[i] = when {
                maxMovement >= AWAKE_MIN -> 0
                maxMovement >= LIGHT_SLEEP_MAX -> 1
                isRemWindow && maxMovement <= REM_MOVEMENT_MAX -> 3
                maxMovement <= DEEP_SLEEP_MAX -> 2
                else -> 1 // Default to Light
            }
        }

        // 3. Stage Persistence (Simple smoothing - 3 minute window)
        val smoothedStages = IntArray(totalBedMinutes)
        for (i in 0 until totalBedMinutes) {
            if (i > 0 && i < totalBedMinutes - 1) {
                val prev = minuteStages[i-1]
                val curr = minuteStages[i]
                val next = minuteStages[i+1]
                smoothedStages[i] = if (prev == next) prev else curr
            } else {
                smoothedStages[i] = minuteStages[i]
            }
        }

        smoothedStages.forEach { stage ->
            when (stage) {
                0 -> awakeMinutes++
                1 -> lightMinutes++
                2 -> deepMinutes++
                3 -> remMinutes++
            }
        }

        val actualSleepMinutes = (totalBedMinutes - awakeMinutes).coerceAtLeast(0)
        
        // 1. Quantity Score (Max 50)
        // (Actual / Target) * 50
        val quantityRatio = actualSleepMinutes.toFloat() / targetSleepMinutes
        val scoreQuantity = (quantityRatio * 50).coerceAtMost(50f).roundToInt()

        // 2. Efficiency Score (Max 20)
        // (Actual / Bed) * 20
        // > 0.85 -> 20
        val efficiency = if (totalBedMinutes > 0) actualSleepMinutes.toFloat() / totalBedMinutes else 0f
        val scoreEfficiency = when {
            efficiency >= 0.85f -> 20f
            efficiency >= 0.70f -> (efficiency / 0.85f * 20f)
            else -> (efficiency / 0.70f * 10f)
        }.roundToInt()

        // 3. Deep Sleep Score (Max 20)
        // Target 13-23%
        val deepRatio = if (actualSleepMinutes > 0) deepMinutes.toFloat() / actualSleepMinutes else 0f
        
        // PRD 4.1 Improvement: Deep Sleep Scoring
        // Normal Range: 13-23% (Max Score)
        // Acceptable High: 23-28% (Recovery sign, minimal penalty)
        // High: > 28% (Minor penalty)
        // Low: < 13% (Penalty)
        
        val scoreDeep = when {
            deepRatio in 0.13..0.23 -> 20f
            deepRatio in 0.23..0.28 -> 19f // Minimal penalty (-1) for recovery sleep
            deepRatio > 0.28 -> {
                val penalty = ((deepRatio - 0.28f) * 20).coerceAtMost(3f)
                val finalPenalty = if (isPreviousDayDebtHigh) penalty * 0.5f else penalty
                20f - finalPenalty
            }
            deepRatio >= 0.10 -> (deepRatio / 0.13f * 20f)
            else -> (deepRatio / 0.10f * 10f)
        }.roundToInt()

        // 4. Continuity Score (Max 10)
        // Count stage changes back to Awake
        var awakenings = 0
        for (i in 1 until totalBedMinutes) {
            if (smoothedStages[i] == 0 && smoothedStages[i-1] != 0) awakenings++
        }
        val scoreContinuity = when {
            awakenings <= 1 -> 10f
            awakenings == 2 -> 7f
            awakenings == 3 -> 4f
            else -> 0f
        }.roundToInt()

        // 5. Penalties
        // Snoring: <30m 0, <60m -3, <120m -6, else -10
        val snoringPenalty = when {
            snoringMinutes < 30 -> 0f
            snoringMinutes < 60 -> 3f
            snoringMinutes < 120 -> 6f
            else -> 10f
        }
        
        // Noise: -0.5 per event, max -5
        val noisePenalty = (noiseEvents * 0.5f).coerceAtMost(5f)
        
        val scorePenalty = (snoringPenalty + noisePenalty).roundToInt()

        // Total
        val total = (scoreQuantity + scoreEfficiency + scoreDeep + scoreContinuity - scorePenalty).coerceIn(0, 100)

        return ScoreResult(
            totalScore = total,
            scoreQuantity = scoreQuantity,
            scoreEfficiency = scoreEfficiency,
            scoreDeep = scoreDeep,
            scoreContinuity = scoreContinuity,
            scorePenalty = scorePenalty,
            sleepEfficiencyPercent = (efficiency * 100).toInt(),
            deepSleepPercent = (deepRatio * 100).toInt(),
            actualSleepMinutes = actualSleepMinutes
        )
    }
}
