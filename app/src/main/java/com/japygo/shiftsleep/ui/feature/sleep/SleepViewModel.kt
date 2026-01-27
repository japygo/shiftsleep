package com.japygo.shiftsleep.ui.feature.sleep

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.japygo.shiftsleep.domain.usecase.sleep.ObserveTrackingStateUseCase
import com.japygo.shiftsleep.domain.usecase.sleep.ToggleSleepTrackingUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import javax.inject.Inject

@HiltViewModel
class SleepViewModel @Inject constructor(
    private val toggleSleepTrackingUseCase: ToggleSleepTrackingUseCase,
    private val observeTrackingStateUseCase: ObserveTrackingStateUseCase
) : ViewModel() {

    val isTracking: StateFlow<Boolean> = observeTrackingStateUseCase.isTracking
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), false)

    val currentDecibel: StateFlow<Float> = observeTrackingStateUseCase.currentDecibel
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0f)

    fun toggleTracking(enable: Boolean) {
        toggleSleepTrackingUseCase(enable)
    }
}
