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
    private val userPreferencesRepository: UserPreferencesRepository,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context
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
        val plan = calculateOptimalSleep(workDate, previousWorkType, workType, nextWorkType)
        
        // Pick the first block that starts AFTER now? 
        // No, this calculates "Target" for a specific date.
        // We pick the longest duration block as the "Primary" sleep.
        val mainSleep = plan.maxByOrNull { java.time.Duration.between(it.startDateTime, it.endDateTime).toMinutes() }
        
        return if (mainSleep != null) {
            mainSleep.startDateTime..mainSleep.endDateTime
        } else {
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

        // 1. Off Day Logic
        if (currentWork == null || categorizeShift(currentWork.startTime) == ShiftCategory.OFF) {
            return calculateOffDaySleep(date, previousWork, nextWork, targetSleepHours)
        }

        val currentShift = categorizeShift(currentWork.startTime)
        
        // 2. Transition Logic: Day -> Night (On the day of Night Shift?)
        // If Today is Night Shift. Check if Previous was Day (or Yesterday was Off after Day).
        // Actually PRD 1.2 "Day -> Night" handles the transition Day (which is usually Off).
        // If Today is NIGHT shift, we might need a Nap BEFORE work.
        if (currentShift == ShiftCategory.NIGHT) {
            // Check if we need Prophylactic Nap (PRD 3.1 & 1.1)
            // If we are working Night, we ideally sleep AFTER.
            // But if it's the First Night Shift (Prev was Off or Day), we need Nap BEFORE.
            val prevShift = previousWork?.let { categorizeShift(it.startTime) }
            val schedules = mutableListOf<SleepSchedule>()
            
            val workStartDateTime = LocalDateTime.of(date, currentWork.startTime)
            var workEndDateTime = calculateEndTime(date, currentWork)
            
            // Post-work Sleep (Main)
            val bedTime = workEndDateTime.plusMinutes(commuteMinutes + windDownMinutes)
            val wakeTime = bedTime.plusHours(targetSleepHours)
            schedules.add(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL))
            
            // Prophylactic Nap (Pre-work)
            // PRD 3.1 suggests Nap if Next is Night (which is Today).
            // PRD 1.2 suggests Nap logic.
            // Nap usually 14:00 - 21:00 (Anchor) or shorter.
            if (prevShift != ShiftCategory.NIGHT) {
                 // First Night Shift: Suggest Anchor Sleep / Nap
                 val napStart = LocalDateTime.of(date, LocalTime.of(14, 0))
                 val napEnd = workStartDateTime.minusHours(1)
                 if (napEnd.isAfter(napStart)) {
                     schedules.add(
                        SleepSchedule(
                            napStart, napEnd, SleepType.PROPHYLACTIC,
                             note = context.getString(com.japygo.shiftsleep.R.string.rationale_off_to_night)
                        )
                     )
                 }
            }
            return schedules
        }
        
        // 3. Standard Work Logic (Day/Evening)
        val workStartDateTime = LocalDateTime.of(date, currentWork.startTime)
        var workEndDateTime = calculateEndTime(date, currentWork)

        return when (currentShift) {
            ShiftCategory.DAY -> {
                // Sleep BEFORE work (Previous Night)
                 val preparationMinutes = 60L
                 val wakeTime = workStartDateTime.minusMinutes(commuteMinutes + preparationMinutes)
                 val bedTime = wakeTime.minusHours(targetSleepHours)
                 listOf(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL))
            }
            ShiftCategory.EVENING -> {
                 // Sleep AFTER work
                 val bedTime = workEndDateTime.plusMinutes(commuteMinutes + windDownMinutes)
                 val wakeTime = bedTime.plusHours(targetSleepHours)
                 listOf(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL))
            }
            else -> emptyList()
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

        // Case 1: Night -> Off -> Day (Transition)
        if (prevShift == ShiftCategory.NIGHT && nextShift == ShiftCategory.DAY) {
             // Handle Night to Day Transition
             // Night shift ended this morning. Next Day shift starts tomorrow morning.
             // PRD: Recovery (08:30-15:00) + Transition (21:00-07:30)
             
             // Recovery (Morning)
             val recoveryStart = LocalDateTime.of(date, LocalTime.of(8, 30))
             val recoveryEnd = recoveryStart.plusHours(6).plusMinutes(30)
             
             // Transition (Night)
             val transitionStart = LocalDateTime.of(date, LocalTime.of(21, 0))
             val transitionEnd = LocalDateTime.of(date.plusDays(1), LocalTime.of(7, 30))
             
             return listOf(
                 SleepSchedule(
                     recoveryStart, recoveryEnd, SleepType.RECOVERY,
                     note = context.getString(com.japygo.shiftsleep.R.string.rationale_night_to_off)
                 ),
                 SleepSchedule(
                     transitionStart, transitionEnd, SleepType.NORMAL,
                     note = context.getString(com.japygo.shiftsleep.R.string.rationale_night_to_day_1)
                 )
             )
        }
        
        // Case 2: Night -> Off (Just Recovery)
        if (prevShift == ShiftCategory.NIGHT) {
             val bedTime = LocalDateTime.of(date, LocalTime.of(9, 0))
             val wakeTime = bedTime.plusHours(9) // 9h Recovery
             return listOf(
                 SleepSchedule(
                     bedTime, wakeTime, SleepType.RECOVERY, 
                     note = context.getString(com.japygo.shiftsleep.R.string.rationale_night_to_off)
                 )
             )
        }

        // Case 3: Off -> Night (Preparation) - Day before Night Shift
        if (nextShift == ShiftCategory.NIGHT) {
            // Today is Off. Tomorrow is Night.
            // PRD 1.2 "Day -> Night": 
            // Step 1: Normal Sleep (23:00 - 07:00) [This is effective sleep for Today]
            // Step 2: Nap (Next Day). Handled in calculateOptimalSleep(Night).
            
            // So for Today, return Normal Sleep.
             val bedTime = LocalDateTime.of(date, LocalTime.of(23, 0))
             val wakeTime = bedTime.plusHours(targetSleepHours)
             return listOf(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL))
        }

        // Case 4: Normal Off
        val bedTime = LocalDateTime.of(date, LocalTime.of(23, 0))
        val wakeTime = bedTime.plusHours(targetSleepHours + 1) 
        return listOf(
            SleepSchedule(bedTime, wakeTime, SleepType.NORMAL)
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
