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
    
    @Query("DELETE FROM schedules WHERE id = :id")
    suspend fun deleteScheduleById(id: Long)

    @Query("DELETE FROM schedules WHERE date = :date")
    suspend fun deleteSchedulesByDate(date: String)

    @Query("SELECT * FROM schedules WHERE date = :date")
    suspend fun getSchedulesByDate(date: String): List<ScheduleEntity>

    @Query("UPDATE schedules SET targetBedtime = :bedtime, targetWaketime = :waketime WHERE date = :date")
    suspend fun updateTargetTimes(date: String, bedtime: java.time.LocalDateTime?, waketime: java.time.LocalDateTime?)

    @Query("SELECT COUNT(*) FROM schedules WHERE workTypeId = :workTypeId AND date >= :currentDate")
    suspend fun countFutureUsage(workTypeId: Long, currentDate: String): Int

    @Query("SELECT COUNT(*) FROM schedules WHERE workTypeId = :workTypeId AND date < :currentDate")
    suspend fun countPastUsage(workTypeId: Long, currentDate: String): Int

    @Query("SELECT * FROM schedules WHERE workTypeId = :workTypeId AND date >= :currentDate")
    suspend fun getFutureSchedules(workTypeId: Long, currentDate: String): List<ScheduleEntity>

    @Query("UPDATE schedules SET workTypeId = :newWorkTypeId, workTypeName = :newName, workTypeColor = :newColor WHERE workTypeId = :oldWorkTypeId AND date >= :currentDate")
    suspend fun replaceFutureSchedules(oldWorkTypeId: Long, newWorkTypeId: Long, newName: String, newColor: Int, currentDate: String)
}
