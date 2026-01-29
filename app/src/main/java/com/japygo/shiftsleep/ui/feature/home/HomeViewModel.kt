package com.japygo.shiftsleep.ui.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import com.japygo.shiftsleep.domain.repository.SleepRepository
import com.japygo.shiftsleep.domain.usecase.SleepAdvice
import com.japygo.shiftsleep.domain.usecase.SleepAdviceUseCase
import com.japygo.shiftsleep.domain.usecase.NapPrescriptionUseCase
import com.japygo.shiftsleep.domain.usecase.MainSleepAdjustmentUseCase
import com.japygo.shiftsleep.domain.model.NapPrescription
import com.japygo.shiftsleep.domain.model.SleepAdjustment
import com.japygo.shiftsleep.domain.model.AdjustmentType
import com.japygo.shiftsleep.domain.util.SleepTargetCalculator
import com.japygo.shiftsleep.domain.usecase.LightTherapyUseCase
import com.japygo.shiftsleep.domain.model.LightTherapyAdvice
import com.japygo.shiftsleep.domain.model.SWSDType
import com.japygo.shiftsleep.domain.usecase.CheckSWSDUseCase
import com.japygo.shiftsleep.ui.common.UiText
import com.japygo.shiftsleep.R
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import java.time.Duration
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val sleepRepository: SleepRepository,
    private val scheduleRepository: ScheduleRepository,
    private val sleepAdviceUseCase: SleepAdviceUseCase,
    private val napPrescriptionUseCase: NapPrescriptionUseCase,
    private val mainSleepAdjustmentUseCase: MainSleepAdjustmentUseCase,
    private val lightTherapyUseCase: LightTherapyUseCase,
    private val alarmScheduler: com.japygo.shiftsleep.domain.util.AlarmScheduler,
    private val userPreferencesRepository: com.japygo.shiftsleep.domain.repository.UserPreferencesRepository,
    private val checkSWSDUseCase: CheckSWSDUseCase,
    private val sleepTargetCalculator: SleepTargetCalculator,
    private val sleepDebtCalculator: com.japygo.shiftsleep.domain.util.SleepDebtCalculator,
    private val autoTrackingManager: com.japygo.shiftsleep.domain.util.AutoTrackingManager
) : ViewModel() {

    val trackingFailureOccurred = userPreferencesRepository.trackingFailureOccurred

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        loadHomeData()
    }

    private fun loadHomeData() {
        viewModelScope.launch {
            sleepRepository.getLastSessionFlow().collect { lastSession ->
                // lastSession can be null if no data yet
                val advice = sleepAdviceUseCase(lastSession)
                
                // Simple energy calculation mock
                val energyLevel = lastSession?.let { 
                    maxOf(0, it.sleepScore - 10) 
                } ?: 50 

                val today = LocalDate.now()
                val upcomingSleep = findUpcomingSleep(today) ?: findUpcomingSleep(today.plusDays(1))

                // Schedule Notifications
                upcomingSleep?.let {
                    alarmScheduler.scheduleCaffeineReminder(it.start)
                    alarmScheduler.scheduleSleepReminder(it.start)
                    
                    // Schedule Auto Start
                    val prefs = userPreferencesRepository.getUserPreferences().firstOrNull()
                    if (prefs?.isAutoStartEnabled == true) {
                        autoTrackingManager.scheduleAutoStart(it.start)
                    } else {
                        autoTrackingManager.cancelAutoStart()
                    }
                }

                // SWSD Logic: Fetch last 7 sessions
                val recentSessions = sleepRepository.getRecentSessions(7)
                
                // Calculate Cumulative Debt
                val debtResult = sleepDebtCalculator.calculate(recentSessions)
                val cumulativeSleepDebt = debtResult.totalDebtMinutes

                // Calculate Nap Prescription
                val todaySchedules = scheduleRepository.getSchedulesByDate(today)
                val tomorrowSchedules = scheduleRepository.getSchedulesByDate(today.plusDays(1))
                val nextSchedule = todaySchedules.firstOrNull() ?: tomorrowSchedules.firstOrNull()
                
                val nextWorkType = nextSchedule?.let { scheduleRepository.getWorkTypeById(it.workTypeId) }
                val nextShiftCategory = nextWorkType?.startTime?.let { sleepTargetCalculator.categorizeShift(it) } ?: com.japygo.shiftsleep.domain.model.ShiftCategory.OFF
                
                val hoursUntilWork = nextWorkType?.startTime?.let { startTime ->
                    val nowVal = LocalTime.now()
                    if (startTime.isAfter(nowVal)) {
                        Duration.between(nowVal, startTime).toHours().toInt()
                    } else {
                        // Handle 24h duty or shift that already started? 
                        // If it started, we might still want to check hours until NEXT shift.
                        // For now, keep simple logic.
                        24 - Duration.between(startTime, nowVal).toHours().toInt()
                    }
                } ?: 24 

                // Check isNapTaken
                val lastNapTime = userPreferencesRepository.lastNapTimestamp.firstOrNull() ?: 0L
                val lastNapDate = java.time.Instant.ofEpochMilli(lastNapTime).atZone(java.time.ZoneId.systemDefault()).toLocalDate()
                val actualIsNapTaken = lastNapDate.isEqual(today)

                val napPrescription = napPrescriptionUseCase(
                    sleepDebt = maxOf(0, cumulativeSleepDebt),
                    hoursUntilWork = hoursUntilWork,
                    isNapTaken = actualIsNapTaken,
                    nextShiftCategory = nextShiftCategory
                )

                // Main Sleep Adjustment
                val sleepAdjustment = mainSleepAdjustmentUseCase(
                    sleepDebt = maxOf(0, cumulativeSleepDebt),
                    isNapTaken = actualIsNapTaken
                )
                
                // Construct final upcoming sleep logic
                val adjustedUpcomingSleep = upcomingSleep?.let { range ->
                    if (sleepAdjustment.type == AdjustmentType.ADVANCE) {
                        range.start.minusMinutes(sleepAdjustment.advanceMinutes.toLong())..range.endInclusive
                    } else {
                        range
                    }
                }

                // Phototherapy Advice
                val currentShiftCategory = nextWorkType?.startTime?.let { sleepTargetCalculator.categorizeShift(it) } 
                    ?: com.japygo.shiftsleep.domain.model.ShiftCategory.OFF
                
                val tomorrowWorkType = tomorrowSchedules.firstOrNull()?.let { scheduleRepository.getWorkTypeById(it.workTypeId) }
                val tomorrowShiftCategory = tomorrowWorkType?.startTime?.let { sleepTargetCalculator.categorizeShift(it) }
                    ?: com.japygo.shiftsleep.domain.model.ShiftCategory.OFF
 
                val lightTherapyAdvice = lightTherapyUseCase(
                    currentShift = currentShiftCategory,
                    nextShift = tomorrowShiftCategory
                )


                // Schedule Light Therapy Notification
                if (userPreferencesRepository.getUserPreferences().firstOrNull()?.photoNotiEnabled == true) {
                    val now = LocalDateTime.now()
                    val scheduleTime = when (lightTherapyAdvice.timing) {
                        com.japygo.shiftsleep.domain.model.LightTherapyTiming.WakeUp -> {
                            // High priority: 30m after wake up. 
                            // If user is already awake (Home screen), schedule soon if it's within 2h of wake up?
                            // For simplicity, if it's WakeUp advice, schedule for 'now' if it's morning.
                            if (now.hour in 5..11) now.plusMinutes(1) else null
                        }
                        com.japygo.shiftsleep.domain.model.LightTherapyTiming.Evening -> {
                            // 3 hours before upcoming sleep
                            adjustedUpcomingSleep?.start?.minusHours(3)
                        }
                        com.japygo.shiftsleep.domain.model.LightTherapyTiming.PostWork -> {
                            // After work
                            nextWorkType?.endTime?.let { today.atTime(it) }
                        }
                    }
                    
                    scheduleTime?.let {
                        if (it.isAfter(now)) {
                            alarmScheduler.scheduleLightTherapyReminder(it)
                        }
                    }
                }

                // Caffeine Logic
                val caffeineLimitTime = adjustedUpcomingSleep?.start?.minusHours(6)

                // Sleep Warning Logic
                // Use the simplified logic from code or the DebtResult severity?
                // Let's mapping DebtResult to UI State if needed, or keep existing 'Insuff/Excess' for *target*.
                // The PRD implies using Debt for warnings.
                
                val sleepWarningStatus = when(debtResult.severity) {
                     com.japygo.shiftsleep.domain.util.SleepDebtCalculator.DebtSeverity.CRITICAL, 
                     com.japygo.shiftsleep.domain.util.SleepDebtCalculator.DebtSeverity.SEVERE -> SleepWarningStatus.Insufficient
                     // com.japygo.shiftsleep.domain.util.SleepDebtCalculator.DebtSeverity.MILD -> SleepWarningStatus.None
                     else -> SleepWarningStatus.None
                }

                val swsdType = checkSWSDUseCase(recentSessions, maxOf(0, cumulativeSleepDebt))

                // Final Advice adjustment for unscheduled days
                val finalAdvice = if (upcomingSleep == null && lastSession == null) {
                    SleepAdvice(
                        message = UiText.StringResource(R.string.advice_no_schedule_msg),
                        action = UiText.StringResource(R.string.advice_routine_sleep_action)
                    )
                } else {
                    advice
                }

                _uiState.value = HomeUiState.Success(
                    energyLevel = energyLevel,
                    lastSleepSession = lastSession,
                    sleepAdvice = finalAdvice,
                    upcomingSleepTarget = adjustedUpcomingSleep,
                    napPrescription = napPrescription,
                    sleepAdjustment = sleepAdjustment,
                    lightTherapyAdvice = lightTherapyAdvice,
                    caffeineLimitTime = caffeineLimitTime,
                    sleepWarningStatus = sleepWarningStatus,
                    swsdType = swsdType,
                    sleepDebtResult = debtResult
                )
            }
        }
    }

    private suspend fun findUpcomingSleep(date: LocalDate): ClosedRange<LocalDateTime>? {
        val schedules = scheduleRepository.getSchedulesByDate(date)
        val workTypes = schedules.mapNotNull { scheduleRepository.getWorkTypeById(it.workTypeId) }
        
        val prevSchedules = scheduleRepository.getSchedulesByDate(date.minusDays(1))
        val prevWorkTypes = prevSchedules.mapNotNull { scheduleRepository.getWorkTypeById(it.workTypeId) }

        val nextSchedules = scheduleRepository.getSchedulesByDate(date.plusDays(1))
        val nextWorkTypes = nextSchedules.mapNotNull { scheduleRepository.getWorkTypeById(it.workTypeId) }

        val targetWindow = sleepTargetCalculator.calculateTargetSleepWindow(
            workTypes = workTypes, 
            workDate = date,
            previousWorkTypes = prevWorkTypes,
            nextWorkTypes = nextWorkTypes
        )
        
        // Return if bed time is in future relative to now (with some buffer, e.g. not passed significantly)
        // If it's 2 AM and target was 23:00 yesterday, logic handles dates?
        // simple check: if window end is in future
        if (targetWindow.endInclusive.isAfter(LocalDateTime.now())) {
            return targetWindow
        }
        return null
    }

    fun dismissTrackingFailure() {
        viewModelScope.launch {
            userPreferencesRepository.setTrackingFailureOccurred(false)
        }
    }

    fun scheduleNapAlarm(time: LocalTime) {
        alarmScheduler.scheduleNapAlarm(time)
    }
}

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Success(
        val energyLevel: Int, // 0-100
        val lastSleepSession: SleepSessionEntity?,
        val sleepAdvice: SleepAdvice,
        val upcomingSleepTarget: ClosedRange<LocalDateTime>? = null,
        val napPrescription: NapPrescription? = null,
        val sleepAdjustment: SleepAdjustment? = null,
        val lightTherapyAdvice: LightTherapyAdvice? = null,
        val caffeineLimitTime: LocalDateTime? = null,
        val sleepWarningStatus: SleepWarningStatus = SleepWarningStatus.None,
        val swsdType: SWSDType = SWSDType.NONE,
        val sleepDebtResult: com.japygo.shiftsleep.domain.util.SleepDebtCalculator.DebtResult? = null
    ) : HomeUiState
}

enum class SleepWarningStatus {
    None, Insufficient, Excessive
}
