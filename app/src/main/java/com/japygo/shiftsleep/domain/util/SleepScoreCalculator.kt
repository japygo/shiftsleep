package com.japygo.shiftsleep.domain.util

import com.japygo.shiftsleep.data.local.entity.LogType
import com.japygo.shiftsleep.data.local.entity.SleepLogEntity
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.roundToInt

class SleepScoreCalculator @Inject constructor() {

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
        targetSleepMinutes: Int = 480 // 8 hours default
    ): ScoreResult {
        val totalBedMinutes = ChronoUnit.MINUTES.between(startTime, endTime).toInt().coerceAtLeast(1)
        
        // 1. Analyze Logs to determine Wake/Deep periods
        // Simplified Logic for MVP:
        // - Movement logs > Threshold count as "Awake/Restless"
        // - No logs for X minutes? Deep sleep? 
        // - This is an approximation since we don't have full continuous sensor data logging.
        
        // Let's assume:
        // - Each movement log > 1.2 magnitude implies ~1 minute of "not deep" or "awake".
        // - If movement is *very* high (> 3.0), count as awake/interruption.
        
        val movementLogs = logs.filter { it.type == LogType.MOVEMENT }
        val highMovementCount = movementLogs.count { it.value > 1.2f }
        val veryHighMovementCount = movementLogs.count { it.value > 2.5f } // Proxy for WakeUp
        
        // Estimate Awake Time: High movements * 1 minute (rough)
        val estimatedAwakeMinutes = highMovementCount * 1 
        val actualSleepMinutes = (totalBedMinutes - estimatedAwakeMinutes).coerceAtLeast(0)
        
        // Estimate Deep Sleep: 
        // Total Time - (Movement Minutes * Factor) - (Snoring Minutes)
        // This is tricky without continuous sampling. 
        // Let's rely on "Continuity" of silence/stillness.
        // For MVP: Assume 20% is deep by default, reduce based on movement density.
        // Or: 100% - (Awake%) - (Light%)
        // Let's use a simpler heuristic based on PRD:
        // Estimate Deep Sleep - Refined Heuristic (PRD 2.3 / Cole et al. 1992 principles)
        // Deep Sleep is characterized by very low movement (< 0.05g).
        // Our logs capture movements > 1.2 magnitude. 
        // Absence of logs implies stillness (likely Deep or Light).
        
        // Revised Logic:
        // Base Deep Sleep Cap: 20-25% (Typical healthy adult).
        // Penalize heavily for "High" movements (> 2.5), reducing deep sleep potential blocks.
        // Penalize moderately for "Medium" movements (> 1.2).
        
        val deepSleepBaseRatio = 0.22f // Target ~22%
        
        // Calculate a "Disruption Factor"
        // If density is high, Deep Sleep becomes impossible.
        // Penalty = (movementCount * 1.5 mins) / totalMinutes
        val disruptionPenalty = (highMovementCount * 1.5f + veryHighMovementCount * 3.0f) / totalBedMinutes
        
        // Remaining capacity for Deep Sleep
        val deepSleepRatio = (deepSleepBaseRatio - disruptionPenalty).coerceIn(0.05f, 0.25f)
        val deepSleepMinutes = (totalBedMinutes * deepSleepRatio).toInt()
        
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
        val deepRatio = if (actualSleepMinutes > 0) deepSleepMinutes.toFloat() / actualSleepMinutes else 0f
        
        // PRD 4.1 Improvement: Deep Sleep Scoring
        // Normal Range: 13-23% (Max Score)
        // Acceptable High: 23-28% (Recovery sign, minimal penalty)
        // High: > 28% (Minor penalty)
        // Low: < 13% (Penalty)
        
        val scoreDeep = when {
            deepRatio in 0.13..0.23 -> 20f
            deepRatio in 0.23..0.28 -> 19f // Minimal penalty (-1) for recovery sleep
            deepRatio > 0.28 -> {
                val excess = deepRatio - 0.28f
                // Max 3 points penalty for being excessively deep (sleep inertia risk)
                20f - (excess * 20).coerceAtMost(3f)
            }
            deepRatio >= 0.10 -> (deepRatio / 0.13f * 20f)
            else -> (deepRatio / 0.10f * 10f)
        }.roundToInt()

        // 4. Continuity Score (Max 10)
        // Wake ups (Very high movement clusters)
        // Simple cluster logic: if logs are close together, count as 1 event.
        // For MVP, just use raw very high movement logs as "events" but capped.
        // Ideally we'd group them. Let's use veryHighMovementCount / 5 as approximation of "Events".
        val wakeUpEvents = (veryHighMovementCount / 5).coerceAtLeast(0)
        val scoreContinuity = when {
            wakeUpEvents <= 1 -> 10f
            wakeUpEvents == 2 -> 7f
            wakeUpEvents == 3 -> 4f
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
