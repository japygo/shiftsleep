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
        val TARGET_SLEEP_HOURS = intPreferencesKey("target_sleep_hours")
        
        val COMMUTE_TIME_MINUTES = intPreferencesKey("commute_time_minutes")
        val WIND_DOWN_MINUTES = intPreferencesKey("wind_down_minutes")
        val SMART_ALARM_WINDOW = intPreferencesKey("smart_alarm_window")
        val IS_ALARM_SOUND_ENABLED = booleanPreferencesKey("is_alarm_sound_enabled")
        val IS_ALARM_VIBRATION_ENABLED = booleanPreferencesKey("is_alarm_vibration_enabled")
        val IS_BEDTIME_NOTIFICATION_ENABLED = booleanPreferencesKey("is_bedtime_notification_enabled")
        val IS_AUTO_START_ENABLED = booleanPreferencesKey("is_auto_start_enabled")
        val AUTO_START_DELAY_SECONDS = intPreferencesKey("auto_start_delay_seconds")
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
                preferredNapDuration = preferences[PreferencesKeys.PREFERRED_NAP_DURATION] ?: 30,
                targetSleepHours = preferences[PreferencesKeys.TARGET_SLEEP_HOURS] ?: 8,
                commuteTimeMinutes = preferences[PreferencesKeys.COMMUTE_TIME_MINUTES] ?: 30,
                windDownMinutes = preferences[PreferencesKeys.WIND_DOWN_MINUTES] ?: 90,
                smartAlarmWindow = preferences[PreferencesKeys.SMART_ALARM_WINDOW] ?: 30,
                isAlarmSoundEnabled = preferences[PreferencesKeys.IS_ALARM_SOUND_ENABLED] ?: true,
                isAlarmVibrationEnabled = preferences[PreferencesKeys.IS_ALARM_VIBRATION_ENABLED] ?: true,
                isBedtimeNotificationEnabled = preferences[PreferencesKeys.IS_BEDTIME_NOTIFICATION_ENABLED] ?: true,
                isAutoStartEnabled = preferences[PreferencesKeys.IS_AUTO_START_ENABLED] ?: false,
                autoStartDelaySeconds = preferences[PreferencesKeys.AUTO_START_DELAY_SECONDS] ?: 10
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

    override suspend fun setTargetSleepHours(hours: Int) {
        dataStore.edit { it[PreferencesKeys.TARGET_SLEEP_HOURS] = hours }
    }
    
    override suspend fun setCommuteTimeMinutes(minutes: Int) {
        dataStore.edit { it[PreferencesKeys.COMMUTE_TIME_MINUTES] = minutes }
    }

    override suspend fun setWindDownMinutes(minutes: Int) {
        dataStore.edit { it[PreferencesKeys.WIND_DOWN_MINUTES] = minutes }
    }

    override suspend fun setSmartAlarmWindow(minutes: Int) {
        dataStore.edit { it[PreferencesKeys.SMART_ALARM_WINDOW] = minutes }
    }

    override suspend fun setAlarmSoundEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.IS_ALARM_SOUND_ENABLED] = enabled }
    }

    override suspend fun setAlarmVibrationEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.IS_ALARM_VIBRATION_ENABLED] = enabled }
    }

    override suspend fun setBedtimeNotificationEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.IS_BEDTIME_NOTIFICATION_ENABLED] = enabled }
    }

    override suspend fun setAutoStartEnabled(enabled: Boolean) {
        dataStore.edit { it[PreferencesKeys.IS_AUTO_START_ENABLED] = enabled }
    }

    override suspend fun setAutoStartDelaySeconds(seconds: Int) {
        dataStore.edit { it[PreferencesKeys.AUTO_START_DELAY_SECONDS] = seconds }
    }
}
