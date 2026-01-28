package com.japygo.shiftsleep.ui.feature.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.japygo.shiftsleep.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SettingsViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository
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
}
