package com.japygo.shiftsleep.di

import com.japygo.shiftsleep.data.controller.SleepTrackingControllerImpl
import com.japygo.shiftsleep.domain.controller.SleepTrackingController
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
abstract class ControllerModule {

    @Binds
    @Singleton
    abstract fun bindSleepTrackingController(
        impl: SleepTrackingControllerImpl
    ): SleepTrackingController
}
