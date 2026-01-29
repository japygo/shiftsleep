package com.japygo.shiftsleep.ui.feature.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.japygo.shiftsleep.data.local.entity.ScheduleEntity
import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.domain.repository.UserPreferencesRepository
import com.japygo.shiftsleep.domain.usecase.schedule.GetWorkTypesUseCase
import com.japygo.shiftsleep.domain.usecase.schedule.InitializeDefaultWorkTypesUseCase
import com.japygo.shiftsleep.domain.usecase.schedule.SaveScheduleUseCase
import com.japygo.shiftsleep.domain.util.SleepTargetCalculator
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import javax.inject.Inject

data class OnboardingRecommendation(
    val workDate: LocalDate,
    val workStartTime: java.time.LocalTime?,
    val recommendedBedtime: LocalDateTime,
    val recommendedWaketime: LocalDateTime
)

@HiltViewModel
class OnboardingViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val getWorkTypesUseCase: GetWorkTypesUseCase,
    private val saveScheduleUseCase: SaveScheduleUseCase,
    private val initializeDefaultWorkTypesUseCase: InitializeDefaultWorkTypesUseCase,
    private val sleepTargetCalculator: SleepTargetCalculator
) : ViewModel() {

    val workTypes: StateFlow<List<WorkTypeEntity>> = getWorkTypesUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    private val _recommendation = MutableStateFlow<OnboardingRecommendation?>(null)
    val recommendation = _recommendation.asStateFlow()

    init {
        viewModelScope.launch {
            initializeDefaultWorkTypesUseCase()
        }
    }

    fun calculateRecommendation(schedules: Map<LocalDate, WorkTypeEntity>) {
        viewModelScope.launch {
            val today = LocalDate.now()
            // Find the earliest scheduled work from today onwards
            val upcomingSchedule = schedules.entries
                .filter { !it.key.isBefore(today) }
                .minByOrNull { it.key }

            if (upcomingSchedule != null) {
                val (date, workType) = upcomingSchedule
                val window = sleepTargetCalculator.calculateTargetSleepWindow(listOf(workType), date)
                
                _recommendation.value = OnboardingRecommendation(
                    workDate = date,
                    workStartTime = workType.startTime,
                    recommendedBedtime = window.start,
                    recommendedWaketime = window.endInclusive
                )
            } else {
                // Fallback if no schedule entered for near future (should be guarded by UI but safely handling here)
                // Just recommend tonight's sleep assuming standard day
                val tonightVal = LocalDateTime.of(today, java.time.LocalTime.of(23, 0))
                _recommendation.value = OnboardingRecommendation(
                    workDate = today,
                    workStartTime = null,
                    recommendedBedtime = tonightVal,
                    recommendedWaketime = tonightVal.plusHours(8)
                )
            }
        }
    }

    fun saveInitialSchedules(schedules: Map<LocalDate, WorkTypeEntity>) {
        viewModelScope.launch {
            schedules.forEach { (date, workType) ->
                val window = sleepTargetCalculator.calculateTargetSleepWindow(listOf(workType), date)
                saveScheduleUseCase(
                    ScheduleEntity(
                        date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                        workTypeId = workType.id,
                        workTypeName = workType.name,
                        workTypeColor = workType.color,
                        targetBedtime = window.start,
                        targetWaketime = window.endInclusive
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
