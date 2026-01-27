package com.japygo.shiftsleep.domain.usecase.sleep

import com.japygo.shiftsleep.domain.controller.SleepTrackingController
import javax.inject.Inject

class ToggleSleepTrackingUseCase @Inject constructor(
    private val controller: SleepTrackingController
) {
    operator fun invoke(enable: Boolean) {
        if (enable) {
            controller.startTracking()
        } else {
            controller.stopTracking()
        }
    }
}
