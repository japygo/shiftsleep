package com.japygo.shiftsleep.domain.usecase.schedule

import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import java.time.LocalDate
import java.time.LocalDateTime
import javax.inject.Inject

class UpdateScheduleTimesUseCase @Inject constructor(
    private val repository: ScheduleRepository
) {
    suspend operator fun invoke(date: LocalDate, bedtime: LocalDateTime?, waketime: LocalDateTime?) {
        repository.updateScheduleTimes(date, bedtime, waketime)
    }
}
