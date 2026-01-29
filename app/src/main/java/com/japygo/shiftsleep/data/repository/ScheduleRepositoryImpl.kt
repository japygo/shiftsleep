package com.japygo.shiftsleep.data.repository

import com.japygo.shiftsleep.data.local.dao.ScheduleDao
import com.japygo.shiftsleep.data.local.dao.WorkTypeDao
import com.japygo.shiftsleep.data.local.entity.ScheduleEntity
import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

class ScheduleRepositoryImpl @Inject constructor(
    private val workTypeDao: WorkTypeDao,
    private val scheduleDao: ScheduleDao
) : ScheduleRepository {

    private val dateFormatter = DateTimeFormatter.ISO_LOCAL_DATE

    override fun getAllWorkTypes(): Flow<List<WorkTypeEntity>> {
        return workTypeDao.getAllWorkTypes()
    }

    override suspend fun insertWorkType(workType: WorkTypeEntity) {
        workTypeDao.insertWorkType(workType)
    }

    override suspend fun deleteWorkType(workType: WorkTypeEntity) {
        workTypeDao.deleteWorkType(workType)
    }

    override fun getSchedulesInRange(
        startDate: LocalDate,
        endDate: LocalDate
    ): Flow<List<ScheduleEntity>> {
        return scheduleDao.getSchedulesInRange(
            startDate.format(dateFormatter),
            endDate.format(dateFormatter)
        )
    }

    override suspend fun insertSchedule(schedule: ScheduleEntity) {
        scheduleDao.insertSchedule(schedule)
    }

    override suspend fun deleteScheduleById(id: Long) {
        scheduleDao.deleteScheduleById(id)
    }

    override suspend fun deleteSchedulesByDate(date: LocalDate) {
        scheduleDao.deleteSchedulesByDate(date.format(dateFormatter))
    }

    override suspend fun getSchedulesByDate(date: LocalDate): List<ScheduleEntity> {
        return scheduleDao.getSchedulesByDate(date.format(dateFormatter))
    }

    override suspend fun getWorkTypeById(id: Long): WorkTypeEntity? {
        return workTypeDao.getWorkTypeById(id)
    }

    override suspend fun updateScheduleTimes(
        date: LocalDate,
        targetBedtime: java.time.LocalDateTime?,
        targetWaketime: java.time.LocalDateTime?
    ) {
        scheduleDao.updateTargetTimes(date.format(dateFormatter), targetBedtime, targetWaketime)
    }

    override suspend fun countFutureUsage(workTypeId: Long, currentDate: LocalDate): Int {
        return scheduleDao.countFutureUsage(workTypeId, currentDate.format(dateFormatter))
    }

    override suspend fun countPastUsage(workTypeId: Long, currentDate: LocalDate): Int {
        return scheduleDao.countPastUsage(workTypeId, currentDate.format(dateFormatter))
    }

    override suspend fun getFutureSchedules(workTypeId: Long, currentDate: LocalDate): List<ScheduleEntity> {
        return scheduleDao.getFutureSchedules(workTypeId, currentDate.format(dateFormatter))
    }

    override suspend fun replaceFutureSchedules(oldWorkTypeId: Long, newWorkType: WorkTypeEntity, currentDate: LocalDate) {
        scheduleDao.replaceFutureSchedules(
            oldWorkTypeId,
            newWorkType.id,
            newWorkType.name,
            newWorkType.color,
            currentDate.format(dateFormatter)
        )
    }
}
