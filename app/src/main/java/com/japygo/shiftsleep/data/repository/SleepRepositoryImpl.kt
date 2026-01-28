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
        logs: List<SleepLogEntity>,
        snoringMinutes: Int,
        noiseEvents: Int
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
        
        val scoreResult = calculateSleepScore(durationMinutes, targetDurationMinutes, logs, snoringMinutes, noiseEvents)
        
        val entity = SleepSessionEntity(
            startTime = startTime,
            endTime = endTime,
            sleepScore = scoreResult.total,
            durationMinutes = durationMinutes,
            snoringMinutes = snoringMinutes,
            noiseEvents = noiseEvents,
            scoreQuantity = scoreResult.qty,
            scoreEfficiency = scoreResult.eff,
            scoreDeep = scoreResult.deep,
            scoreContinuity = scoreResult.cont,
            scorePenalty = scoreResult.penalty
        )
        // insertSessionWithLogs handles 'copy(sessionId = ...)' logic inside transaction.
        sleepDao.insertSessionWithLogs(entity, logs)
        return 0 // Dao doesn't return ID from transaction easily
    }

    private fun calculateSleepScore(
        actualDurationMinutes: Long, 
        targetDurationMinutes: Long, 
        logs: List<SleepLogEntity>,
        snoringMinutes: Int,
        noiseEvents: Int
    ): ScoreResult {
        // 1. Pre-process logs into minute-by-minute activity
        val movementMap = mutableMapOf<Long, Float>()
        logs.filter { it.type == LogType.MOVEMENT }.forEach { log ->
            val offset = ChronoUnit.MINUTES.between(logs.firstOrNull()?.timestamp ?: log.timestamp, log.timestamp)
            val currentMax = movementMap.getOrDefault(offset, 0f)
            if (log.value > currentMax) movementMap[offset] = log.value
        }

        // 2. Classify Sleep Stages
        var deepMinutes = 0
        var awakeMinutes = 0
        var wakeUpCount = 0
        var isAwake = false
        
        for (i in 0 until actualDurationMinutes) {
            val movement = movementMap.getOrDefault(i, 0f)
            if (movement > 1.5f) {
                awakeMinutes++
                if (!isAwake) { wakeUpCount++; isAwake = true }
            } else if (movement > 0.8f) {
                isAwake = false
            } else {
                deepMinutes++
                isAwake = false
            }
        }
        val sleepMinutes = actualDurationMinutes - awakeMinutes

        // ① Quantity (50pts)
        val scoreQty = if (targetDurationMinutes > 0) {
            val ratio = sleepMinutes.toFloat() / targetDurationMinutes
            (ratio * 50).coerceAtMost(50f).toInt()
        } else 50
        
        // ② Efficiency (20pts)
        val efficiency = if (actualDurationMinutes > 0) sleepMinutes.toFloat() / actualDurationMinutes else 1f
        val scoreEff = when {
            efficiency >= 0.85 -> 20f
            efficiency >= 0.70 -> (efficiency / 0.85 * 20)
            else -> (efficiency / 0.70 * 10)
        }.toInt()
        
        // ③ Deep Sleep (20pts)
        val deepRatio = if (sleepMinutes > 0) deepMinutes.toFloat() / sleepMinutes else 0f
        val scoreDeep = when {
            deepRatio in 0.13..0.23 -> 20f
            deepRatio > 0.23 -> (20f - (deepRatio - 0.23) * 50).coerceAtLeast(15.0).toFloat()
            deepRatio >= 0.10 -> (deepRatio / 0.13 * 20).toFloat()
            else -> (deepRatio / 0.10 * 10).toFloat()
        }.toInt()
        
        // ④ Continuity (10pts)
        val scoreCont = when {
            wakeUpCount <= 1 -> 10
            wakeUpCount == 2 -> 7
            wakeUpCount == 3 -> 4
            else -> 0
        }
        
        // ⑤ Penalty
        val snoringPenalty = when {
            snoringMinutes < 30 -> 0f
            snoringMinutes < 60 -> 3f
            snoringMinutes < 120 -> 6f
            else -> 10f
        }
        val noisePenalty = (noiseEvents * 0.5f).coerceAtMost(5f)
        val scorePenalty = (snoringPenalty + noisePenalty).toInt()
        
        return ScoreResult(scoreQty, scoreEff, scoreDeep, scoreCont, scorePenalty)
    }

    data class ScoreResult(
        val qty: Int, val eff: Int, val deep: Int, val cont: Int, val penalty: Int, 
        val total: Int = max(0, qty + eff + deep + cont - penalty)
    )
}
