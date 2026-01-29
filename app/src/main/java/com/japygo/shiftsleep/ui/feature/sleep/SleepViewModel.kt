package com.japygo.shiftsleep.ui.feature.sleep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.japygo.shiftsleep.domain.usecase.sleep.ObserveTrackingStateUseCase
import com.japygo.shiftsleep.domain.usecase.sleep.ToggleSleepTrackingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.asStateFlow
import javax.inject.Inject
import kotlinx.coroutines.launch

@HiltViewModel
class SleepViewModel @Inject constructor(
    private val toggleSleepTrackingUseCase: ToggleSleepTrackingUseCase,
    private val observeTrackingStateUseCase: ObserveTrackingStateUseCase,
    private val scheduleRepository: com.japygo.shiftsleep.domain.repository.ScheduleRepository,
    private val sleepTargetCalculator: com.japygo.shiftsleep.domain.util.SleepTargetCalculator
) : ViewModel() {
    
    private val _showInterruptionDialog = kotlinx.coroutines.flow.MutableStateFlow(false)
    val showInterruptionDialog = _showInterruptionDialog.asStateFlow()

    fun setShowInterruptionDialog(show: Boolean) {
        _showInterruptionDialog.value = show
    }

    val isTracking: StateFlow<Boolean> = observeTrackingStateUseCase.isTracking
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val currentDecibel: StateFlow<Float> = observeTrackingStateUseCase.currentDecibel
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    fun toggleTracking(enable: Boolean) {
        viewModelScope.launch {
            if (enable) {
                // Calculate Target
                val now = java.time.LocalDateTime.now()
                val today = now.toLocalDate()
                val tomorrow = today.plusDays(1)
                
                var targetWindow = getTargetWindow(today)
                if (targetWindow == null || targetWindow.endInclusive.isBefore(now)) {
                    targetWindow = getTargetWindow(tomorrow)
                }
                
                val wakeUpTime = targetWindow?.endInclusive
                toggleSleepTrackingUseCase(true, wakeUpTime)
            } else {
                toggleSleepTrackingUseCase(false)
            }
        }
    }

    fun stopTracking(reasonCode: String? = null) {
        viewModelScope.launch {
            val reason = com.japygo.shiftsleep.domain.model.InterruptionReason.fromCode(reasonCode)
            toggleSleepTrackingUseCase(false, reason = reason)
            _showInterruptionDialog.value = false
        }
    }
    
    private suspend fun getTargetWindow(date: java.time.LocalDate): ClosedRange<java.time.LocalDateTime>? {
        val schedules = scheduleRepository.getSchedulesByDate(date)
        val workTypes = schedules.mapNotNull { scheduleRepository.getWorkTypeById(it.workTypeId) }
        return sleepTargetCalculator.calculateTargetSleepWindow(workTypes, date)
    }
}
