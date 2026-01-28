package com.japygo.shiftsleep.data.controller

import android.content.Context
import android.content.Intent
import com.japygo.shiftsleep.domain.controller.SleepTrackingController
import com.japygo.shiftsleep.service.SleepTrackingService
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class SleepTrackingControllerImpl @Inject constructor(
    @ApplicationContext private val context: Context
) : SleepTrackingController {

    override val isTracking: StateFlow<Boolean> = SleepTrackingService.isTracking
    override val currentDecibel: StateFlow<Float> = SleepTrackingService.currentDecibel

    override fun startTracking(targetWakeUpTime: java.time.LocalDateTime?, smartWindowMinutes: Int) {
        val intent = Intent(context, SleepTrackingService::class.java).apply {
            action = SleepTrackingService.ACTION_START
            if (targetWakeUpTime != null) {
                putExtra(SleepTrackingService.EXTRA_TARGET_TIME, targetWakeUpTime.toString())
            }
            putExtra(SleepTrackingService.EXTRA_SMART_WINDOW, smartWindowMinutes)
        }
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
            context.startForegroundService(intent)
        } else {
            context.startService(intent)
        }
    }

    override fun stopTracking() {
        val intent = Intent(context, SleepTrackingService::class.java).apply {
            action = SleepTrackingService.ACTION_STOP
        }
        context.startService(intent)
    }
}
