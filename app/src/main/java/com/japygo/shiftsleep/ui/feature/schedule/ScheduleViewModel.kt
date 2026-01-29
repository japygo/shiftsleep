package com.japygo.shiftsleep.ui.feature.schedule

import com.japygo.shiftsleep.R
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.japygo.shiftsleep.data.local.entity.ScheduleEntity
import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.domain.repository.ScheduleRepository
import com.japygo.shiftsleep.domain.usecase.schedule.GetSchedulesUseCase
import com.japygo.shiftsleep.domain.usecase.schedule.GetWorkTypesUseCase
import com.japygo.shiftsleep.domain.usecase.schedule.InitializeDefaultWorkTypesUseCase
import com.japygo.shiftsleep.domain.usecase.schedule.SaveScheduleUseCase
import com.japygo.shiftsleep.domain.usecase.schedule.UpdateScheduleTimesUseCase
import com.japygo.shiftsleep.domain.usecase.schedule.ReplaceWorkTypeUseCase
import com.japygo.shiftsleep.domain.usecase.schedule.DeleteResult
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import javax.inject.Inject

@HiltViewModel
class ScheduleViewModel @Inject constructor(
    private val getWorkTypesUseCase: GetWorkTypesUseCase,
    private val getSchedulesUseCase: GetSchedulesUseCase,
    private val saveScheduleUseCase: SaveScheduleUseCase,
    private val updateScheduleTimesUseCase: UpdateScheduleTimesUseCase,
    private val initializeDefaultWorkTypesUseCase: InitializeDefaultWorkTypesUseCase,
    private val addWorkTypeUseCase: com.japygo.shiftsleep.domain.usecase.schedule.AddWorkTypeUseCase,
    private val deleteWorkTypeUseCase: com.japygo.shiftsleep.domain.usecase.schedule.DeleteWorkTypeUseCase,
    private val replaceWorkTypeUseCase: ReplaceWorkTypeUseCase,
    private val scheduleRepository: ScheduleRepository,
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: android.content.Context
) : ViewModel() {

    private val _selectedDate = MutableStateFlow(LocalDate.now())
    val selectedDate = _selectedDate.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error = _error.asStateFlow()
    
    // Deletion State
    private val _deleteResult = MutableStateFlow<DeleteResult?>(null)
    val deleteResult = _deleteResult.asStateFlow()
    
    fun clearError() { _error.value = null }
    fun dismissDeleteDialog() { _deleteResult.value = null }

    // Load work types
    val workTypes: StateFlow<List<WorkTypeEntity>> = getWorkTypesUseCase()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    // Load schedules for the current month (or a broader range)
    // Simplified: Just load +/- 1 month from selected date for now, or just all if DB is small.
    // For MVP, let's load current month's schedules.
    // Reactive to selectedDate changes.
    private val _currentMonth = MutableStateFlow(LocalDate.now().withDayOfMonth(1))
    
    val schedules = _currentMonth.combine(getSchedulesUseCase(
        LocalDate.of(2025, 1, 1), // Dummy start, logic needs improvement for dynamic range
        LocalDate.of(2030, 12, 31)
    )) { _, w -> w } // For now, just getting all relevant ones for simplicity if range is wide
    // Better: Observe a flow derived from current viewed month.

    // Actually, `getSchedulesInRange` returns a Flow. 
    // We should probably just expose a flow that updates when current month changes.
    // But room returns Flow.
    // Let's keep it simple: Load a 3-month window around the selected date? 
    // Or just load ALL schedules for MVP. It's just text data.
    
    val allSchedules: StateFlow<List<ScheduleEntity>> = getSchedulesUseCase(
        LocalDate.now().minusYears(1),
        LocalDate.now().plusYears(1)
    ).stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            initializeDefaultWorkTypesUseCase()
        }
    }

    fun onDateSelected(date: LocalDate) {
        _selectedDate.value = date
        // Update month view if needed
        if (date.year != _currentMonth.value.year || date.month != _currentMonth.value.month) {
            _currentMonth.value = date.withDayOfMonth(1)
        }
    }

    fun onWorkTypeSelected(workType: WorkTypeEntity, date: LocalDate = _selectedDate.value) {
        viewModelScope.launch {
            val schedule = ScheduleEntity(
                date = date.format(DateTimeFormatter.ISO_LOCAL_DATE),
                workTypeId = workType.id,
                workTypeName = workType.name,
                workTypeColor = workType.color
            )
            saveScheduleUseCase(schedule)
        }
    }

    fun deleteScheduleById(id: Long) {
        viewModelScope.launch {
            scheduleRepository.deleteScheduleById(id)
        }
    }

    fun addWorkType(name: String, icon: String, startTime: java.time.LocalTime, endTime: java.time.LocalTime, color: Int, is24Hour: Boolean = false) {
        viewModelScope.launch {
            try {
                val workType = WorkTypeEntity(
                    name = name,
                    icon = icon,
                    startTime = startTime,
                    endTime = endTime,
                    color = color,
                    isSystemDefault = false,
                    is24Hour = is24Hour
                )
                addWorkTypeUseCase(workType)
            } catch (e: Exception) {
                _error.value = e.message ?: context.getString(R.string.error_failed_add_work_type)
            }
        }
    }

    fun deleteWorkType(workType: WorkTypeEntity) {
        viewModelScope.launch {
            try {
                val result = deleteWorkTypeUseCase(workType)
                if (result is DeleteResult.Success) {
                    // Deleted successfully
                } else {
                    // Show dialog
                    _deleteResult.value = result
                }
            } catch (e: Exception) {
                _error.value = e.message ?: context.getString(R.string.error_failed_delete_work_type)
            }
        }
    }

    fun confirmDelete(workType: WorkTypeEntity) {
        viewModelScope.launch {
            try {
                deleteWorkTypeUseCase(workType, forceDelete = true)
                _deleteResult.value = null
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun replaceAndDelete(oldWorkType: WorkTypeEntity, newWorkType: WorkTypeEntity) {
        viewModelScope.launch {
            try {
                replaceWorkTypeUseCase(oldWorkType.id, newWorkType)
                deleteWorkTypeUseCase(oldWorkType, forceDelete = true)
                _deleteResult.value = null
            } catch (e: Exception) {
                _error.value = e.message
            }
        }
    }

    fun updateTargetTimes(bedtime: java.time.LocalDateTime?, waketime: java.time.LocalDateTime?) {
        val date = _selectedDate.value
        viewModelScope.launch {
            updateScheduleTimesUseCase(date, bedtime, waketime)
        }
    }
}
