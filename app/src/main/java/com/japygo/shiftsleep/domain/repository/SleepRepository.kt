package com.japygo.shiftsleep.domain.repository

import com.japygo.shiftsleep.data.local.entity.SleepLogEntity
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDateTime

interface SleepRepository {
    fun getAllSessions(): Flow<List<SleepSessionEntity>>
    suspend fun getSessionById(id: Long): SleepSessionEntity?
    suspend fun getLastSession(): SleepSessionEntity?
    fun getLastSessionFlow(): Flow<SleepSessionEntity?>
    suspend fun getRecentSessions(limit: Int): List<SleepSessionEntity>
    suspend fun saveSession(
        startTime: LocalDateTime,
        endTime: LocalDateTime,
        logs: List<SleepLogEntity>,
        snoringMinutes: Int = 0,
        noiseEvents: Int = 0,
        scoreResult: com.japygo.shiftsleep.domain.util.SleepScoreCalculator.ScoreResult,
        targetSleepMinutes: Int,
        sleepType: String = "NORMAL",
        interruptionReason: String? = null
    ): Long

    suspend fun getAverageSleepScore(startTime: LocalDateTime): Double?
    suspend fun getTotalSleepDebt(startTime: LocalDateTime): Long?
    suspend fun getSessionLogs(sessionId: Long): List<SleepLogEntity>
    suspend fun deleteAllSessions()
    suspend fun deleteSessionsOlderThan(months: Int)

    suspend fun saveDebtHistory(
        date: java.time.LocalDate,
        cumulativeDebtMinutes: Int,
        dailyChangeMinutes: Int,
        consecutiveLowSleepDays: Int
    )
    suspend fun getYesterdayDebtMinutes(): Int?
    suspend fun getDebtHistorySince(startDate: java.time.LocalDate): kotlinx.coroutines.flow.Flow<List<com.japygo.shiftsleep.data.local.entity.SleepDebtHistoryEntity>>
    suspend fun getMaxConsecutiveLowSleepDays(startDate: java.time.LocalDate): Int?
}
