package com.japygo.shiftsleep.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.japygo.shiftsleep.data.local.entity.SleepLogEntity
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface SleepDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: SleepSessionEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLogs(logs: List<SleepLogEntity>)

    @Query("SELECT * FROM sleep_sessions ORDER BY startTime DESC")
    fun getAllSessions(): Flow<List<SleepSessionEntity>>

    @Query("SELECT * FROM sleep_sessions WHERE id = :id")
    suspend fun getSessionById(id: Long): SleepSessionEntity?

    @Query("SELECT * FROM sleep_sessions ORDER BY endTime DESC LIMIT 1")
    suspend fun getLastSession(): SleepSessionEntity?

    @Query("SELECT * FROM sleep_sessions ORDER BY endTime DESC LIMIT 1")
    fun getLastSessionFlow(): Flow<SleepSessionEntity?>

    @Query("SELECT * FROM sleep_logs WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    suspend fun getLogsForSession(sessionId: Long): List<SleepLogEntity>
    
    @Transaction
    suspend fun insertSessionWithLogs(session: SleepSessionEntity, logs: List<SleepLogEntity>) {
        val sessionId = insertSession(session)
        val logsWithId = logs.map { it.copy(sessionId = sessionId) }
        insertLogs(logsWithId)
    }

    @Query("SELECT AVG(sleepScore) FROM sleep_sessions WHERE startTime >= :startTime")
    suspend fun getAverageSleepScore(startTime: java.time.LocalDateTime): Double?

    @Query("SELECT * FROM sleep_sessions ORDER BY endTime DESC LIMIT :limit")
    suspend fun getRecentSessions(limit: Int): List<SleepSessionEntity>

    @Query("SELECT SUM(targetSleepMinutes - durationMinutes) FROM sleep_sessions WHERE startTime >= :startTime")
    suspend fun getTotalSleepDebt(startTime: java.time.LocalDateTime): Long?

    @Query("DELETE FROM sleep_sessions")
    suspend fun deleteAllSessions()

    @Query("DELETE FROM sleep_sessions WHERE startTime < :threshold")
    suspend fun deleteSessionsBefore(threshold: java.time.LocalDateTime)
}
