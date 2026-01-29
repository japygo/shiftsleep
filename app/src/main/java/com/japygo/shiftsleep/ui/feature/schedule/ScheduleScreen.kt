package com.japygo.shiftsleep.ui.feature.schedule

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.foundation.combinedClickable
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import com.japygo.shiftsleep.R
import com.japygo.shiftsleep.data.local.entity.ScheduleEntity
import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.ui.theme.LavenderPrimary
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlinx.coroutines.launch
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Edit

enum class ScheduleViewMode {
    CALENDAR, WEEKLY
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel = hiltViewModel(),
    onNavigateToSleep: () -> Unit
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val workTypes by viewModel.workTypes.collectAsState()
    val schedules by viewModel.allSchedules.collectAsState()

    var showBottomSheet by remember { mutableStateOf(false) }
    var showAddWorkTypeDialog by remember { mutableStateOf(false) }
    var showDeleteConfirmDialog by remember { mutableStateOf<WorkTypeEntity?>(null) }
    var viewMode by remember { mutableStateOf(ScheduleViewMode.CALENDAR) }
    val errorString by viewModel.error.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    
    LaunchedEffect(errorString) {
        errorString?.let {
            snackbarHostState.showSnackbar(it)
            viewModel.clearError()
        }
    }

    // Filter schedules for the simplified calendar view
    fun getWorkIconsForDate(date: LocalDate): List<String> {
        val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
        return schedules.filter { it.date == dateStr }.map { schedule ->
            workTypes.find { it.id == schedule.workTypeId }?.icon ?: "❓"
        }
    }
    
