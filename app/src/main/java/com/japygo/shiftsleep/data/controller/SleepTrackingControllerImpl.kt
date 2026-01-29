package com.japygo.shiftsleep.data.controller

import android.content.Context
import android.content.Intent
import android.os.Build
import com.japygo.shiftsleep.domain.controller.SleepTrackingController
import com.japygo.shiftsleep.service.SleepTrackingService
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDateTime
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class SleepTrackingControllerImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SleepTrackingController {

    override val isTracking: StateFlow<Boolean> = SleepTrackingService.isTracking
    override val currentDecibel: StateFlow<Float> = SleepTrackingService.currentDecibel

    override fun startTracking(targetWakeUpTime: LocalDateTime?, smartWindowMinutes: Int, sound: Boolean, vibration: Boolean) {
        val intent = Intent(context, SleepTrackingService::class.java).apply {
            action = SleepTrackingService.ACTION_START
            if (targetWakeUpTime != null) {
                putExtra(SleepTrackingService.EXTRA_TARGET_TIME, targetWakeUpTime.toString())
            }
            putExtra(SleepTrackingService.EXTRA_SMART_WINDOW, smartWindowMinutes)
            putExtra(SleepTrackingService.EXTRA_ALARM_SOUND, sound)
            putExtra(SleepTrackingService.EXTRA_ALARM_VIBRATION, vibration)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    override fun stopTracking(reason: com.japygo.shiftsleep.domain.model.InterruptionReason?) {
        val intent = Intent(context, SleepTrackingService::class.java).apply {
            action = SleepTrackingService.ACTION_STOP
            if (reason != null) {
                putExtra(SleepTrackingService.EXTRA_INTERRUPTION_CODE, reason.code)
            }
        }
        context.startService(intent)
    }
}
