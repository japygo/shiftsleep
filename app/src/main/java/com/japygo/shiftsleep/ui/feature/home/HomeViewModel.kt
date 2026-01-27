package com.japygo.shiftsleep.ui.feature.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.domain.repository.SleepRepository
import com.japygo.shiftsleep.domain.usecase.SleepAdvice
import com.japygo.shiftsleep.domain.usecase.SleepAdviceUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val sleepRepository: SleepRepository,
    private val sleepAdviceUseCase: SleepAdviceUseCase
) : ViewModel() {

    private val _uiState = MutableStateFlow<HomeUiState>(HomeUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        loadHomeData()
    }

    private fun loadHomeData() {
        viewModelScope.launch {
            sleepRepository.getAllSessions().collect { sessions ->
                val lastSession = sessions.firstOrNull()
                val advice = sleepAdviceUseCase(lastSession)
                
                // Simple energy calculation mock
                val energyLevel = lastSession?.let { 
                    maxOf(0, it.sleepScore - 10) // decay logic placeholder
                } ?: 50 // Default if no data

                _uiState.value = HomeUiState.Success(
                    energyLevel = energyLevel,
                    lastSleepSession = lastSession,
                    sleepAdvice = advice
                )
            }
        }
    }
}

sealed interface HomeUiState {
    data object Loading : HomeUiState
    data class Success(
        val energyLevel: Int, // 0-100
        val lastSleepSession: SleepSessionEntity?,
        val sleepAdvice: SleepAdvice
    ) : HomeUiState
}
