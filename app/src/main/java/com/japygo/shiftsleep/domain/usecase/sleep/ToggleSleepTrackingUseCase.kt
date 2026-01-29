package com.japygo.shiftsleep.domain.usecase.sleep

import com.japygo.shiftsleep.domain.controller.SleepTrackingController
import kotlinx.coroutines.flow.firstOrNull
import javax.inject.Inject

class ToggleSleepTrackingUseCase @Inject constructor(
    private val controller: SleepTrackingController,
    private val userPreferencesRepository: com.japygo.shiftsleep.domain.repository.UserPreferencesRepository
) {
    suspend operator fun invoke(
        enable: Boolean, 
        targetWakeUpTime: java.time.LocalDateTime? = null,
        reason: com.japygo.shiftsleep.domain.model.InterruptionReason? = null
    ) {
        if (enable) {
            val prefs = userPreferencesRepository.getUserPreferences().firstOrNull()
            val smartWindow = prefs?.smartAlarmWindow ?: 30
            val sound = prefs?.isAlarmSoundEnabled ?: true
            val vibration = prefs?.isAlarmVibrationEnabled ?: true
            
            controller.startTracking(targetWakeUpTime, smartWindow, sound, vibration)
        } else {
            controller.stopTracking(reason)
        }
    }
}
