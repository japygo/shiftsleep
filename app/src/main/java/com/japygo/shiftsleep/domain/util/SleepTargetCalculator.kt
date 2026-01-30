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
        
        val mainSleepNote = StringBuilder()
        val prevLastShift = previousWorkList.lastOrNull()
        val prevCategory = prevLastShift?.let { categorizeShift(it.startTime) }

        // Transition Detection (Previous -> Current)
        if (prevCategory == ShiftCategory.NIGHT && currentShiftCategory == ShiftCategory.DAY) {
            // Day 0 Transition: Same day shift change
            mainSleepNote.append(context.getString(com.japygo.shiftsleep.R.string.rationale_day0_transition))
            mainSleepNote.append("\n" + context.getString(com.japygo.shiftsleep.R.string.advice_caffeine_strategic))
            mainSleepNote.append("\n" + context.getString(com.japygo.shiftsleep.R.string.advice_light_exposure_avoid))
        }

        if (currentShiftCategory == ShiftCategory.NIGHT || sortedShifts.size > 1) {
            val workEndDateTime = calculateEndTime(date, lastShift)
            val bedTime = workEndDateTime.plusMinutes(commuteMinutes + windDownMinutes)
            val wakeTime = bedTime.plusHours(targetSleepHours)
            schedules.add(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL, note = mainSleepNote.toString()))
        } else {
            // Standard Single DAY/EVENING Shift
            val firstShift = sortedShifts.first()
            val workStartDateTime = LocalDateTime.of(date, firstShift.startTime)
            val preparationMinutes = 60L
            val wakeTime = workStartDateTime.minusMinutes(commuteMinutes + preparationMinutes)
            val bedTime = wakeTime.minusHours(targetSleepHours)
            
            // Advice for DAY shift after NIGHT
            if (prevCategory == ShiftCategory.NIGHT) {
                mainSleepNote.append("\n" + context.getString(com.japygo.shiftsleep.R.string.advice_light_therapy_advance))
            }

            schedules.add(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL, note = mainSleepNote.toString().trim()))
        }

        // 4. Refined Nap Logic (PRD 3.1 / Task 10.3)
        schedules.addAll(calculateNapSchedules(date, sortedShifts, previousWorkList))

        return schedules
    }

    private fun calculateNapSchedules(
        date: LocalDate,
        currentShifts: List<WorkTypeEntity>,
        previousShifts: List<WorkTypeEntity>
    ): List<SleepSchedule> {
        val schedules = mutableListOf<SleepSchedule>()
        val firstShift = currentShifts.firstOrNull() ?: return emptyList()
        val firstShiftCategory = categorizeShift(firstShift.startTime)
        val workStartDateTime = LocalDateTime.of(date, firstShift.startTime)
        val now = LocalDateTime.now() // For simplicity, though in actual calculation we use 'date' context

        // A. Prophylactic Nap for Night Shift
        if (firstShiftCategory == ShiftCategory.NIGHT) {
            val prevShiftCategory = previousShifts.lastOrNull()?.let { categorizeShift(it.startTime) }
            
            // Only suggest nap if not already on continuous nights (or if user needs extra energy)
            if (prevShiftCategory != ShiftCategory.NIGHT) {
                val hoursUntilWork = java.time.Duration.between(now, workStartDateTime).toHours()
                
                val (napDurationMinutes, noteResId) = when {
                    hoursUntilWork >= 7 -> 120L to com.japygo.shiftsleep.R.string.nap_advice_prophylactic_long
                    hoursUntilWork >= 4 -> 90L to com.japygo.shiftsleep.R.string.nap_advice_prophylactic_standard
                    hoursUntilWork >= 2 -> 20L to com.japygo.shiftsleep.R.string.nap_advice_prophylactic_short
                    else -> 0L to com.japygo.shiftsleep.R.string.nap_advice_not_recommended
                }

                if (napDurationMinutes > 0) {
                    val napEnd = workStartDateTime.minusHours(1) // Wake up 1h before work
                    val napStart = napEnd.minusMinutes(napDurationMinutes)
                    
                    if (napStart.isAfter(now)) {
                        schedules.add(
                            SleepSchedule(
                                napStart, napEnd, SleepType.PROPHYLACTIC,
                                note = context.getString(noteResId)
                            )
                        )
                    }
                }
            }
        }

        // B. Daytime Worker Nap Restriction (PRD 3.1)
        // If current shift is DAY/EVENING, restrict naps after 15:00
        if (firstShiftCategory == ShiftCategory.DAY || firstShiftCategory == ShiftCategory.EVENING) {
            // This is more about "Advice" rather than adding a schedule, 
            // but if we were to suggest a power nap, it must be before 15:00.
            // Currently we don't suggest random naps for day workers.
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

        // 1. Night -> Off -> Day (Transition)
        if (prevShift == ShiftCategory.NIGHT && nextShift == ShiftCategory.DAY) {
            // Day 1 Transition: One off day in between
            val recoveryStart = LocalDateTime.of(date, LocalTime.of(8, 30))
            val recoveryEnd = recoveryStart.plusHours(6).plusMinutes(30)
            val transitionStart = LocalDateTime.of(date, LocalTime.of(21, 0))
            val transitionEnd = LocalDateTime.of(date.plusDays(1), LocalTime.of(7, 30))
            
            val note1 = context.getString(com.japygo.shiftsleep.R.string.rationale_day1_transition) + 
                       "\n" + context.getString(com.japygo.shiftsleep.R.string.advice_light_exposure_avoid)
            val note2 = context.getString(com.japygo.shiftsleep.R.string.rationale_night_to_day_1) +
                       "\n" + context.getString(com.japygo.shiftsleep.R.string.advice_light_exposure_immediate)
            
            return listOf(
                SleepSchedule(recoveryStart, recoveryEnd, SleepType.RECOVERY, note = note1),
                SleepSchedule(transitionStart, transitionEnd, SleepType.NORMAL, note = note2)
            )
        }
        
        // 2. Night -> Off -> Night (Consecutive Night Preparation)
        if (prevShift == ShiftCategory.NIGHT && nextShift == ShiftCategory.NIGHT) {
            val bedTime = LocalDateTime.of(date, LocalTime.of(9, 0))
            val wakeTime = bedTime.plusHours(8)
            val napStart = LocalDateTime.of(date, LocalTime.of(22, 0))
            val napEnd = napStart.plusHours(1)
            
            return listOf(
                SleepSchedule(bedTime, wakeTime, SleepType.RECOVERY, note = context.getString(com.japygo.shiftsleep.R.string.rationale_night_to_off)),
                SleepSchedule(napStart, napEnd, SleepType.PROPHYLACTIC, note = context.getString(com.japygo.shiftsleep.R.string.rationale_off_to_night))
            )
        }

        // 3. Gradual Phase Shift (Day 2+ Transition)
        // If we have more than 1 off day, we could be here multiple times.
        // For simplicity, if we are in an Off day and the next shift is further than tomorrow, 
        // or if we just came from Night and have a gap.
        if (prevShift == ShiftCategory.NIGHT && nextWork == null) {
             // Just finished a Night series, no immediate work, move to routine gradually
             val bedTime = LocalDateTime.of(date, LocalTime.of(1, 0)) // 2 AM vs 23 PM
             val wakeTime = bedTime.plusHours(targetSleepHours)
             return listOf(
                 SleepSchedule(bedTime, wakeTime, SleepType.NORMAL, note = context.getString(com.japygo.shiftsleep.R.string.rationale_day2plus_transition))
             )
        }

        if (prevShift == ShiftCategory.NIGHT) {
            val bedTime = LocalDateTime.of(date, LocalTime.of(9, 0))
            val wakeTime = bedTime.plusHours(9)
            return listOf(SleepSchedule(bedTime, wakeTime, SleepType.RECOVERY, note = context.getString(com.japygo.shiftsleep.R.string.rationale_night_to_off)))
        }

        if (nextShift == ShiftCategory.NIGHT) {
            // Anchor Sleep Strategy
            val bedTime = LocalDateTime.of(date, LocalTime.of(23, 0))
            val wakeTime = bedTime.plusHours(targetSleepHours)
            val note = context.getString(com.japygo.shiftsleep.R.string.rationale_day_to_night_1) + 
                       "\n" + context.getString(com.japygo.shiftsleep.R.string.advice_light_therapy_delay)
            return listOf(SleepSchedule(bedTime, wakeTime, SleepType.NORMAL, note = note))
        }

        // Consecutive Off Days or No Upcoming Schedule
        val bedTime = LocalDateTime.of(date, LocalTime.of(23, 0))
        val wakeTime = bedTime.plusHours(targetSleepHours)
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

    data class TransitionPlan(
        val sleepPlan: List<SleepSchedule>,
        val lightTherapy: String,
        val caffeineStrategy: String?,
        val warning: String?
    )

    fun handleNightToDayTransition(daysUntilTransition: Int): TransitionPlan {
        return when (daysUntilTransition) {
            0 -> {
                 // 당일 전환 (위험 경고)
                 TransitionPlan(
                     sleepPlan = emptyList(), // 당일은 이미 수면 계획이 생성되었을 것임. 추가 조언 위주
                     lightTherapy = context.getString(com.japygo.shiftsleep.R.string.advice_light_exposure_avoid),
                     caffeineStrategy = context.getString(com.japygo.shiftsleep.R.string.advice_caffeine_strategic),
                     warning = context.getString(com.japygo.shiftsleep.R.string.rationale_day0_transition)
                 )
            }
            1 -> {
                // 하루 간격 (수면 분할 전략)
                 TransitionPlan(
                     sleepPlan = emptyList(), // 구체적 시간은 calculateOptimalSleep에서 처리됨
                     lightTherapy = context.getString(com.japygo.shiftsleep.R.string.advice_light_exposure_immediate),
                     caffeineStrategy = null,
                     warning = context.getString(com.japygo.shiftsleep.R.string.rationale_day1_transition)
                 )
            }
            2 -> {
                // 이틀 간격 (점진적 전환)
                 TransitionPlan(
                     sleepPlan = emptyList(),
                     lightTherapy = context.getString(com.japygo.shiftsleep.R.string.advice_light_therapy_advance),
                     caffeineStrategy = null,
                     warning = context.getString(com.japygo.shiftsleep.R.string.rationale_day2plus_transition)
                 )
            }
            else -> {
                // 3일 이상 (완전 점진적 전환)
                 TransitionPlan(
                     sleepPlan = emptyList(),
                     lightTherapy = context.getString(com.japygo.shiftsleep.R.string.advice_light_therapy_advance),
                     caffeineStrategy = null,
                     warning = null
                 )
            }
        }
    }

    fun handleDayToNightTransition(
        dayShiftEnd: LocalTime,
        nightShiftStart: LocalTime,
        daysUntilTransition: Int
    ): TransitionPlan {
        return when (daysUntilTransition) {
            0 -> {
                // 당일 전환 (위험 경고)
                // Day shift ends -> Night shift starts on SAME DAY (e.g., 07:00-15:00 Day, then 23:00 Night)
                // Very tough.
                TransitionPlan(
                    sleepPlan = emptyList(), // Recommend anchor sleep + 3h nap
                    lightTherapy = context.getString(com.japygo.shiftsleep.R.string.advice_light_exposure_avoid),
                    caffeineStrategy = context.getString(com.japygo.shiftsleep.R.string.advice_caffeine_strategic),
                    warning = context.getString(com.japygo.shiftsleep.R.string.advice_risk_same_day_transition)
                )
            }
            1 -> {
                // 하루 간격 (앵커 수면 + 준비 낮잠)
                // e.g. Day Shift Mon (end 16:00), Night Shift Tue (start 23:00).
                TransitionPlan(
                    sleepPlan = emptyList(), // Generated by calculateOptimalSleep's anchor logic
                    lightTherapy = context.getString(com.japygo.shiftsleep.R.string.advice_light_therapy_delay),
                    caffeineStrategy = context.getString(com.japygo.shiftsleep.R.string.advice_caffeine_cutoff_detail), // Avoid caffeine before prep nap
                    warning = context.getString(com.japygo.shiftsleep.R.string.rationale_day_to_night_1)
                )
            }
            else -> {
                // 점진적 위상 후퇴
                TransitionPlan(
                    sleepPlan = emptyList(),
                    lightTherapy = context.getString(com.japygo.shiftsleep.R.string.advice_light_therapy_delay),
                    caffeineStrategy = null,
                    warning = context.getString(com.japygo.shiftsleep.R.string.rationale_day2plus_transition)
                )
            }
        }
    }
}
