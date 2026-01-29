package com.japygo.shiftsleep.ui.feature.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import com.japygo.shiftsleep.data.local.entity.SleepLogEntity
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.domain.model.*
import com.japygo.shiftsleep.domain.usecase.*
import com.japygo.shiftsleep.domain.repository.*
import com.japygo.shiftsleep.domain.util.SleepTargetCalculator
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.Duration
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class SleepAnalysisViewModel @Inject constructor(
    private val savedStateHandle: androidx.lifecycle.SavedStateHandle,
    private val sleepRepository: SleepRepository,
    private val scheduleRepository: ScheduleRepository,
    private val napPrescriptionUseCase: NapPrescriptionUseCase,
    private val mainSleepAdjustmentUseCase: MainSleepAdjustmentUseCase,
    private val lightTherapyUseCase: LightTherapyUseCase,
    private val sleepTargetCalculator: SleepTargetCalculator
) : ViewModel() {

    private val _uiState = MutableStateFlow<SleepSessionUiState>(SleepSessionUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        val sessionId = savedStateHandle.get<Long>("sessionId")
        if (sessionId != null && sessionId != -1L) {
             loadSessionById(sessionId)
        } else {
             loadMostRecentSession()
        }
    }
    
    private fun loadSessionById(id: Long) {
        viewModelScope.launch {
             try {
                 val session = sleepRepository.getSessionById(id)
                 processSession(session)
             } catch (e: Exception) {
                 _uiState.value = SleepSessionUiState.Empty
             }
        }
    }

    private fun loadMostRecentSession() {
        viewModelScope.launch {
            try {
                val session = sleepRepository.getLastSession()
                processSession(session)
            } catch (e: Exception) {
                _uiState.value = SleepSessionUiState.Empty
            }
        }
    }
    
    private suspend fun processSession(session: SleepSessionEntity?) {
        if (session != null) {
            val logs = sleepRepository.getSessionLogs(session.id)
            val prescriptions = calculatePrescriptions(session)
            
            _uiState.value = SleepSessionUiState.Success(
                session = session,
                logs = logs,
                napPrescription = prescriptions.nap,
                lightTherapyAdvice = prescriptions.light,
                caffeineLimitTime = prescriptions.caffeine
            )
        } else {
            _uiState.value = SleepSessionUiState.Empty
        }
    }

    private suspend fun calculatePrescriptions(session: SleepSessionEntity): PrescriptionResult {
        val today = LocalDate.now()
        val sleepDebt = maxOf(0, 480 - session.durationMinutes.toInt()) // Target 8h

        // Calculate Nap
        val todaySchedules = scheduleRepository.getSchedulesByDate(today)
        val tomorrowSchedules = scheduleRepository.getSchedulesByDate(today.plusDays(1))
        val nextSchedule = todaySchedules.firstOrNull() ?: tomorrowSchedules.firstOrNull()
        
        val nextWorkType = nextSchedule?.let { scheduleRepository.getWorkTypeById(it.workTypeId) }
        
        val hoursUntilWork = nextWorkType?.startTime?.let { startTime ->
            val nowVal = LocalTime.now()
            if (startTime.isAfter(nowVal)) {
                Duration.between(nowVal, startTime).toHours().toInt()
            } else {
                24 - Duration.between(startTime, nowVal).toHours().toInt()
            }
        } ?: 24
 
        // Calculate Light Therapy & Nap Context
        val currentShiftCategory = nextWorkType?.startTime?.let { sleepTargetCalculator.categorizeShift(it) } ?: com.japygo.shiftsleep.domain.model.ShiftCategory.OFF
        val tomorrowWorkType = tomorrowSchedules.firstOrNull()?.let { scheduleRepository.getWorkTypeById(it.workTypeId) }
        val nextShiftCategory = tomorrowWorkType?.startTime?.let { sleepTargetCalculator.categorizeShift(it) } ?: com.japygo.shiftsleep.domain.model.ShiftCategory.OFF

        val napPrescription = napPrescriptionUseCase(
            sleepDebt = sleepDebt,
            hoursUntilWork = hoursUntilWork,
            isNapTaken = false, // Just woke up, haven't taken nap yet
            nextShiftCategory = nextShiftCategory
        )

        val lightTherapyAdvice = lightTherapyUseCase(
            currentShift = currentShiftCategory,
            nextShift = nextShiftCategory
        )

        // Calculate Caffeine Cutoff for NEXT sleep
        val upcomingSleep = findUpcomingSleep(today) ?: findUpcomingSleep(today.plusDays(1))
        val caffeineLimitTime = upcomingSleep?.start?.minusHours(6)

        return PrescriptionResult(napPrescription, lightTherapyAdvice, caffeineLimitTime)
    }

    private suspend fun findUpcomingSleep(date: LocalDate): ClosedRange<LocalDateTime>? {
        val schedules = scheduleRepository.getSchedulesByDate(date)
        val workTypes = schedules.mapNotNull { scheduleRepository.getWorkTypeById(it.workTypeId) }
        val targetWindow = sleepTargetCalculator.calculateTargetSleepWindow(workTypes, date)
        
        if (targetWindow.endInclusive.isAfter(LocalDateTime.now())) {
            return targetWindow
        }
        return null
    }

    private data class PrescriptionResult(
        val nap: NapPrescription?,
        val light: LightTherapyAdvice?,
        val caffeine: LocalDateTime?
    )
}

sealed interface SleepSessionUiState {
    data object Loading : SleepSessionUiState
    data object Empty : SleepSessionUiState
    data class Success(
        val session: SleepSessionEntity,
        val logs: List<SleepLogEntity> = emptyList(),
        val napPrescription: NapPrescription? = null,
        val lightTherapyAdvice: LightTherapyAdvice? = null,
        val caffeineLimitTime: LocalDateTime? = null
    ) : SleepSessionUiState
}
