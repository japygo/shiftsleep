package com.japygo.shiftsleep.worker

import android.content.Context
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import com.japygo.shiftsleep.domain.repository.UserPreferencesRepository
import com.japygo.shiftsleep.domain.usecase.LightTherapyUseCase
import com.japygo.shiftsleep.domain.util.AlarmScheduler
import com.japygo.shiftsleep.domain.util.AutoTrackingManager
import com.japygo.shiftsleep.domain.util.SleepTargetCalculator
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.firstOrNull
import java.time.LocalDate
import java.time.LocalDateTime

@HiltWorker
class RescheduleWorker @AssistedInject constructor(
    @Assisted context: Context,
    @Assisted workerParams: WorkerParameters,
    private val scheduleRepository: ScheduleRepository,
    private val alarmScheduler: AlarmScheduler,
    private val autoTrackingManager: AutoTrackingManager,
    private val userPreferencesRepository: UserPreferencesRepository,
    private val sleepTargetCalculator: SleepTargetCalculator,
    private val lightTherapyUseCase: LightTherapyUseCase
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        return try {
            val today = LocalDate.now()
            
            // Re-schedule for today and tomorrow
            reScheduleForDate(today)
            reScheduleForDate(today.plusDays(1))

            Result.success()
        } catch (e: Exception) {
            e.printStackTrace()
            Result.retry()
        }
    }

    private suspend fun reScheduleForDate(date: LocalDate) {
        val schedules = scheduleRepository.getSchedulesByDate(date)
        if (schedules.isEmpty()) return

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

        val now = LocalDateTime.now()
        if (targetWindow.endInclusive.isAfter(now)) {
            // Found a valid upcoming sleep window
            
            // 1. Caffeine & Sleep Reminders
            if (targetWindow.start.isAfter(now)) {
                alarmScheduler.scheduleCaffeineReminder(targetWindow.start)
                alarmScheduler.scheduleSleepReminder(targetWindow.start)
            }

            // 2. Auto Start
            val prefs = userPreferencesRepository.getUserPreferences().firstOrNull()
            if (prefs?.isAutoStartEnabled == true && targetWindow.start.isAfter(now)) {
                autoTrackingManager.scheduleAutoStart(targetWindow.start)
            }

            // 3. Light Therapy
            if (prefs?.photoNotiEnabled == true) {
                // Determine shift categories
                val nextWorkStartTime = workTypes.firstOrNull()?.startTime
                val currentShift = nextWorkStartTime?.let { sleepTargetCalculator.categorizeShift(it) } 
                    ?: com.japygo.shiftsleep.domain.model.ShiftCategory.OFF
                
                val tomorrowStartTime = nextWorkTypes.firstOrNull()?.startTime
                val tomorrowShift = tomorrowStartTime?.let { sleepTargetCalculator.categorizeShift(it) }
                    ?: com.japygo.shiftsleep.domain.model.ShiftCategory.OFF

                val lightAdvice = lightTherapyUseCase(currentShift, tomorrowShift)
                
                val scheduleTime = when (lightAdvice.timing) {
                    com.japygo.shiftsleep.domain.model.LightTherapyTiming.WakeUp -> {
                        if (now.hour in 5..11) now.plusMinutes(2) else null
                    }
                    com.japygo.shiftsleep.domain.model.LightTherapyTiming.Evening -> {
                        targetWindow.start.minusHours(3)
                    }
                    com.japygo.shiftsleep.domain.model.LightTherapyTiming.PostWork -> {
                        workTypes.firstOrNull()?.endTime?.let { date.atTime(it) }
                    }
                }

                scheduleTime?.let {
                    if (it.isAfter(now)) {
                        alarmScheduler.scheduleLightTherapyReminder(it)
                    }
                }
            }
        }
    }
}
