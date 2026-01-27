package com.japygo.shiftsleep.domain.usecase.schedule

import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import kotlinx.coroutines.flow.Flow
import javax.inject.Inject

class GetWorkTypesUseCase @Inject constructor(
    private val repository: ScheduleRepository
) {
    operator fun invoke(): Flow<List<WorkTypeEntity>> {
        return repository.getAllWorkTypes()
    }
}
