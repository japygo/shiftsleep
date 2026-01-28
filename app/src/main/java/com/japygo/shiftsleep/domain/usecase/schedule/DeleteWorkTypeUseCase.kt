package com.japygo.shiftsleep.domain.usecase.schedule

import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import javax.inject.Inject

class DeleteWorkTypeUseCase @Inject constructor(
    private val repository: ScheduleRepository
) {
    suspend operator fun invoke(workType: WorkTypeEntity) {
        // System default work types should not be deleted
        if (workType.isSystemDefault) {
            throw IllegalArgumentException("Cannot delete system default work types")
        }
        repository.deleteWorkType(workType)
    }
}
