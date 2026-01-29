package com.japygo.shiftsleep.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import java.time.LocalDate

@Entity(tableName = "sleep_debt_history")
data class SleepDebtHistoryEntity(
    @PrimaryKey val date: LocalDate,
    @ColumnInfo(name = "cumulative_debt_minutes") val cumulativeDebtMinutes: Int,
    @ColumnInfo(name = "daily_change_minutes") val dailyChangeMinutes: Int,
    @ColumnInfo(name = "consecutive_low_sleep_days") val consecutiveLowSleepDays: Int = 0
)
