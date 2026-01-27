package com.japygo.shiftsleep.domain.usecase.sleep

import com.japygo.shiftsleep.domain.controller.SleepTrackingController
import kotlinx.coroutines.flow.StateFlow
import javax.inject.Inject

class ObserveTrackingStateUseCase @Inject constructor(
    private val controller: SleepTrackingController
) {
    val isTracking: StateFlow<Boolean> = controller.isTracking
    val currentDecibel: StateFlow<Float> = controller.currentDecibel
}
