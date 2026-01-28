package com.japygo.shiftsleep.domain.usecase.schedule

import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import javax.inject.Inject

import kotlinx.coroutines.flow.first

class AddWorkTypeUseCase @Inject constructor(
    private val repository: ScheduleRepository
) {
    suspend operator fun invoke(workType: WorkTypeEntity) {
        val currentTypes = repository.getAllWorkTypes().first()
        if (currentTypes.size >= 10) {
            throw IllegalStateException("Cannot add more than 10 work types.")
        }
        repository.insertWorkType(workType)
    }
}
