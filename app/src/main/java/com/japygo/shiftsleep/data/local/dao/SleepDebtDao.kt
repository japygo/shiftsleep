package com.japygo.shiftsleep.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.japygo.shiftsleep.data.local.entity.SleepDebtHistoryEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

@Dao
interface SleepDebtDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(entity: SleepDebtHistoryEntity)

    @Query("SELECT * FROM sleep_debt_history WHERE date = :date")
    suspend fun getByDate(date: LocalDate): SleepDebtHistoryEntity?

    @Query("SELECT * FROM sleep_debt_history ORDER BY date DESC LIMIT 1")
    suspend fun getLatest(): SleepDebtHistoryEntity?

    @Query("SELECT * FROM sleep_debt_history ORDER BY date DESC LIMIT :days")
    fun getRecentHistory(days: Int): Flow<List<SleepDebtHistoryEntity>>

    @Query("SELECT * FROM sleep_debt_history WHERE date >= :startDate ORDER BY date ASC")
    fun getHistorySince(startDate: LocalDate): Flow<List<SleepDebtHistoryEntity>>

    @Query("SELECT AVG(cumulative_debt_minutes) FROM sleep_debt_history WHERE date >= :startDate")
    suspend fun getAverageDebtSince(startDate: LocalDate): Double?

    @Query("SELECT MAX(consecutive_low_sleep_days) FROM sleep_debt_history WHERE date >= :startDate")
    suspend fun getMaxConsecutiveLowSleepDays(startDate: LocalDate): Int?
}
