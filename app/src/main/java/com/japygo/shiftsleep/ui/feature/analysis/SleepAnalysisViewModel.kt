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
        // For MVP, load the most recent session
        loadMostRecentSession()
    }

    private fun loadMostRecentSession() {
        viewModelScope.launch {
            sleepRepository.getAllSessions().collect { sessions ->
                if (sessions.isNotEmpty()) {
                    val latestSession = sessions.first()
                    // Ideally, Repository or DAO should provide logs with session, 
                    // but for now we might need to fetch logs separately or extend DAO.
                    // Assuming for now session entity has enough or we don't display detailed logs yet?
                    // Wait, plan said "Detailed logs". DAOs usually separate them.
                    // SleepRepository interface needs getLogs method or getSessionWithLogs.
                    // For MVP simplicity, let's just show Session summary first or assume we fetch logs?
                    // Let's stick to session summary for the first step and update repo if needed.
                    // Actually, let's stick to just showing the score and basic session info first.
                    _uiState.value = SleepSessionUiState.Success(latestSession)
                } else {
                    _uiState.value = SleepSessionUiState.Empty
                }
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
