package com.japygo.shiftsleep.domain.util

import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.domain.model.ShiftCategory
import com.japygo.shiftsleep.domain.repository.UserPreferencesRepository
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import javax.inject.Inject
import kotlinx.coroutines.flow.first

class SleepTargetCalculator @Inject constructor(
    private val userPreferencesRepository: UserPreferencesRepository
) {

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
    suspend fun calculateTargetSleepWindow(
        workType: WorkTypeEntity?,
        workDate: LocalDate
    ): ClosedRange<LocalDateTime> {
        val preferences = userPreferencesRepository.getUserPreferences().first()
        val targetSleepHours = preferences.targetSleepHours.toLong()
        // Determine Off Day standard. Usually longer? Or same as target? 
        // PRD 3.1 says Off Day: 9 hours (Recovery)
        val offDaySleepHours = 9L 
        
        val commuteMinutes = preferences.commuteTimeMinutes.toLong()
        val windDownMinutes = preferences.windDownMinutes.toLong()

        if (workType == null) {
            // Off Day: Recommend 23:00 - 08:00 (9h base)
            val bedtime = LocalDateTime.of(workDate, LocalTime.of(23, 0))
            val waketime = bedtime.plusHours(offDaySleepHours)
            return bedtime..waketime
        }

        val shift = categorizeShift(workType.startTime)
        
        // Construct Start/End DateTime from WorkType + Date
        val workStartDateTime = LocalDateTime.of(workDate, workType.startTime)

        // Work End Time Calculation:
        var workEndDateTime = LocalDateTime.of(workDate, workType.endTime)
        if (workType.endTime.isBefore(workType.startTime)) {
            workEndDateTime = workEndDateTime.plusDays(1)
        }

        return when (shift) {
            ShiftCategory.DAY -> {
                // Day Shift: Anchor to START
                // Target Wake = Start - Commute - Prep(60m fixed for now or part of winddown?)
                // PRD 110: Wake = Start - Commute(30) - Prep(60)
                // Let's assume Prep is fixed 60 or configurable. For now fixed 60 as per PRD ex.
                val preparationMinutes = 60L
                val wakeTime = workStartDateTime.minusMinutes(commuteMinutes + preparationMinutes)
                val bedTime = wakeTime.minusHours(targetSleepHours)
                bedTime..wakeTime
            }
            ShiftCategory.EVENING, ShiftCategory.NIGHT -> {
                // Evening/Night Shift: Anchor to END
                // Target Bed = End + Commute + Wind-down
                val bedTime = workEndDateTime.plusMinutes(commuteMinutes + windDownMinutes)
                val wakeTime = bedTime.plusHours(targetSleepHours)
                bedTime..wakeTime
            }
            ShiftCategory.OFF -> {
                val bedtime = LocalDateTime.of(workDate, LocalTime.of(23, 0))
                val waketime = bedtime.plusHours(offDaySleepHours)
                bedtime..waketime
            }
        }
    }
}
