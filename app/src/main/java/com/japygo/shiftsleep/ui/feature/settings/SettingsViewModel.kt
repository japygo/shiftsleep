package com.japygo.shiftsleep.ui.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.japygo.shiftsleep.domain.repository.*
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository,
    private val sleepRepository: SleepRepository
) : ViewModel() {

    val userPreferences = userPreferencesRepository.getUserPreferences()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), com.japygo.shiftsleep.domain.model.UserPreferences())

    fun toggleCaffeineNotification(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setCaffeineNotiEnabled(enabled)
        }
    }

    fun togglePhotoNotification(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setPhotoNotiEnabled(enabled)
        }
    }

    fun setNapDuration(duration: Int) {
        viewModelScope.launch {
            userPreferencesRepository.setPreferredNapDuration(duration)
        }
    }

    fun setCommuteTime(minutes: Int) {
        viewModelScope.launch {
            userPreferencesRepository.setCommuteTimeMinutes(minutes)
        }
    }

    fun setWindDownTime(minutes: Int) {
        viewModelScope.launch {
            userPreferencesRepository.setWindDownMinutes(minutes)
        }
    }

    fun setSmartAlarmWindow(window: Int) {
        viewModelScope.launch {
            userPreferencesRepository.setSmartAlarmWindow(window)
        }
    }

    fun toggleAlarmSound(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setAlarmSoundEnabled(enabled)
        }
    }

    fun toggleAlarmVibration(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setAlarmVibrationEnabled(enabled)
        }
    }

    fun toggleBedtimeNotification(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setBedtimeNotificationEnabled(enabled)
        }
    }

    fun toggleAutoStart(enabled: Boolean) {
        viewModelScope.launch {
            userPreferencesRepository.setAutoStartEnabled(enabled)
        }
    }

    fun setAutoStartDelay(seconds: Int) {
        viewModelScope.launch {
            userPreferencesRepository.setAutoStartDelaySeconds(seconds)
        }
    }

    fun deleteAllSleepData() {
        viewModelScope.launch {
            sleepRepository.deleteAllSessions()
        }
    }

    fun deleteOldSleepData(months: Int) {
        viewModelScope.launch {
            sleepRepository.deleteSessionsOlderThan(months)
        }
    }

    fun isBatteryOptimizationIgnored(context: android.content.Context): Boolean {
        val powerManager = context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
        return if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            powerManager.isIgnoringBatteryOptimizations(context.packageName)
        } else {
            true
        }
    }
}
