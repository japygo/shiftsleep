package com.japygo.shiftsleep.ui.feature.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.japygo.shiftsleep.data.local.entity.LogType
import com.japygo.shiftsleep.data.local.entity.SleepLogEntity
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.domain.repository.SleepRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SleepAnalysisViewModel @Inject constructor(
    private val sleepRepository: SleepRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<SleepSessionUiState>(SleepSessionUiState.Loading)
    val uiState = _uiState.asStateFlow()

    init {
        loadMostRecentSession()
    }

    private fun loadMostRecentSession() {
        viewModelScope.launch {
            try {
                val session = sleepRepository.getLastSession()
                if (session != null) {
                    val logs = sleepRepository.getSessionLogs(session.id)
                    _uiState.value = SleepSessionUiState.Success(session, logs)
                } else {
                    _uiState.value = SleepSessionUiState.Empty
                }
            } catch (e: Exception) {
                // Handle error state if needed, or just Empty
                _uiState.value = SleepSessionUiState.Empty
            }
        }
    }
}

sealed interface SleepSessionUiState {
    data object Loading : SleepSessionUiState
    data object Empty : SleepSessionUiState
    data class Success(
        val session: SleepSessionEntity,
        val logs: List<SleepLogEntity> = emptyList() // Future proofing
    ) : SleepSessionUiState
}
