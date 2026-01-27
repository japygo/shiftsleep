package com.japygo.shiftsleep.domain.util

import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime

object SleepTargetCalculator {
    private const val TARGET_SLEEP_HOURS = 8L
    private const val OFF_DAY_SLEEP_HOURS = 9L

    enum class ShiftCategory {
        DAY,     // Start 05:00 - 11:59
        EVENING, // Start 12:00 - 17:59
        NIGHT,   // Start 18:00 - 04:59
        OFF      // No work
    }

    fun categorizeShift(startTime: LocalTime): ShiftCategory {
        val hour = startTime.hour
        return when (hour) {
            in 5..11 -> ShiftCategory.DAY
            in 12..17 -> ShiftCategory.EVENING
            else -> ShiftCategory.NIGHT // 18..23, 0..4
        }
    }

    /**
     * Calculates the recommended sleep window based on the Work Schedule.
     * @param workType The work type for the schedule. Null implies OFF day.
     * @param workDate The date of the work schedule.
     */
    fun calculateTargetSleepWindow(
        workType: WorkTypeEntity?,
        workDate: LocalDate
    ): ClosedRange<LocalDateTime> {
        if (workType == null) {
            // Off Day: Recommend 23:00 - 08:00 (9h) on the 'workDate' evening?
            // Usually "Off" means no work on that day.
            // Let's assume standard night sleep: Bedtime 23:00 of workDate, Wake 08:00 of workDate+1.
            val bedtime = LocalDateTime.of(workDate, LocalTime.of(23, 0))
            val waketime = bedtime.plusHours(OFF_DAY_SLEEP_HOURS)
            return bedtime..waketime
        }

        val shift = categorizeShift(workType.startTime)
        
        // Construct Start/End DateTime from WorkType + Date
        // Note: workType.endTime might be next day if < startTime. 
        // But for calculation, we use relative offsets.
        val workStartDateTime = LocalDateTime.of(workDate, workType.startTime) // Approximation, careful with night shift spanning days

        // Handle Night Shift start date logic if needed, but usually Schedule Date == Shift Start Date.
        // If Shift is Night (e.g. 22:00), workStartDateTime is correct.
        
        // Work End Time Calculation:
        // If endTime < startTime, it ends the next day.
        var workEndDateTime = LocalDateTime.of(workDate, workType.endTime)
        if (workType.endTime.isBefore(workType.startTime)) {
            workEndDateTime = workEndDateTime.plusDays(1)
        }

        return when (shift) {
            ShiftCategory.DAY -> {
                // Day Shift: Anchor to START
                // Target Wake = Start - 1h 30m (90 min)
                // Target Bed = Wake - 8h
                val wakeTime = workStartDateTime.minusMinutes(90)
                val bedTime = wakeTime.minusHours(TARGET_SLEEP_HOURS)
                bedTime..wakeTime
            }
            ShiftCategory.EVENING, ShiftCategory.NIGHT -> {
                // Evening/Night Shift: Anchor to END
                // Target Bed = End + 2h
                // Target Wake = Bed + 8h
                val bedTime = workEndDateTime.minusMinutes(0).plusHours(2) // End + 2h
                val wakeTime = bedTime.plusHours(TARGET_SLEEP_HOURS)
                bedTime..wakeTime
            }
            ShiftCategory.OFF -> {
                // Should be covered by null check above, but for safety:
                val bedtime = LocalDateTime.of(workDate, LocalTime.of(23, 0))
                val waketime = bedtime.plusHours(OFF_DAY_SLEEP_HOURS)
                bedtime..waketime
            }
        }
    }
}
