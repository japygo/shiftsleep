package com.japygo.shiftsleep.di

import android.content.Context
import androidx.room.Room
import com.japygo.shiftsleep.data.local.AppDatabase
import com.japygo.shiftsleep.data.local.dao.ScheduleDao
import com.japygo.shiftsleep.data.local.dao.SleepDao
import com.japygo.shiftsleep.data.local.dao.SleepDebtDao
import com.japygo.shiftsleep.data.local.dao.WorkTypeDao
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "shift_sleep_db"
        ).fallbackToDestructiveMigration()
        .build()
    }

    @Provides
    fun provideWorkTypeDao(database: AppDatabase): WorkTypeDao {
        return database.workTypeDao()
    }

    @Provides
    fun provideScheduleDao(database: AppDatabase): ScheduleDao {
        return database.scheduleDao()
    }

    @Provides
    fun provideSleepDao(database: AppDatabase): SleepDao {
        return database.sleepDao()
    }

    @Provides
    fun provideSleepDebtDao(database: AppDatabase): SleepDebtDao {
        return database.sleepDebtDao()
    }
}
