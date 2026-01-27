package com.japygo.shiftsleep.ui.feature.schedule

import androidx.compose.foundation.background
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
import com.japygo.shiftsleep.R
import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import com.japygo.shiftsleep.ui.theme.LavenderPrimary
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun ScheduleScreen(
    viewModel: ScheduleViewModel = hiltViewModel(),
    onNavigateToSleep: () -> Unit
) {
    val selectedDate by viewModel.selectedDate.collectAsState()
    val workTypes by viewModel.workTypes.collectAsState()
    val schedules by viewModel.allSchedules.collectAsState()

    // Filter schedules for the simplified calendar view
    fun getWorkTypeForDate(date: LocalDate): String? {
        val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
        return schedules.find { it.date == dateStr }?.let { schedule ->
            workTypes.find { it.id == schedule.workTypeId }?.icon
        }
    }
    
    fun getWorkColorForDate(date: LocalDate): Color {
         val dateStr = date.format(DateTimeFormatter.ISO_LOCAL_DATE)
         val colorInt = schedules.find { it.date == dateStr }?.workTypeColor
         return if (colorInt != null) Color(colorInt) else Color.Transparent
    }

    Scaffold(
        floatingActionButton = {
            ExtendedFloatingActionButton(
                onClick = onNavigateToSleep,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Text(stringResource(R.string.sleep_mode_title)) // Reuse "Sleep Mode" string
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

            // Simple Calendar View
            CalendarView(
                selectedDate = selectedDate,
                onDateSelected = { viewModel.onDateSelected(it) },
                getWorkIcon = ::getWorkTypeForDate,
                getWorkColor = ::getWorkColorForDate
            )

            Spacer(modifier = Modifier.height(32.dp))

            // Date Display
            val dateText = selectedDate.format(DateTimeFormatter.ofPattern("M/d (E)", Locale.getDefault()))
            
            Text(
                text = dateText,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary,
                modifier = Modifier.padding(bottom = 16.dp)
            )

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
                        onClick = { viewModel.onWorkTypeSelected(workType) }
                    )
                }
            }
        }
    }
}

@Composable
fun CalendarView(
    selectedDate: LocalDate,
    onDateSelected: (LocalDate) -> Unit,
    getWorkIcon: (LocalDate) -> String?,
    getWorkColor: (LocalDate) -> Color
) {
    val firstDayOfMonth = selectedDate.withDayOfMonth(1)
    val lastDayOfMonth = selectedDate.withDayOfMonth(selectedDate.lengthOfMonth())
    
    // Days padding at start of month
    // Modulo 7 to handle if dayOfWeek is 7 (Sun). 7%7 = 0.
    // If we want Sun start:
    // Sun=7 -> 0 padding. Mon=1 -> 1 padding.
    val paddingDays = firstDayOfMonth.dayOfWeek.value % 7

    val totalDays = paddingDays + lastDayOfMonth.dayOfMonth
    
    Column {
        // Month Header
        Text(
            text = selectedDate.format(DateTimeFormatter.ofPattern("yyyy. M")), // Internationally safe format
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.padding(bottom = 16.dp),
            textAlign = TextAlign.Center
        )
        
        // Weekday Headers
        // Use string array or individual resources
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
            // Padding items
            items(paddingDays) {
                Box(modifier = Modifier.aspectRatio(1f))
            }
            
            // Day items
            items(lastDayOfMonth.dayOfMonth) { dayOffset ->
                val day = dayOffset + 1
                val date = firstDayOfMonth.withDayOfMonth(day)
                val isSelected = date == selectedDate
                val workIcon = getWorkIcon(date)
                val workColor = getWorkColor(date)
                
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
                        if (workIcon != null) {
                            Text(text = workIcon, fontSize = 12.sp)
                        } 
                        // Dot indicator
                        if (workColor != Color.Transparent && workIcon == null) {
                            Box(modifier = Modifier.size(4.dp).background(workColor, CircleShape))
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
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(80.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(onClick = onClick)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = workType.icon,
            fontSize = 32.sp,
            modifier = Modifier.padding(bottom = 8.dp)
        )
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
