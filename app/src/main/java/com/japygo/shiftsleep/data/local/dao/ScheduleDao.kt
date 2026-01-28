package com.japygo.shiftsleep.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.japygo.shiftsleep.data.local.entity.ScheduleEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ScheduleDao {
    @Query("SELECT * FROM schedules WHERE date BETWEEN :startDate AND :endDate")
    fun getSchedulesInRange(startDate: String, endDate: String): Flow<List<ScheduleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSchedule(schedule: ScheduleEntity)
    
    @Query("DELETE FROM schedules WHERE date = :date")
    suspend fun deleteSchedule(date: String)

    @Query("SELECT * FROM schedules WHERE date = :date")
    suspend fun getScheduleByDate(date: String): ScheduleEntity?

    @Query("UPDATE schedules SET targetBedtime = :bedtime, targetWaketime = :waketime WHERE date = :date")
    suspend fun updateTargetTimes(date: String, bedtime: java.time.LocalDateTime?, waketime: java.time.LocalDateTime?)
}
