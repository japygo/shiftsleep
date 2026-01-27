package com.japygo.shiftsleep.domain.usecase.schedule

import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import javax.inject.Inject

class AddWorkTypeUseCase @Inject constructor(
    private val repository: ScheduleRepository
) {
    suspend operator fun invoke(workType: WorkTypeEntity) {
        repository.insertWorkType(workType)
    }
}
