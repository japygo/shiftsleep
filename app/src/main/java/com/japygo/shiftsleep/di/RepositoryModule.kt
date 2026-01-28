package com.japygo.shiftsleep.di

import com.japygo.shiftsleep.data.repository.ScheduleRepositoryImpl
import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindScheduleRepository(
        scheduleRepositoryImpl: ScheduleRepositoryImpl
    ): ScheduleRepository

    @Binds
    @Singleton
    abstract fun bindSleepRepository(
        sleepRepositoryImpl: com.japygo.shiftsleep.data.repository.SleepRepositoryImpl
    ): com.japygo.shiftsleep.domain.repository.SleepRepository

    @Binds
    @Singleton
    abstract fun bindUserPreferencesRepository(
        userPreferencesRepositoryImpl: com.japygo.shiftsleep.data.repository.UserPreferencesRepositoryImpl
    ): com.japygo.shiftsleep.domain.repository.UserPreferencesRepository
}
