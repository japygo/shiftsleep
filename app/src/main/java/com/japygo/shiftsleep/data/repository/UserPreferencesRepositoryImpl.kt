package com.japygo.shiftsleep.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.japygo.shiftsleep.domain.repository.UserPreferencesRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject

class UserPreferencesRepositoryImpl @Inject constructor(
    private val dataStore: DataStore<Preferences>
) : UserPreferencesRepository {

    private object PreferencesKeys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val IS_SLEEP_TRACKING_ACTIVE = booleanPreferencesKey("is_sleep_tracking_active")
        val LAST_HEARTBEAT_TIMESTAMP = longPreferencesKey("last_heartbeat_timestamp")
        val TRACKING_FAILURE_OCCURRED = booleanPreferencesKey("tracking_failure_occurred")
        val LAST_NAP_TIMESTAMP = longPreferencesKey("last_nap_timestamp")
    }

    override val isOnboardingCompleted: Flow<Boolean> = dataStore.data
        .catch { exception ->
            if (exception is IOException) {
                emit(emptyPreferences())
            } else {
                throw exception
            }
        }
        .map { preferences ->
            preferences[PreferencesKeys.ONBOARDING_COMPLETED] ?: false
        }

    override suspend fun setOnboardingCompleted(completed: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.ONBOARDING_COMPLETED] = completed
        }
    }

    // Reliability
    override val isSleepTrackingActive: Flow<Boolean> = dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.IS_SLEEP_TRACKING_ACTIVE] ?: false
        }

    override suspend fun setSleepTrackingActive(active: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.IS_SLEEP_TRACKING_ACTIVE] = active
        }
    }

    override val lastHeartbeatTimestamp: Flow<Long> = dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.LAST_HEARTBEAT_TIMESTAMP] ?: 0L
        }

    override suspend fun updateHeartbeat() {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_HEARTBEAT_TIMESTAMP] = System.currentTimeMillis()
        }
    }

    override val trackingFailureOccurred: Flow<Boolean> = dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.TRACKING_FAILURE_OCCURRED] ?: false
        }

    override suspend fun setTrackingFailureOccurred(occurred: Boolean) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.TRACKING_FAILURE_OCCURRED] = occurred
        }
    }

    override val lastNapTimestamp: Flow<Long> = dataStore.data
        .map { preferences ->
            preferences[PreferencesKeys.LAST_NAP_TIMESTAMP] ?: 0L
        }

    override suspend fun setLastNapTimestamp(timestamp: Long) {
        dataStore.edit { preferences ->
            preferences[PreferencesKeys.LAST_NAP_TIMESTAMP] = timestamp
        }
    }
}
