package com.japygo.shiftsleep.ui.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.japygo.shiftsleep.data.local.entity.ScheduleEntity
import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.domain.repository.UserPreferencesRepository
import com.japygo.shiftsleep.domain.usecase.schedule.GetWorkTypesUseCase
import com.japygo.shiftsleep.domain.usecase.schedule.InitializeDefaultWorkTypesUseCase
import com.japygo.shiftsleep.domain.usecase.schedule.SaveScheduleUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val getWorkTypesUseCase: GetWorkTypesUseCase,
    private val saveScheduleUseCase: SaveScheduleUseCase,
    private val initializeDefaultWorkTypesUseCase: InitializeDefaultWorkTypesUseCase
) : ViewModel() {

    val workTypes: StateFlow<List<WorkTypeEntity>> = getWorkTypesUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            initializeDefaultWorkTypesUseCase()
        }
    }

    fun saveInitialSchedules(schedules: Map<LocalDate, WorkTypeEntity>) {
        viewModelScope.launch {
            schedules.forEach { (date, workType) ->
                saveScheduleUseCase(
                    ScheduleEntity(
                        date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                        workTypeId = workType.id,
                        workTypeName = workType.name,
                        workTypeColor = workType.color
                    )
                )
            }
        }
    }

    fun completeOnboarding() {
        viewModelScope.launch {
            userPreferencesRepository.setOnboardingCompleted(true)
        }
    }
}
