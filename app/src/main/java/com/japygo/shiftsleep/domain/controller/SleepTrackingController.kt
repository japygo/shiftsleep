package com.japygo.shiftsleep.domain.controller

import kotlinx.coroutines.flow.StateFlow

interface SleepTrackingController {
    val isTracking: StateFlow<Boolean>
    val currentDecibel: StateFlow<Float>
    
    fun startTracking(targetWakeUpTime: java.time.LocalDateTime? = null, smartWindowMinutes: Int = 30)
    fun stopTracking()
}
