package com.japygo.shiftsleep.data.repository

import com.japygo.shiftsleep.data.local.dao.ScheduleDao
import com.japygo.shiftsleep.data.local.dao.SleepDao
import com.japygo.shiftsleep.data.local.dao.SleepDebtDao
import com.japygo.shiftsleep.data.local.dao.WorkTypeDao
import com.japygo.shiftsleep.data.local.entity.LogType
import com.japygo.shiftsleep.data.local.entity.SleepDebtHistoryEntity
import com.japygo.shiftsleep.data.local.entity.SleepLogEntity
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.domain.repository.SleepRepository
import com.japygo.shiftsleep.domain.util.SleepTargetCalculator
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.temporal.ChronoUnit
import javax.inject.Inject
import kotlin.math.max

class SleepRepositoryImpl @Inject constructor(
    private val sleepDao: SleepDao,
    private val sleepDebtDao: SleepDebtDao,
    private val scheduleDao: ScheduleDao,
    private val workTypeDao: WorkTypeDao
) : SleepRepository {
    override fun getAllSessions(): Flow<List<SleepSessionEntity>> {
        return sleepDao.getAllSessions()
    }

    override suspend fun getSessionById(id: Long): SleepSessionEntity? {
        return sleepDao.getSessionById(id)
    }

    override suspend fun getLastSession(): SleepSessionEntity? {
        return sleepDao.getLastSession()
    }

    override fun getLastSessionFlow(): Flow<SleepSessionEntity?> {
        return sleepDao.getLastSessionFlow()
    }

    override suspend fun getAverageSleepScore(startTime: LocalDateTime): Double? {
        return sleepDao.getAverageSleepScore(startTime)
    }

    override suspend fun getTotalSleepDebt(startTime: LocalDateTime): Long? {
        return sleepDao.getTotalSleepDebt(startTime)
    }

    override suspend fun getSessionLogs(sessionId: Long): List<SleepLogEntity> {
        return sleepDao.getLogsForSession(sessionId)
    }

    override suspend fun getRecentSessions(limit: Int): List<SleepSessionEntity> {
        return sleepDao.getRecentSessions(limit)
    }

    override suspend fun saveSession(
        startTime: LocalDateTime,
        endTime: LocalDateTime,
        logs: List<SleepLogEntity>,
        snoringMinutes: Int,
        noiseEvents: Int,
        scoreResult: com.japygo.shiftsleep.domain.util.SleepScoreCalculator.ScoreResult,
        targetSleepMinutes: Int,
        sleepType: String,
        interruptionReason: String?
    ): Long {
        val durationMinutes = ChronoUnit.MINUTES.between(startTime, endTime)
        
        val entity = SleepSessionEntity(
            startTime = startTime,
            endTime = endTime,
            sleepScore = scoreResult.totalScore, // Note: Domain result uses totalScore
            durationMinutes = durationMinutes,
            targetSleepMinutes = targetSleepMinutes,
            snoringMinutes = snoringMinutes,
            noiseEvents = noiseEvents,
            scoreQuantity = scoreResult.scoreQuantity,
            scoreEfficiency = scoreResult.scoreEfficiency,
            scoreDeep = scoreResult.scoreDeep,
            scoreContinuity = scoreResult.scoreContinuity,
            scorePenalty = scoreResult.scorePenalty,
            sleepType = sleepType,
            interruptionReason = interruptionReason
        )
        // insertSessionWithLogs handles 'copy(sessionId = ...)' logic inside transaction.
        sleepDao.insertSessionWithLogs(entity, logs)
        return 0 // Dao doesn't return ID from transaction easily
    }

    override suspend fun deleteAllSessions() {
        sleepDao.deleteAllSessions()
    }

    override suspend fun deleteSessionsOlderThan(months: Int) {
        val threshold = LocalDateTime.now().minusMonths(months.toLong())
        sleepDao.deleteSessionsBefore(threshold)
    }

    override suspend fun saveDebtHistory(
        date: LocalDate,
        cumulativeDebtMinutes: Int,
        dailyChangeMinutes: Int,
        consecutiveLowSleepDays: Int
    ) {
        sleepDebtDao.insert(
            SleepDebtHistoryEntity(
                date = date,
                cumulativeDebtMinutes = cumulativeDebtMinutes,
                dailyChangeMinutes = dailyChangeMinutes,
                consecutiveLowSleepDays = consecutiveLowSleepDays
            )
        )
    }

    override suspend fun getYesterdayDebtMinutes(): Int? {
        val yesterday = LocalDate.now().minusDays(1)
        return sleepDebtDao.getByDate(yesterday)?.cumulativeDebtMinutes
    }

    override suspend fun getDebtHistorySince(startDate: LocalDate): Flow<List<SleepDebtHistoryEntity>> {
        return sleepDebtDao.getHistorySince(startDate)
    }

    override suspend fun getMaxConsecutiveLowSleepDays(startDate: LocalDate): Int? {
        return sleepDebtDao.getMaxConsecutiveLowSleepDays(startDate)
    }
}