    fun getWorkColorsForDate(date: LocalDate): List<Color> {
         val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
         return schedules.filter { it.date == dateStr }.map { Color(it.workTypeColor) }
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToSleep,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text(stringResource(R.string.sleep_mode_title))
            }
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            Text(
                text = stringResource(R.string.schedule_screen_title),
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 24.dp)
            )

            // 1. View Mode Toggle
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.End
            ) {
                SingleChoiceSegmentedButtonRow {
                    SegmentedButton(
                        selected = viewMode == ScheduleViewMode.CALENDAR,
                        onClick = { viewMode = ScheduleViewMode.CALENDAR },
                        shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2)
                    ) {
                        Text(stringResource(R.string.schedule_mode_calendar))
                    }
                    SegmentedButton(
                        selected = viewMode == ScheduleViewMode.WEEKLY,
                        onClick = { viewMode = ScheduleViewMode.WEEKLY },
                        shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2)
                    ) {
                        Text(stringResource(R.string.schedule_mode_weekly))
                    }
                }
            }

            if (viewMode == ScheduleViewMode.CALENDAR) {
                // 2. Simple Calendar View
                CalendarView(
                    selectedDate = selectedDate,
                    onDateSelected = { viewModel.onDateSelected(it) },
                    getWorkIcons = ::getWorkIconsForDate,
                    getWorkColors = ::getWorkColorsForDate
                )

                Spacer(modifier = Modifier.height(32.dp))

                // 3. Date Display
                val dateText = selectedDate.format(DateTimeFormatter.ofPattern("M/d (E)", Locale.getDefault()))
                
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(bottom = 16.dp)
                )

                // 4. Select Work Type
                Text(
                    text = stringResource(R.string.select_work_type_title),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                    modifier = Modifier.padding(bottom = 12.dp)
                )

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    items(workTypes) { workType ->
                        WorkTypeItem(
                            workType = workType,
                            isSelected = schedules.any { it.date == selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE) && it.workTypeId == workType.id },
                            onClick = { 
                                viewModel.onWorkTypeSelected(workType)
                                scope.launch {
                                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_schedule_saved))
                                }
                            },
                            onLongClick = { 
                                if (!workType.isSystemDefault) {
                                    showDeleteConfirmDialog = workType
                                }
                            }
                        )
                    }
                    
                    item {
                        Box(
                            modifier = Modifier
                                .width(80.dp)
                                .height(100.dp) // Approximate height to match items
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .clickable { showAddWorkTypeDialog = true },
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = "Add Work Type",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(32.dp))

                // 5. Target Sleep Detail & Adjustment
                val dailySchedules = schedules.filter { it.date == selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE) }
                if (dailySchedules.isNotEmpty()) {
                    Text(
                        text = "등록된 근무 (${dailySchedules.size})",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.7f),
                        modifier = Modifier.padding(bottom = 8.dp)
                    )
                    
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        dailySchedules.forEach { schedule ->
                            TargetSleepCard(
                                schedule = schedule,
                                onAdjustClick = { 
                                    // For now, simple adjustment. Logic for WHICH schedule to adjust needs refinement.
                                    showBottomSheet = true 
                                },
                                onDeleteClick = { viewModel.deleteScheduleById(schedule.id) }
                            )
                        }
                    }
                }
            } else {
                // Weekly View
                WeeklyScheduleView(
                    workTypes = workTypes,
                    schedules = schedules,
                    onWorkTypeSelected = { workType, date -> viewModel.onWorkTypeSelected(workType, date) }
                )
            }
        }
    }
    
    val selectedDateSchedules = schedules.filter { it.date == selectedDate.format(DateTimeFormatter.ISO_LOCAL_DATE) }
    // If multiple, just pick the first one to adjust for now in this MVP UI
    val currentScheduleForAdjustment = selectedDateSchedules.firstOrNull() 
    if (showBottomSheet && currentScheduleForAdjustment != null) {
        TimeAdjustmentBottomSheet(
            onDismiss = { showBottomSheet = false },
            onSave = { bedtime, waketime ->
                viewModel.updateTargetTimes(bedtime, waketime)
                showBottomSheet = false
            },
            initialBedtime = currentScheduleForAdjustment.targetBedtime ?: selectedDate.atTime(0, 0),
            initialWaketime = currentScheduleForAdjustment.targetWaketime ?: selectedDate.atTime(8, 0)
        )
    }
    
    if (showAddWorkTypeDialog) {
        AddWorkTypeDialog(
            onDismiss = { showAddWorkTypeDialog = false },
            onSave = { name, icon, startTime, endTime, color, is24Hour ->
                viewModel.addWorkType(name, icon, startTime, endTime, color, is24Hour)
                showAddWorkTypeDialog = false
                scope.launch {
                    snackbarHostState.showSnackbar(context.getString(R.string.snackbar_work_type_added))
                }
            }
        )
    }

    showDeleteConfirmDialog?.let { workType ->
        AlertDialog(
            onDismissRequest = { showDeleteConfirmDialog = null },
            title = { Text(stringResource(R.string.dialog_delete_work_type_title)) },
            text = { Text(stringResource(R.string.dialog_delete_work_type_message, workType.name)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        viewModel.deleteWorkType(workType)
                        showDeleteConfirmDialog = null
                        scope.launch {
                             snackbarHostState.showSnackbar(context.getString(R.string.snackbar_work_type_deleted))
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.dialog_delete_work_type_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirmDialog = null }) {
                    Text(stringResource(R.string.dialog_delete_work_type_cancel))
                }
            }
        )
    }
}

