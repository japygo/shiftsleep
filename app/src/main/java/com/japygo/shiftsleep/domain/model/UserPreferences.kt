package com.japygo.shiftsleep.domain.model

data class UserPreferences(
    val isOnboardingCompleted: Boolean = false,
    val isSleepTrackingActive: Boolean = false,
    val trackingFailureOccurred: Boolean = false,
    val lastNapTimestamp: Long = 0L,
    
    // New settings
    val caffeineNotiEnabled: Boolean = true,
    val photoNotiEnabled: Boolean = true,
    val preferredNapDuration: Int = 30, // 15, 30, 90
    val targetSleepHours: Int = 8,
    
    // Expanded Settings
    val commuteTimeMinutes: Int = 30,
    val windDownMinutes: Int = 90,
    val smartAlarmWindow: Int = 30, // 15, 30, 45
    val isAlarmSoundEnabled: Boolean = true,
    val isAlarmVibrationEnabled: Boolean = true,
    val isBedtimeNotificationEnabled: Boolean = true,
    val isAutoStartEnabled: Boolean = false,
    val autoStartDelaySeconds: Int = 10
)
