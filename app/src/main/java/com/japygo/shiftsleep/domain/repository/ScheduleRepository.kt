package com.japygo.shiftsleep.domain.repository

import com.japygo.shiftsleep.data.local.entity.ScheduleEntity
import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

interface ScheduleRepository {
    fun getAllWorkTypes(): Flow<List<WorkTypeEntity>>
    suspend fun insertWorkType(workType: WorkTypeEntity)
    suspend fun deleteWorkType(workType: WorkTypeEntity)
    
    fun getSchedulesInRange(startDate: LocalDate, endDate: LocalDate): Flow<List<ScheduleEntity>>
    suspend fun insertSchedule(schedule: ScheduleEntity)
    suspend fun deleteScheduleById(id: Long)
    suspend fun deleteSchedulesByDate(date: LocalDate)
    suspend fun getSchedulesByDate(date: LocalDate): List<ScheduleEntity>
    suspend fun getWorkTypeById(id: Long): WorkTypeEntity?
    suspend fun updateScheduleTimes(date: LocalDate, targetBedtime: java.time.LocalDateTime?, targetWaketime: java.time.LocalDateTime?)

    suspend fun countFutureUsage(workTypeId: Long, currentDate: LocalDate): Int
    suspend fun countPastUsage(workTypeId: Long, currentDate: LocalDate): Int
    suspend fun getFutureSchedules(workTypeId: Long, currentDate: LocalDate): List<ScheduleEntity>
    suspend fun replaceFutureSchedules(oldWorkTypeId: Long, newWorkType: WorkTypeEntity, currentDate: LocalDate)
}
