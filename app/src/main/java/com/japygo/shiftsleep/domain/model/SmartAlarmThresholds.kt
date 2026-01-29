package com.japygo.shiftsleep.domain.model

object SmartAlarmThresholds {
    const val DEFAULT_WINDOW_MINUTES = 30L
    const val MOVEMENT_THRESHOLD = 1.2f
    const val OVERDUE_AUTO_TRIGGER_MS = 0L // Trigger immediately if past target
    const val AUTO_STOP_DELAY_HOURS = 2L
}
