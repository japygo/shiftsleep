package com.japygo.shiftsleep.data.local

import androidx.room.Database
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import com.japygo.shiftsleep.data.local.dao.ScheduleDao
import com.japygo.shiftsleep.data.local.dao.SleepDao
import com.japygo.shiftsleep.data.local.dao.WorkTypeDao
import com.japygo.shiftsleep.data.local.entity.ScheduleEntity
import com.japygo.shiftsleep.data.local.entity.SleepLogEntity
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity

@Database(
    entities = [
        WorkTypeEntity::class, 
        ScheduleEntity::class, 
        SleepSessionEntity::class,
        SleepLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
@TypeConverters(Converters::class)
abstract class AppDatabase : RoomDatabase() {
    abstract fun workTypeDao(): WorkTypeDao
    abstract fun scheduleDao(): ScheduleDao
    abstract fun sleepDao(): SleepDao
}
