package com.japygo.shiftsleep.domain.controller

import kotlinx.coroutines.flow.StateFlow

interface SleepTrackingController {
    val isTracking: StateFlow<Boolean>
    val currentDecibel: StateFlow<Float>
    
    fun startTracking(targetWakeUpTime: java.time.LocalDateTime?, smartWindowMinutes: Int, sound: Boolean, vibration: Boolean)
    fun stopTracking(reason: com.japygo.shiftsleep.domain.model.InterruptionReason? = null)
}
