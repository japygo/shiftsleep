package com.japygo.shiftsleep.ui.feature.analysis

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.domain.repository.SleepRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.emitAll
import javax.inject.Inject

@HiltViewModel
class SleepHistoryViewModel @Inject constructor(
    private val sleepRepository: SleepRepository,
    private val sleepDebtCalculator: com.japygo.shiftsleep.domain.util.SleepDebtCalculator
) : ViewModel() {

    val history: StateFlow<List<SleepSessionEntity>> = sleepRepository.getAllSessions()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val performanceEstimate = history.map { sessions ->
        val debt = sleepDebtCalculator.calculate(sessions)
        sleepDebtCalculator.estimatePerformance(debt.totalDebtMinutes)
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = null
    )

    val shouldRecommendMedicalConsultation: StateFlow<Boolean> = history.map { sessions ->
        val debt = sleepDebtCalculator.calculate(sessions)
        debt.severity == com.japygo.shiftsleep.domain.util.SleepDebtCalculator.DebtSeverity.CRITICAL ||
        debt.severity == com.japygo.shiftsleep.domain.util.SleepDebtCalculator.DebtSeverity.SEVERE
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = false
    )

    val sleepDebtHistory = kotlinx.coroutines.flow.flow {
        // Initial fetch or observe
        val sevenDaysAgo = java.time.LocalDate.now().minusDays(7)
        emitAll(sleepRepository.getDebtHistorySince(sevenDaysAgo))
    }.map { entities ->
        // Convert Entity list to Domain model for the Chart
        // Assuming we want the latest status + history for the chart
        if (entities.isEmpty()) {
            com.japygo.shiftsleep.domain.util.SleepDebtCalculator.SleepDebtHistory(0, emptyList(), 0)
        } else {
            val latest = entities.maxByOrNull { it.date }
            val totalDebt = latest?.cumulativeDebtMinutes ?: 0
            val consecutive = latest?.consecutiveLowSleepDays ?: 0
            
            // Map daily debts for the chart (last 7 entries)
            val sortedEntities = entities.sortedBy { it.date }
            val dailyDebts = sortedEntities.map { it.dailyChangeMinutes }
            
            com.japygo.shiftsleep.domain.util.SleepDebtCalculator.SleepDebtHistory(
                totalDebt = totalDebt,
                dailyDebts = dailyDebts,
                consecutiveLowScoreDays = consecutive
            )
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = com.japygo.shiftsleep.domain.util.SleepDebtCalculator.SleepDebtHistory(0, emptyList(), 0)
    )

    val weeklyStats: StateFlow<List<com.japygo.shiftsleep.ui.feature.analysis.components.DailySleepData>> = history
        .map { sessions ->
            val oneWeekAgo = java.time.LocalDateTime.now().minusDays(7)
            sessions.filter { it.startTime.isAfter(oneWeekAgo) }
                .groupBy { it.startTime.dayOfWeek }
                .map { (day, sessions) ->
                    val totalDuration = sessions.sumOf {
                        java.time.temporal.ChronoUnit.MINUTES.between(it.startTime, it.endTime)
                    }.toInt()
                    // Average target of the day's sessions, or just use the first session's target
                    val avgTarget = sessions.map { it.targetSleepMinutes }.average().toInt()
                    val avgScore = sessions.map { it.sleepScore }.average().toInt()

                    com.japygo.shiftsleep.ui.feature.analysis.components.DailySleepData(
                        dayOfWeek = day,
                        durationMinutes = totalDuration,
                        targetMinutes = avgTarget,
                        score = avgScore
                    )
                }.sortedBy { it.dayOfWeek } // Needs smarter sorting for "Last 7 days" rotation
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val monthlyStats: StateFlow<List<com.japygo.shiftsleep.ui.feature.analysis.components.DailyScoreData>> = history
        .map { sessions ->
            val oneMonthAgo = java.time.LocalDateTime.now().minusMonths(1)
            sessions.filter { it.startTime.isAfter(oneMonthAgo) }
                .sortedBy { it.startTime }
                .map { session ->
                    com.japygo.shiftsleep.ui.feature.analysis.components.DailyScoreData(
                        date = session.startTime.toLocalDate(),
                        score = session.sleepScore
                    )
                }
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )
}
