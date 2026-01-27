package com.japygo.shiftsleep.domain.usecase.schedule

import com.japygo.shiftsleep.data.local.entity.ScheduleEntity
import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate
import javax.inject.Inject

class GetSchedulesUseCase @Inject constructor(
    private val repository: ScheduleRepository
) {
    operator fun invoke(startDate: LocalDate, endDate: LocalDate): Flow<List<ScheduleEntity>> {
        return repository.getSchedulesInRange(startDate, endDate)
    }
}
