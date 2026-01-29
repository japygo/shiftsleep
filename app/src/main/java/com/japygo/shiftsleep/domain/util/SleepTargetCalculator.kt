package com.japygo.shiftsleep.domain.util

import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.domain.model.ShiftCategory
import com.japygo.shiftsleep.domain.model.SleepSchedule
import com.japygo.shiftsleep.domain.model.SleepType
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
     * Calculates the recommended sleep window based on the Work Schedule context.
     * Incorporates PRD logic for Off Days and Transitions.
     */
    suspend fun calculateTargetSleepWindow(
        workType: WorkTypeEntity?,
        workDate: LocalDate,
        previousWorkType: WorkTypeEntity? = null,
        nextWorkType: WorkTypeEntity? = null
    ): ClosedRange<LocalDateTime> {
        // Return the MAIN sleep block from the plan
        val plan = calculateOptimalSleep(workDate, previousWorkType, workType, nextWorkType)
        
        // Find the most relevant sleep block (longest duration or primary)
        // For simplicity, take the first one that is "Major" sleep (not Nap)
        val mainSleep = plan.maxByOrNull { java.time.Duration.between(it.startDateTime, it.endDateTime).toMinutes() }
        
        return if (mainSleep != null) {
            mainSleep.startDateTime..mainSleep.endDateTime
        } else {
            // Fallback default
            val defaultStart = LocalDateTime.of(workDate, LocalTime.of(23, 0))
            defaultStart..defaultStart.plusHours(8)
        }
    }

    suspend fun calculateOptimalSleep(
        date: LocalDate,
        previousWork: WorkTypeEntity?,
        currentWork: WorkTypeEntity?,
        nextWork: WorkTypeEntity?
    ): List<SleepSchedule> {
        val preferences = userPreferencesRepository.getUserPreferences().first()
        val targetSleepHours = preferences.targetSleepHours.toLong()
        val commuteMinutes = preferences.commuteTimeMinutes.toLong()
        val windDownMinutes = preferences.windDownMinutes.toLong()

        // 1. Off Day Logic (Context Aware)
        if (currentWork == null) {
            return calculateOffDaySleep(date, previousWork, nextWork, targetSleepHours)
        }

        val currentShift = categorizeShift(currentWork.startTime)
        
        // 2. Transition Logic (e.g. Day -> Night)
        if (nextWork != null) {
            val nextShift = categorizeShift(nextWork.startTime)
            
            // Day -> Night Transition
            if (currentShift == ShiftCategory.DAY && nextShift == ShiftCategory.NIGHT) {
                 // Implement Transition Plan
                 // Rule: Day shift finishes ~18:00. Next day Night starts ~22:00.
                 // This is usually handled on the interaction between Day Shift end and Night shift start.
                 // The "Sleep" for the `date` (Day Shift day) is the night sleep.
                 
                 // Strategy: Normal sleep + Prophylactic nap next day
                 val workStartDateTime = LocalDateTime.of(date, currentWork.startTime)
                 val workEndDateTime = calculateEndTime(date, currentWork)
                 
                 // Standard Night Sleep
                 val bedTime = LocalDateTime.of(date, LocalTime.of(23, 0))
                 val wakeTime = bedTime.plusHours(targetSleepHours) // e.g. 07:00
                 
                 return listOf(
                     SleepSchedule(
                         startDateTime = bedTime,
                         endDateTime = wakeTime,
                         type = SleepType.NORMAL,
                         note = "주간 근무 후 정상 수면 (Normal Sleep after Day Shift)"
                     )
                 )
            }
        }
        
        // 3. Standard Work Logic
        val workStartDateTime = LocalDateTime.of(date, currentWork.startTime)
        var workEndDateTime = calculateEndTime(date, currentWork)

        return when (currentShift) {
            ShiftCategory.DAY -> {
                // Wake up before work
                val preparationMinutes = 60L
                val wakeTime = workStartDateTime.minusMinutes(commuteMinutes + preparationMinutes)
                val bedTime = wakeTime.minusHours(targetSleepHours)
                
                // If calculated bedtime is previous day, that's fine.
                // But if we are asking for "Sleep for today's work", it technically happened last night.
                // However, usually users look at "Today's Schedule".
                // If today is Monday Day Shift, the sleep *for* it was Sunday night.
                // But maybe the user wants to know when to sleep *tonight*?
                // If Tonight is Monday Night, and Tuesday is Day Shift, then sleep tonight is for Tues.
                
                // Standard: Return the sleep associated with the *end* of the day or prep for *next* day?
                // Usually "Target Schedule" means when to sleep *after* work or *for* work.
                // The existing logic returned BedTime..WakeTime.
                // For Day shift, it returned BedTime (Prev Day) .. WakeTime (Today).
                // If we execute this for "Today", it returns a past interval?
                // Yes, logic implies "Sleep needed to perform THIS shift".
                
                // However, checking HomeViewModel: `findUpcomingSleep` checks if `targetWindow.endInclusive.isAfter(now)`.
                // So if it's Monday 10 AM, and Day shift started at 9 AM, the sleep (ended 7 AM) is passed.
                // It will try `findUpcomingSleep(today.plusDays(1))` -> Tuesday.
                // If Tuesday is Day Shift, it returns Mon Night -> Tues Morning sleep. Perfect.
                
                listOf(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL))
            }
            ShiftCategory.EVENING, ShiftCategory.NIGHT -> {
                // Sleep AFTER work
                val bedTime = workEndDateTime.plusMinutes(commuteMinutes + windDownMinutes)
                val wakeTime = bedTime.plusHours(targetSleepHours)
                listOf(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL))
            }
            ShiftCategory.OFF -> emptyList() // Should be handled by top check
        }
    }

    private fun calculateOffDaySleep(
        date: LocalDate,
        previousWork: WorkTypeEntity?,
        nextWork: WorkTypeEntity?,
        targetSleepHours: Long
    ): List<SleepSchedule> {
        val prevShift = previousWork?.let { categorizeShift(it.startTime) }
        val nextShift = nextWork?.let { categorizeShift(it.startTime) }

        // Case 1: Night -> Off (Recovery)
        if (prevShift == ShiftCategory.NIGHT) {
             // Previous work ended this morning (e.g. 07:00).
             // Recovery sleep starts ~09:00.
             // We need previous work's end time.
             // Assuming previous work was yesterday's schedule entry.
             // End Time = Yesterday Work End. 
             // If Prev is Night (22-07), started yesterday, ends today 07:00.
             
             // Estimation: 09:00 Bedtime
             val bedTime = LocalDateTime.of(date, LocalTime.of(9, 0))
             val wakeTime = bedTime.plusHours(9) // Recovery 9h
             
             return listOf(
                 SleepSchedule(
                     bedTime, 
                     wakeTime, 
                     SleepType.RECOVERY, 
                     note = "야간 근무 후 회복 수면 (Recovery Sleep after Night Shift)"
                 )
             )
        }

        // Case 2: Off -> Night (Prophylactic)
        if (nextShift == ShiftCategory.NIGHT) {
            // "Next Shift" is usually Tomorrow's shift.
            // If Tomorrow is Night (Start 22:00), we act on Today.
            // Today is Off.
            
            // Logic: Nap in afternoon before Night shift starts tomorrow?
            // Wait, if Next Shift starts *Tomorrow* 22:00.
            // Then Today (Off) we sleep normal night sleep?
            // Then Tomorrow (Day of Night Shift) we nap?
            
            // Only if Next Shift starts *Tonight* (which means it's not the next day's shift, it's today's shift).
            // But here `date` is OFF. So no shift starts today.
            // So Next Shift is Tomorrow.
            // If Tomorrow is Night (22:00), we sleep normally tonight (23:00 - 08:00).
            // Then Tomorrow afternoon we nap.
            
            // So for Today (Off), just normal sleep.
             val bedTime = LocalDateTime.of(date, LocalTime.of(23, 0))
             val wakeTime = bedTime.plusHours(targetSleepHours)
             return listOf(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL))
        }

        // Case 3: Normal Off
        // e.g. Day -> Off -> Day
        val bedTime = LocalDateTime.of(date, LocalTime.of(23, 0))
        val wakeTime = bedTime.plusHours(targetSleepHours + 1) // Off day 1h extra? PRD says 9h.
        return listOf(
            SleepSchedule(bedTime, wakeTime, SleepType.NORMAL, note = "휴무일 회복 수면 (Recovery Sleep on Off Day)")
        )
    }

    private fun calculateEndTime(date: LocalDate, workType: WorkTypeEntity): LocalDateTime {
        var end = LocalDateTime.of(date, workType.endTime)
        if (workType.endTime.isBefore(workType.startTime)) {
            end = end.plusDays(1)
        }
        return end
    }
}
