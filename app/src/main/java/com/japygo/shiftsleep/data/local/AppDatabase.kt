package com.japygo.shiftsleep.data.local

import androidx.room.*
import com.japygo.shiftsleep.data.local.dao.ScheduleDao
import com.japygo.shiftsleep.data.local.dao.SleepDao
import com.japygo.shiftsleep.data.local.dao.SleepDebtDao
import com.japygo.shiftsleep.data.local.dao.WorkTypeDao
import com.japygo.shiftsleep.data.local.entity.ScheduleEntity
import com.japygo.shiftsleep.data.local.entity.SleepDebtHistoryEntity
import com.japygo.shiftsleep.data.local.entity.SleepLogEntity
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity

@Database(
    entities = [
        WorkTypeEntity::class,
        ScheduleEntity::class,
        SleepSessionEntity::class,
        SleepLogEntity::class,
        SleepDebtHistoryEntity::class
    ],
    version = 1,
    exportSchema = true
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workTypeDao(): WorkTypeDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun sleepDao(): SleepDao
    abstract fun sleepDebtDao(): SleepDebtDao
}