@Composable
fun TargetSleepCard(
    schedule: ScheduleEntity,
    onAdjustClick: () -> Unit,
    onDeleteClick: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = schedule.workTypeName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = stringResource(R.string.schedule_target_sleep_title),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.7f)
                    )
                }
                Row {
                    IconButton(onClick = onAdjustClick) {
                        Icon(Icons.Default.Edit, contentDescription = "Adjust")
                    }
                    IconButton(onClick = onDeleteClick) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = stringResource(R.string.schedule_bedtime_label), style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = schedule.targetBedtime?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: "--:--",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                Text(text = "→", style = MaterialTheme.typography.headlineSmall, modifier = Modifier.padding(top = 16.dp))
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(text = stringResource(R.string.schedule_waketime_label), style = MaterialTheme.typography.labelSmall)
                    Text(
                        text = schedule.targetWaketime?.format(DateTimeFormatter.ofPattern("HH:mm")) ?: "--:--",
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeAdjustmentBottomSheet(
    onDismiss: () -> Unit,
    onSave: (LocalDateTime, LocalDateTime) -> Unit,
    initialBedtime: LocalDateTime,
    initialWaketime: LocalDateTime
) {
    val sheetState = rememberModalBottomSheetState()
    var selectedBedtime by remember { mutableStateOf(initialBedtime.toLocalTime()) }
    var selectedWaketime by remember { mutableStateOf(initialWaketime.toLocalTime()) }
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp)
                .padding(bottom = 32.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(24.dp)
        ) {
            Text(
                text = stringResource(R.string.schedule_dialog_title),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )

            TimeInputRow(
                label = stringResource(R.string.schedule_bedtime_label),
                time = selectedBedtime,
                onTimeChange = { selectedBedtime = it }
            )
            
            TimeInputRow(
                label = stringResource(R.string.schedule_waketime_label),
                time = selectedWaketime,
                onTimeChange = { selectedWaketime = it }
            )

            Button(
                onClick = { 
                    val bedtime = initialBedtime.toLocalDate().atTime(selectedBedtime)
                    var waketime = initialBedtime.toLocalDate().atTime(selectedWaketime)
                    if (waketime.isBefore(bedtime)) {
                        waketime = waketime.plusDays(1)
                    }
                    onSave(bedtime, waketime)
                },
                modifier = Modifier.fillMaxWidth().height(56.dp)
            ) {
                Text(stringResource(R.string.schedule_save))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeInputRow(label: String, time: LocalTime, onTimeChange: (LocalTime) -> Unit) {
    var showPicker by remember { mutableStateOf(false) }
    
    if (showPicker) {
        val timePickerState = rememberTimePickerState(
            initialHour = time.hour,
            initialMinute = time.minute,
            is24Hour = true
        )
        AlertDialog(
            onDismissRequest = { showPicker = false },
            confirmButton = {
                TextButton(onClick = { 
                    onTimeChange(LocalTime.of(timePickerState.hour, timePickerState.minute))
                    showPicker = false
                }) {
                    Text("OK")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPicker = false }) {
                    Text("Cancel")
                }
            },
            text = {
                TimePicker(state = timePickerState)
            }
        )
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable { showPicker = true }
            .padding(16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Text(
            text = time.format(DateTimeFormatter.ofPattern("HH:mm")),
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

@Composable
fun CalendarView(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    getWorkIcons: (LocalDate) -> List<String>,
    getWorkColors: (LocalDate) -> List<Color>
) {
    val firstDayOfMonth = selectedDate.withDayOfMonth(1)
    val lastDayOfMonth = selectedDate.withDayOfMonth(selectedDate.lengthOfMonth())
    val paddingDays = firstDayOfMonth.dayOfWeek.value % 7

    Column {
        Text(
            text = selectedDate.format(DateTimeFormatter.ofPattern("yyyy. M")),
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 16.dp),
            textAlign = TextAlign.Center
        )
        
        val weekdays = listOf(
            R.string.day_sun, R.string.day_mon, R.string.day_tue, R.string.day_wed,
            R.string.day_thu, R.string.day_fri, R.string.day_sat
        )
        
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            weekdays.forEach { dayRes ->
                Text(
                    text = stringResource(dayRes),
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        
        Spacer(modifier = Modifier.height(8.dp))

        LazyVerticalGrid(
            columns = GridCells.Fixed(7),
            modifier = Modifier.fillMaxWidth().height(300.dp) 
        ) {
            items(paddingDays) {
                Box(modifier = Modifier.aspectRatio(1f))
            }
            
            items(lastDayOfMonth.dayOfMonth) { dayOffset ->
                val day = dayOffset + 1
                val date = firstDayOfMonth.withDayOfMonth(day)
                val isSelected = date == selectedDate
                val workIcons = getWorkIcons(date)
                val workColors = getWorkColors(date)
                
                Box(
                    modifier = Modifier
                        .aspectRatio(1f)
                        .padding(2.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface)
                        .clickable { onDateSelected(date) },
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = day.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.Center) {
                            workIcons.take(2).forEach { icon ->
                                Text(text = icon, fontSize = 10.sp)
                            }
                            if (workIcons.size > 2) {
                                Text(text = "+", fontSize = 10.sp, fontWeight = FontWeight.Bold)
                            }
                        }
                        
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(top = 2.dp)
                        ) {
                            workColors.take(3).forEach { color ->
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 1.dp)
                                        .size(4.dp)
                                        .background(color, CircleShape)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WeeklyScheduleView(
    workTypes: List<WorkTypeEntity>,
    schedules: List<ScheduleEntity>,
    onWorkTypeSelected: (WorkTypeEntity, LocalDate) -> Unit
) {
    var startOfWeek by remember { mutableStateOf(LocalDate.now().with(java.time.DayOfWeek.MONDAY)) }
    val days = (0..6).map { startOfWeek.plusDays(it.toLong()) }
    
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(onClick = { startOfWeek = startOfWeek.plusWeeks(-1) }) {
                Text("<")
            }
            val weekTitle = if (startOfWeek == LocalDate.now().with(java.time.DayOfWeek.MONDAY)) {
                stringResource(R.string.schedule_this_week)
            } else if (startOfWeek == LocalDate.now().with(java.time.DayOfWeek.MONDAY).plusWeeks(1)) {
                stringResource(R.string.schedule_next_week)
            } else {
                "${startOfWeek.format(DateTimeFormatter.ofPattern("M/d"))} - ${startOfWeek.plusDays(6).format(DateTimeFormatter.ofPattern("M/d"))}"
            }
            Text(
                text = weekTitle,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            TextButton(onClick = { startOfWeek = startOfWeek.plusWeeks(1) }) {
                Text(">")
            }
        }
        
        androidx.compose.foundation.lazy.LazyColumn(
            verticalArrangement = Arrangement.spacedBy(16.dp),
            contentPadding = PaddingValues(bottom = 16.dp)
        ) {
            items(days) { date ->
                val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
                val dailySchedules = schedules.filter { it.date == dateStr }
                
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(bottom = 8.dp)
                        ) {
                            Text(
                                text = date.format(DateTimeFormatter.ofPattern("E M/d")),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.width(70.dp)
                            )
                            
                            dailySchedules.forEach { schedule ->
                                val workType = workTypes.find { it.id == schedule.workTypeId }
                                if (workType != null) {
                                    Surface(
                                        color = Color(workType.color).copy(alpha = 0.2f),
                                        shape = RoundedCornerShape(4.dp),
                                        modifier = Modifier.padding(end = 4.dp)
                                    ) {
                                        Text(
                                            text = "${workType.icon} ${workType.name}",
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color(workType.color)
                                        )
                                    }
                                }
                            }
                        }
                        
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(workTypes) { workType ->
                                val isSelected = dailySchedules.any { it.workTypeId == workType.id }
                                FilterChip(
                                    selected = isSelected,
                                    onClick = { onWorkTypeSelected(workType, date) },
                                    label = { Text(text = workType.icon, fontSize = 16.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = Color(workType.color).copy(alpha = 0.4f),
                                        selectedLabelColor = Color(workType.color)
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun WorkTypeItem(
    workType: WorkTypeEntity,
    isSelected: Boolean = false,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val haptic = LocalHapticFeedback.current
    
    Column(
        modifier = Modifier
            .width(80.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) MaterialTheme.colorScheme.primary.copy(alpha = 0.1f) else MaterialTheme.colorScheme.surfaceVariant)
            .border(
                width = 2.dp,
                color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Transparent,
                shape = RoundedCornerShape(12.dp)
            )
            .combinedClickable(
                onClick = onClick,
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    onLongClick()
                }
            )
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(contentAlignment = Alignment.BottomEnd) {
            Text(
                text = workType.icon,
                fontSize = 32.sp,
                modifier = Modifier.padding(bottom = 8.dp)
            )
            if (workType.color != Color.Transparent.toArgb()) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .background(Color(workType.color), CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape)
                )
            }
        }
        Text(
            text = workType.name,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1
        )
        Text(
            text = "${workType.startTime.format(DateTimeFormatter.ofPattern("HH:mm"))}",
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
        )
    }
}
