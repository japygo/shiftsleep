package com.japygo.shiftsleep.di

import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import com.japygo.shiftsleep.domain.usecase.schedule.*
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.components.ViewModelComponent
import dagger.hilt.android.scopes.ViewModelScoped

@Module
@InstallIn(ViewModelComponent::class)
object UseCaseModule {

    @Provides
    @ViewModelScoped
    fun provideGetWorkTypesUseCase(repository: ScheduleRepository): GetWorkTypesUseCase {
        return GetWorkTypesUseCase(repository)
    }

    @Provides
    @ViewModelScoped
    fun provideAddWorkTypeUseCase(repository: ScheduleRepository): AddWorkTypeUseCase {
        return AddWorkTypeUseCase(repository)
    }

    @Provides
    @ViewModelScoped
    fun provideGetSchedulesUseCase(repository: ScheduleRepository): GetSchedulesUseCase {
        return GetSchedulesUseCase(repository)
    }

    @Provides
    @ViewModelScoped
    fun provideSaveScheduleUseCase(repository: ScheduleRepository): SaveScheduleUseCase {
        return SaveScheduleUseCase(repository)
    }

    @Provides
    @ViewModelScoped
    fun provideInitializeDefaultWorkTypesUseCase(repository: ScheduleRepository): InitializeDefaultWorkTypesUseCase {
        return InitializeDefaultWorkTypesUseCase(repository)
    }
    
    @Provides
    @ViewModelScoped
    fun provideCalculateSleepTimeUseCase(): CalculateSleepTimeUseCase {
        return CalculateSleepTimeUseCase()
    }

    @Provides
    @ViewModelScoped
    fun provideToggleSleepTrackingUseCase(
        controller: com.japygo.shiftsleep.domain.controller.SleepTrackingController,
        userPreferencesRepository: com.japygo.shiftsleep.domain.repository.UserPreferencesRepository
    ): com.japygo.shiftsleep.domain.usecase.sleep.ToggleSleepTrackingUseCase {
        return com.japygo.shiftsleep.domain.usecase.sleep.ToggleSleepTrackingUseCase(controller, userPreferencesRepository)
    }

    @Provides
    @ViewModelScoped
    fun provideObserveTrackingStateUseCase(controller: com.japygo.shiftsleep.domain.controller.SleepTrackingController): com.japygo.shiftsleep.domain.usecase.sleep.ObserveTrackingStateUseCase {
        return com.japygo.shiftsleep.domain.usecase.sleep.ObserveTrackingStateUseCase(controller)
    }
}
