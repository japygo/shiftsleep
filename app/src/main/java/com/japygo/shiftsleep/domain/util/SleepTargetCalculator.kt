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
        workTypes: List<WorkTypeEntity>,
        workDate: LocalDate,
        previousWorkTypes: List<WorkTypeEntity> = emptyList(),
        nextWorkTypes: List<WorkTypeEntity> = emptyList()
    ): ClosedRange<LocalDateTime> {
        val plan = calculateOptimalSleep(workDate, previousWorkTypes, workTypes, nextWorkTypes)
        
        // Pick the longest duration block as the "Primary" sleep.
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
        previousWorkList: List<WorkTypeEntity>,
        currentWorkList: List<WorkTypeEntity>,
        nextWorkList: List<WorkTypeEntity>
    ): List<SleepSchedule> {
        val preferences = userPreferencesRepository.getUserPreferences().first()
        val targetSleepHours = preferences.targetSleepHours.toLong()
        val commuteMinutes = preferences.commuteTimeMinutes.toLong()
        val windDownMinutes = preferences.windDownMinutes.toLong()

        // 1. Off Day Logic (No work defined for today)
        if (currentWorkList.isEmpty() || currentWorkList.all { categorizeShift(it.startTime) == ShiftCategory.OFF }) {
            return calculateOffDaySleep(
                date, 
                previousWorkList.lastOrNull(), 
                nextWorkList.firstOrNull(), 
                targetSleepHours
            )
        }

        val schedules = mutableListOf<SleepSchedule>()
        
        // Sort shifts by start time
        val sortedShifts = currentWorkList.sortedBy { it.startTime }
        
        // 2. Split Shift Logic (Multiple shifts in one day)
        if (sortedShifts.size > 1) {
            // Calculate sleep windows BETWEEN shifts if the gap is large enough
            for (i in 0 until sortedShifts.size - 1) {
                val currentShiftEnd = calculateEndTime(date, sortedShifts[i])
                val nextShiftStart = LocalDateTime.of(date, sortedShifts[i+1].startTime)
                
                val gapMinutes = java.time.Duration.between(currentShiftEnd, nextShiftStart).toMinutes()
                if (gapMinutes >= 180) { // At least 3 hours gap for a nap
                    val bedTime = currentShiftEnd.plusMinutes(commuteMinutes + windDownMinutes)
                    val wakeTime = nextShiftStart.minusMinutes(commuteMinutes + 60) // 1h prep
                    
                    if (wakeTime.isAfter(bedTime)) {
                        schedules.add(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL, note = context.getString(com.japygo.shiftsleep.R.string.split_shift_sleep_note)))
                    }
                }
            }
        }

        // 3. Main Sleep after LAST shift of the day
        val lastShift = sortedShifts.last()
        val currentShiftCategory = categorizeShift(lastShift.startTime)
        
        if (currentShiftCategory == ShiftCategory.NIGHT || sortedShifts.size > 1) {
            val workEndDateTime = calculateEndTime(date, lastShift)
            val bedTime = workEndDateTime.plusMinutes(commuteMinutes + windDownMinutes)
            val wakeTime = bedTime.plusHours(targetSleepHours)
            schedules.add(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL))
        } else {
            // Standard Single DAY/EVENING Shift
            val firstShift = sortedShifts.first()
            val workStartDateTime = LocalDateTime.of(date, firstShift.startTime)
            val preparationMinutes = 60L
            val wakeTime = workStartDateTime.minusMinutes(commuteMinutes + preparationMinutes)
            val bedTime = wakeTime.minusHours(targetSleepHours)
            schedules.add(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL))
        }

        // 4. Prophylactic Nap for First Night Shift
        val firstShift = sortedShifts.first()
        if (categorizeShift(firstShift.startTime) == ShiftCategory.NIGHT) {
            val prevShift = previousWorkList.lastOrNull()?.let { categorizeShift(it.startTime) }
            if (prevShift != ShiftCategory.NIGHT) {
                val workStartDateTime = LocalDateTime.of(date, firstShift.startTime)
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
        }

        return schedules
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
             val recoveryStart = LocalDateTime.of(date, LocalTime.of(8, 30))
             val recoveryEnd = recoveryStart.plusHours(6).plusMinutes(30)
             val transitionStart = LocalDateTime.of(date, LocalTime.of(21, 0))
             val transitionEnd = LocalDateTime.of(date.plusDays(1), LocalTime.of(7, 30))
             
             return listOf(
                 SleepSchedule(recoveryStart, recoveryEnd, SleepType.RECOVERY, note = context.getString(com.japygo.shiftsleep.R.string.rationale_night_to_off)),
                 SleepSchedule(transitionStart, transitionEnd, SleepType.NORMAL, note = context.getString(com.japygo.shiftsleep.R.string.rationale_night_to_day_1))
             )
        }
        
        if (prevShift == ShiftCategory.NIGHT) {
             val bedTime = LocalDateTime.of(date, LocalTime.of(9, 0))
             val wakeTime = bedTime.plusHours(9)
             return listOf(SleepSchedule(bedTime, wakeTime, SleepType.RECOVERY, note = context.getString(com.japygo.shiftsleep.R.string.rationale_night_to_off)))
        }

        if (nextShift == ShiftCategory.NIGHT) {
             // Prepare for Night Shift (Prophylactic Nap or slightly earlier bedtime)
             // If today is Off and tomorrow is Night, we recommend standard sleep + nap tomorrow
             // But for today, just routine sleep.
             val bedTime = LocalDateTime.of(date, LocalTime.of(23, 0))
             val wakeTime = bedTime.plusHours(targetSleepHours)
             return listOf(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL))
        }

        // Consecutive Off Days or No Schedule
        val bedTime = LocalDateTime.of(date, LocalTime.of(23, 0))
        val wakeTime = bedTime.plusHours(targetSleepHours + 1) // Slightly longer sleep on off days
        return listOf(
            SleepSchedule(
                bedTime, 
                wakeTime, 
                SleepType.NORMAL, 
                note = context.getString(com.japygo.shiftsleep.R.string.rationale_consecutive_off)
            )
        )
    }

    private fun calculateEndTime(date: LocalDate, workType: WorkTypeEntity): LocalDateTime {
        if (workType.is24Hour) {
            return LocalDateTime.of(date, workType.startTime).plusDays(1)
        }
        var end = LocalDateTime.of(date, workType.endTime)
        if (workType.endTime.isBefore(workType.startTime)) {
            end = end.plusDays(1)
        }
        return end
    }
}
