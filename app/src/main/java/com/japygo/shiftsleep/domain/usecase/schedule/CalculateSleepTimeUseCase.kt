package com.japygo.shiftsleep.domain.usecase.schedule

import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject

class CalculateSleepTimeUseCase @Inject constructor() {

    operator fun invoke(workType: WorkTypeEntity, workDate: LocalDateTime): Pair<LocalDateTime, LocalDateTime> {
        // Business Logic from PRD:
        // Sleep Time = Work End Time + 2 hours (buffer)
        // Wake Time = Sleep Time + 8 hours
        
        // Determine work end datetime
        // Note: Logic needs to handle if shift crosses midnight.
        // Simplified assumption here: user inputs date as 'shift start date'.
        
        val workStartDateTime = workDate.with(workType.startTime)
        var workEndDateTime = workDate.with(workType.endTime)
        
        if (workType.endTime.isBefore(workType.startTime)) {
            workEndDateTime = workEndDateTime.plusDays(1)
        }
        
        // +2 hours buffer
        val targetSleepTime = workEndDateTime.plusHours(2)
        
        // +8 hours sleep duration (Reverse calculation in PRD was "Work End + 2h + 8h sleep -> Wake") 
        // PRD says: "Work End + 2h Buffer + 8h Sleep"
        // Wait, PRD 3.1 says: "Work End + 2h Buffer + 8h Sleep Reverse Calculation" => 
        // e.g., Evening (14-23) -> End 23:00 -> Sleep 25:00 (01:00)? 
        // PRD Example: "Evening (14:00-23:00) -> Sleep 05:00, Wake 13:00"
        // 23:00 + 2h = 01:00.  01:00 is Sleep Time? 
        // Example in PRD: "Sleep 05:00".  23:00 to 05:00 is +6 hours.
        
        // Re-reading PRD 3.1: 
        // "Work End + 2h Buffer + 8h Sleep Reverse Calculation"
        // "Example: Evening (14:00-23:00) -> Recommended Sleep 05:00, Wake 13:00"
        // Why 05:00? 
        // Maybe "Reverse Calculation" means determining Wake Time first? 
        // Let's stick to the example: 23:00 End. 
        // If Sleep is 05:00, separation is 6 hours.
        // If Buffer is 2 hours, maybe 23:00 -> 01:00 (Buffer End).
        // Then 4 hours of 'Free Time' before sleep?
        
        // Let's implement a configurable logic or stick to a simple formula for MVP.
        // Rule: If Night Shift (ends in morning, e.g., 07:00), usually sleep immediately?
        // Night (22:00-07:00). End 07:00. +2h buffer = 09:00 Sleep. +8h = 17:00 Wake.
        // This makes sense.
        
        // Evening (14:00-23:00). End 23:00. +2h = 01:00 Sleep. +8h = 09:00 Wake.
        // PRD Example says 05:00 Sleep. That's very late.
        // Let's default to "End + 2h" for now as it's safer for MVP.
        // User can adjust or we can refine later.
        
        val safeSleepTime = workEndDateTime.plusHours(2)
        val safeWakeTime = safeSleepTime.plusHours(8)
        
        return safeSleepTime to safeWakeTime
    }
}
