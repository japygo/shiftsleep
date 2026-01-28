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
}
