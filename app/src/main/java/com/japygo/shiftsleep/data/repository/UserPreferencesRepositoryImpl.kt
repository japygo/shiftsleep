package com.japygo.shiftsleep.data.repository

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import com.japygo.shiftsleep.domain.model.UserPreferences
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
        
        val CAFFEINE_NOTI_ENABLED = booleanPreferencesKey("caffeine_noti_enabled")
        val PHOTO_NOTI_ENABLED = booleanPreferencesKey("photo_noti_enabled")
        val PREFERRED_NAP_DURATION = intPreferencesKey("preferred_nap_duration")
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

    override fun getUserPreferences(): Flow<UserPreferences> = dataStore.data
        .catch { exception ->
            if (exception is IOException) emit(emptyPreferences()) else throw exception
        }
        .map { preferences ->
            UserPreferences(
                isOnboardingCompleted = preferences[PreferencesKeys.ONBOARDING_COMPLETED] ?: false,
                isSleepTrackingActive = preferences[PreferencesKeys.IS_SLEEP_TRACKING_ACTIVE] ?: false,
                trackingFailureOccurred = preferences[PreferencesKeys.TRACKING_FAILURE_OCCURRED] ?: false,
                lastNapTimestamp = preferences[PreferencesKeys.LAST_NAP_TIMESTAMP] ?: 0L,
                caffeineNotiEnabled = preferences[PreferencesKeys.CAFFEINE_NOTI_ENABLED] ?: true,
                photoNotiEnabled = preferences[PreferencesKeys.PHOTO_NOTI_ENABLED] ?: true,
                preferredNapDuration = preferences[PreferencesKeys.PREFERRED_NAP_DURATION] ?: 30
            )
        }

    override suspend fun setCaffeineNotiEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.CAFFEINE_NOTI_ENABLED] = enabled }
    }

    override suspend fun setPhotoNotiEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.PHOTO_NOTI_ENABLED] = enabled }
    }

    override suspend fun setPreferredNapDuration(duration: Int) {
        dataStore.edit { it[PreferencesKeys.PREFERRED_NAP_DURATION] = duration }
    }
}
