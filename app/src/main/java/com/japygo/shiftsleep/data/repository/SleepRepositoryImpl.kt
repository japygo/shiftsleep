package com.japygo.shiftsleep.data.repository

import com.japygo.shiftsleep.data.local.dao.ScheduleDao
import com.japygo.shiftsleep.data.local.dao.SleepDao
import com.japygo.shiftsleep.data.local.dao.WorkTypeDao
import com.japygo.shiftsleep.data.local.entity.LogType
import com.japygo.shiftsleep.data.local.entity.SleepLogEntity
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.domain.repository.SleepRepository
import com.japygo.shiftsleep.domain.util.SleepTargetCalculator
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.max

class SleepRepositoryImpl @Inject constructor(
    private val sleepDao: SleepDao,
    private val scheduleDao: ScheduleDao,
    private val workTypeDao: WorkTypeDao
) : SleepRepository {
    override fun getAllSessions(): Flow<List<SleepSessionEntity>> {
        return sleepDao.getAllSessions()
    }

    override suspend fun getSessionById(id: Long): SleepSessionEntity? {
        return sleepDao.getSessionById(id)
    }

    override suspend fun saveSession(
        startTime: LocalDateTime,
        endTime: LocalDateTime,
        logs: List<SleepLogEntity>
    ): Long {
        val durationMinutes = ChronoUnit.MINUTES.between(startTime, endTime)
        
        // Dynamic Target Calculation
        // 1. Determine relevant schedule date (Yesterday if sleep starts before noon)
        val scheduleDate = if (startTime.hour < 12) {
            startTime.toLocalDate().minusDays(1)
        } else {
            startTime.toLocalDate()
        }
        
        // 2. Fetch Schedule and WorkType
        val schedule = scheduleDao.getScheduleByDate(scheduleDate.toString())
        val workType = schedule?.let { workTypeDao.getWorkTypeById(it.workTypeId) }
        
        // 3. Calculate Target Window & Duration
        val targetWindow = SleepTargetCalculator.calculateTargetSleepWindow(workType, scheduleDate)
        val targetDurationMinutes = ChronoUnit.MINUTES.between(targetWindow.start, targetWindow.endInclusive)
        
        val score = calculateSleepScore(durationMinutes, targetDurationMinutes, logs)
        
        val session = SleepSessionEntity(
            startTime = startTime,
            endTime = endTime,
            sleepScore = score,
            durationMinutes = durationMinutes
        )
        // insertSessionWithLogs handles 'copy(sessionId = ...)' logic inside transaction.
        sleepDao.insertSessionWithLogs(session, logs)
        return 0 // Dao doesn't return ID from transaction easily
    }

    private fun calculateSleepScore(
        actualDurationMinutes: Long, 
        targetDurationMinutes: Long, 
        logs: List<SleepLogEntity>
    ): Int {
        var score = 100
        
        // 1. Duration Penalty (50 pts max weight usually, here simplified penalty model)
        // Standard: 50pts for Quantity.
        // Let's adopt PRD's formula-ish: 
        // Score = (Qty 50) + (Eff 20) + (Deep 20) + (Cont 10) - Penalty
        // Since we don't have Efficiency/Deep/Continuity fully tracked yet (just logs),
        // we keep the simplified penalty model but adjust it to be consistent with the 8h target.
        
        val ratio = actualDurationMinutes.toFloat() / targetDurationMinutes
        // If < 100%, deduct. 
        if (ratio < 1.0f) {
            // E.g. 6h / 8h = 0.75.   Missing 25%.
            // Deduct proportional to missing amount?
            // If we assume baseline 100, and Quantity is worth 50.
            // Missing 100% of sleep = -50? 
            // Lets stick to previous simple logic: difference in hours.
            
            // Previous: if < 300 (5h), -20.
            // New: proportional deduction.
            val missingMinutes = targetDurationMinutes - actualDurationMinutes
            val penalty = (missingMinutes / 60) * 10 // -10 pts per missing hour
            score -= penalty.toInt()
        }
        
        // 2. Fragmented Sleep / Noise Penalty
        val noiseEvents = logs.count { it.type == LogType.AUDIO && it.label == "Snoring" }
        // Deduct 1 point per snoring event (capped at 30)
        score -= (noiseEvents * 1).coerceAtMost(30)
        
        // 3. Movement Penalty
        val meaningfulMovements = logs.count { it.type == LogType.MOVEMENT && it.value > 1.2f } // 1.2G threshold example
        score -= (meaningfulMovements * 2).coerceAtMost(30)
        
        return max(0, score)
    }
}
