package com.japygo.shiftsleep.domain.usecase.schedule

import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import java.time.LocalDate
import javax.inject.Inject

class ReplaceWorkTypeUseCase @Inject constructor(
    private val repository: ScheduleRepository
) {
    suspend operator fun invoke(oldWorkTypeId: Long, newWorkType: WorkTypeEntity) {
        val today = LocalDate.now()
        repository.replaceFutureSchedules(oldWorkTypeId, newWorkType, today)
    }
}
