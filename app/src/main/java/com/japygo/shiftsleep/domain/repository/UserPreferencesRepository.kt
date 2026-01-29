package com.japygo.shiftsleep.domain.repository

import kotlinx.coroutines.flow.Flow

interface UserPreferencesRepository {
    val isOnboardingCompleted: Flow<Boolean>
    suspend fun setOnboardingCompleted(completed: Boolean)

    // Reliability
    val isSleepTrackingActive: Flow<Boolean>
    suspend fun setSleepTrackingActive(active: Boolean)

    val lastHeartbeatTimestamp: Flow<Long>
    suspend fun updateHeartbeat()

    val trackingFailureOccurred: Flow<Boolean>
    suspend fun setTrackingFailureOccurred(occurred: Boolean)

    // Nap Tracking
    val lastNapTimestamp: Flow<Long>
    suspend fun setLastNapTimestamp(timestamp: Long)

    // Combined Preferences
    fun getUserPreferences(): Flow<com.japygo.shiftsleep.domain.model.UserPreferences>

    // Settings Updates
    suspend fun setCaffeineNotiEnabled(enabled: Boolean)
    suspend fun setPhotoNotiEnabled(enabled: Boolean)
    suspend fun setPreferredNapDuration(duration: Int)
    suspend fun setTargetSleepHours(hours: Int)

    suspend fun setCommuteTimeMinutes(minutes: Int)
    suspend fun setWindDownMinutes(minutes: Int)
    suspend fun setSmartAlarmWindow(minutes: Int)
    suspend fun setAlarmSoundEnabled(enabled: Boolean)
    suspend fun setAlarmVibrationEnabled(enabled: Boolean)
    suspend fun setBedtimeNotificationEnabled(enabled: Boolean)
    suspend fun setAutoStartEnabled(enabled: Boolean)
    suspend fun setAutoStartDelaySeconds(seconds: Int)
}
