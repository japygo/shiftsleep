package com.japygo.shiftsleep.data.repository

import com.japygo.shiftsleep.data.local.dao.SleepDao
import com.japygo.shiftsleep.data.local.entity.LogType
import com.japygo.shiftsleep.data.local.entity.SleepLogEntity
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.domain.repository.SleepRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.max

class SleepRepositoryImpl @Inject constructor(
    private val sleepDao: SleepDao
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
        val score = calculateSleepScore(durationMinutes, logs)
        
        val session = SleepSessionEntity(
            startTime = startTime,
            endTime = endTime,
            sleepScore = score,
            durationMinutes = durationMinutes
        )
        // insertSessionWithLogs requires Log entities to already have valid data, 
        // but session ID is generated on insert. 
        // SleepDao.insertSessionWithLogs handles 'copy(sessionId = ...)' logic inside transaction.
        sleepDao.insertSessionWithLogs(session, logs)
        return 0 // Dao doesn't return ID from transaction easily, MVP ignore for now or fix Dao
    }

    private fun calculateSleepScore(durationMinutes: Long, logs: List<SleepLogEntity>): Int {
        var score = 100
        
        // 1. Duration Penalty (Ideal: 7-9 hours = 420-540 mins)
        // Simple logic: if < 5 hours, penalty
        if (durationMinutes < 300) {
            score -= 20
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
