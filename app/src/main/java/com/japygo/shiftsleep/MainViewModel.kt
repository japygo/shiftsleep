package com.japygo.shiftsleep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.japygo.shiftsleep.domain.repository.UserPreferencesRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class MainViewModel @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository
) : ViewModel() {

    val startDestination: StateFlow<String> = userPreferencesRepository.isOnboardingCompleted
        .map { completed -> if (completed) "home" else "onboarding" }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), "loading")
}
