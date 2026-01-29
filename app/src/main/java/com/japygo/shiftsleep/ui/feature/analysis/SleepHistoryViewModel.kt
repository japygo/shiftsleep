package com.japygo.shiftsleep.ui.feature.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.domain.repository.SleepRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class SleepHistoryViewModel @Inject constructor(
    private val sleepRepository: SleepRepository
) : ViewModel() {

    val history: StateFlow<List<SleepSessionEntity>> = sleepRepository.getAllSessions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
}
