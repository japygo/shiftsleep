package com.japygo.shiftsleep.domain.usecase.schedule

import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import javax.inject.Inject

import com.japygo.shiftsleep.data.local.entity.ScheduleEntity
import java.time.LocalDate

sealed class DeleteResult {
    object Success : DeleteResult()
    data class BlockedByFutureUsage(val count: Int, val futureSchedules: List<ScheduleEntity>) : DeleteResult()
    data class UsedInPast(val count: Int) : DeleteResult()
}

class DeleteWorkTypeUseCase @Inject constructor(
    private val repository: ScheduleRepository
) {
    suspend operator fun invoke(workType: WorkTypeEntity, forceDelete: Boolean = false): DeleteResult {
        // System default work types should not be deleted
        if (workType.isSystemDefault) {
             // Maybe should return a Failed result or throw?
             // Throwing assumes UI prevents this call usually.
            throw IllegalArgumentException("Cannot delete system default work types")
        }
        
        if (forceDelete) {
            repository.deleteWorkType(workType)
            return DeleteResult.Success
        }

        val today = LocalDate.now()
        
        // 1. Check Future Usage
        val futureCount = repository.countFutureUsage(workType.id, today)
        if (futureCount > 0) {
            val futureSchedules = repository.getFutureSchedules(workType.id, today)
            return DeleteResult.BlockedByFutureUsage(futureCount, futureSchedules)
        }
        
        // 2. Check Past Usage
        val pastCount = repository.countPastUsage(workType.id, today)
        if (pastCount > 0) {
            return DeleteResult.UsedInPast(pastCount)
        }
        
        // 3. No usage, safe to delete
        repository.deleteWorkType(workType)
        return DeleteResult.Success
    }
}
