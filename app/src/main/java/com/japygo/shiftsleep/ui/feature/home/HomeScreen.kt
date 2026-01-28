package com.japygo.shiftsleep.ui.feature.home

import androidx.compose.foundation.background
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Bedtime
import androidx.compose.material.icons.filled.CalendarToday
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Lightbulb
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.StrokeCap
import java.time.format.DateTimeFormatter
import java.time.LocalTime

import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import android.provider.Settings
import android.net.Uri
import android.view.View
import androidx.compose.ui.res.stringResource
import com.japygo.shiftsleep.R
import android.provider.AlarmClock
import com.japygo.shiftsleep.domain.model.NapPrescription
import com.japygo.shiftsleep.domain.model.SWSDType
import com.japygo.shiftsleep.domain.model.SleepAdjustment
import com.japygo.shiftsleep.domain.model.AdjustmentType
import com.japygo.shiftsleep.domain.model.AdjustmentReason
import com.japygo.shiftsleep.domain.model.NapReason
import com.japygo.shiftsleep.domain.model.NapType
import com.japygo.shiftsleep.domain.model.LightTherapyAdvice
import com.japygo.shiftsleep.domain.model.LightTherapyType
import com.japygo.shiftsleep.domain.model.LightTherapyTiming
import com.japygo.shiftsleep.domain.model.LightTherapyReason
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    onNavigateToSleep: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToAnalysis: () -> Unit,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val trackingFailure by viewModel.trackingFailureOccurred.collectAsState(initial = false)
    val context = LocalContext.current

    if (trackingFailure) {
        AlertDialog(
            onDismissRequest = { viewModel.dismissTrackingFailure() },
            title = { Text(stringResource(R.string.dialog_tracking_stopped_title)) },
            text = { Text(stringResource(R.string.dialog_tracking_stopped_message)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.dismissTrackingFailure()
                    val intent = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                        data = Uri.fromParts("package", context.packageName, null)
                    }
                    context.startActivity(intent)
                }) {
                    Text(stringResource(R.string.dialog_action_settings))
                }
            },
            dismissButton = {
                TextButton(onClick = { viewModel.dismissTrackingFailure() }) {
                    Text(stringResource(R.string.dialog_action_close))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { 
                    Text(
                        stringResource(R.string.app_name),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                actions = {
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                    containerColor = Color.Transparent
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .padding(16.dp)
        ) {
            when (val state = uiState) {
                is HomeUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is HomeUiState.Success -> {
                    HomeContent(
                        state = state,
                        onNavigateToSleep = onNavigateToSleep,
                        onNavigateToSchedule = onNavigateToSchedule,
                        onNavigateToAnalysis = onNavigateToAnalysis,
                        onSetAlarmFallback = { time -> viewModel.scheduleNapAlarm(time) }
                    )
                }
            }
        }
    }
}

@Composable
fun HomeContent(
    state: HomeUiState.Success,
    onNavigateToSleep: () -> Unit,
    onNavigateToSchedule: () -> Unit,
    onNavigateToAnalysis: () -> Unit,
    onSetAlarmFallback: (LocalTime) -> Unit
) {
    LazyColumn(
        verticalArrangement = Arrangement.spacedBy(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding = PaddingValues(bottom = 32.dp)
    ) {
        // 1. Header
        item {
            Text(
                text = stringResource(R.string.home_greeting),
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 4.dp),
                color = MaterialTheme.colorScheme.onBackground
            )
        }

        // 2. Energy Gauge
        item {
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .size(240.dp)
                    .clip(CircleShape)
                    .background(
                        androidx.compose.ui.graphics.Brush.radialGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                                Color.Transparent
                            )
                        )
                    )
            ) {
                val progress = state.energyLevel / 100f
                val tealStart = com.japygo.shiftsleep.ui.theme.EnergyTealStart
                val tealEnd = com.japygo.shiftsleep.ui.theme.EnergyTealEnd
                val trackColor = MaterialTheme.colorScheme.surfaceVariant
                
                Canvas(modifier = Modifier.fillMaxSize().padding(24.dp)) {
                    val strokeWidth = 20.dp.toPx()
                    val diameter = size.minDimension
                    val topLeftOffset = androidx.compose.ui.geometry.Offset(
                        (size.width - diameter) / 2,
                        (size.height - diameter) / 2
                    )
                    val sizeSq = androidx.compose.ui.geometry.Size(diameter, diameter)

                    // Track
                    drawArc(
                        color = trackColor,
                        startAngle = -90f,
                        sweepAngle = 360f,
                        useCenter = false,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round),
                        topLeft = topLeftOffset,
                        size = sizeSq
                    )
                    
                    // Progress with Gradient
                    // Use vertical gradient for robust visual
                    drawArc(
                        brush = androidx.compose.ui.graphics.Brush.verticalGradient(
                            colors = listOf(tealStart, tealEnd)
                        ),
                        startAngle = -90f,
                        sweepAngle = 360f * progress,
                        useCenter = false,
                        style = Stroke(strokeWidth, cap = StrokeCap.Round),
                        topLeft = topLeftOffset,
                        size = sizeSq
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "${state.energyLevel}%",
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Bold,
                        color = com.japygo.shiftsleep.ui.theme.EnergyTealEnd
                    )
                    Text(
                        text = stringResource(R.string.home_body_battery),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 2.5 Nap Suggestion Card
        item {
            state.napPrescription?.let {
                NapSuggestionCard(
                    prescription = it,
                    onSetAlarmFallback = onSetAlarmFallback
                )
            }
        }

        // 2.6 Phototherapy Card
        item {
            state.lightTherapyAdvice?.let { advice ->
                LightTherapyCard(advice)
            }
        }

        // 2.7 Caffeine Guidance
        item {
            state.caffeineLimitTime?.let { limitTime ->
                CaffeineStatusCard(limitTime)
            }
        }

        // 2.8 SWSD Warning (Long-term Trend)
        item {
            if (state.swsdType != SWSDType.NONE) {
                SWSDWarningCard(state.swsdType)
            }
        }

        // 3. Next Sleep Schedule Card (Primary Action)
        item {
            if (state.upcomingSleepTarget != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    elevation = CardDefaults.cardElevation(defaultElevation = 8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .background(
                                androidx.compose.ui.graphics.Brush.horizontalGradient(
                                    colors = listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.primaryContainer
                                    )
                                )
                            )
                            .padding(20.dp)
                    ) {
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Default.Bedtime, 
                                    contentDescription = null, 
                                    tint = MaterialTheme.colorScheme.onPrimary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.home_upcoming_sleep),
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            }
                            Spacer(modifier = Modifier.height(16.dp))
                            
                            val start = state.upcomingSleepTarget.start
                            val end = state.upcomingSleepTarget.endInclusive
                            val formatter = DateTimeFormatter.ofPattern("HH:mm")

                            // Adjustment Notice
                            state.sleepAdjustment?.let { adjustment ->
                                if (adjustment.type == AdjustmentType.ADVANCE) {
                                    val message = when (val reason = adjustment.reason) {
                                        is AdjustmentReason.HighDebt -> stringResource(R.string.adj_reason_high_debt, reason.debt, reason.advance)
                                        is AdjustmentReason.ModerateDebt -> stringResource(R.string.adj_reason_moderate_debt)
                                        is AdjustmentReason.NapRecovered -> stringResource(R.string.adj_reason_nap_recovered)
                                        is AdjustmentReason.Optimal -> stringResource(R.string.adj_reason_optimal)
                                    }
                                    
                                    Text(
                                        text = "⚡ $message",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        fontWeight = FontWeight.Bold,
                                        modifier = Modifier.padding(bottom = 8.dp)
                                    )
                                }
                            }

                            // Sleep Duration Warning
                            if (state.sleepWarningStatus != SleepWarningStatus.None) {
                                val warningMessage = when (state.sleepWarningStatus) {
                                    SleepWarningStatus.Insufficient -> stringResource(R.string.warning_insufficient_sleep)
                                    SleepWarningStatus.Excessive -> stringResource(R.string.warning_excessive_sleep)
                                    else -> ""
                                }
                                Text(
                                    text = warningMessage,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.errorContainer, // Make it pop against primary background? 
                                    // Actually background is Primary gradient. 
                                    // PrimaryContainer text might be better or Error container on Primary?
                                    // Let's use a custom color or tertiaryContainer again which is readable on Primary.
                                    // Or just Color.Yellow / Color.Red
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                            
                            
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text(
                                        text = stringResource(R.string.home_bedtime),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        text = start.format(formatter),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                                Icon(
                                    Icons.Default.ChevronRight, 
                                    contentDescription = null, 
                                    tint = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.6f)
                                )
                                Column(horizontalAlignment = Alignment.End) {
                                    Text(
                                        text = stringResource(R.string.home_wake_up),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.8f)
                                    )
                                    Text(
                                        text = end.format(formatter),
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 4. Quick Actions
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                // Sleep Button
                Card(
                    onClick = onNavigateToSleep,
                    modifier = Modifier.weight(1f).height(100.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                    Box(
                        contentAlignment = Alignment.Center, 
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(stringResource(R.string.home_start_sleep), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
                
                // Schedule Button
                Card(
                    onClick = onNavigateToSchedule,
                    modifier = Modifier.weight(1f).height(100.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHigh)
                ) {
                     Box(
                        contentAlignment = Alignment.Center, 
                        modifier = Modifier.fillMaxSize()
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(Icons.Default.CalendarToday, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(stringResource(R.string.home_schedule), style = MaterialTheme.typography.titleMedium)
                        }
                    }
                }
            }
        }

        // 5. Insight Card
        item {
            Card(
                onClick = onNavigateToAnalysis,
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(modifier = Modifier.padding(20.dp)) {
                    Text(
                        text = stringResource(R.string.home_sleep_insight),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.height(12.dp))
                    
                    if (state.lastSleepSession != null) {
                        Text(
                            text = stringResource(R.string.home_last_night_score, state.lastSleepSession.sleepScore),
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = state.sleepAdvice.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = state.sleepAdvice.message,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    
                    if (state.sleepAdvice.action.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(12.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                           Icon(
                                androidx.compose.material.icons.Icons.Default.Lightbulb, 
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                           Text(
                                text = state.sleepAdvice.action,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun NapSuggestionCard(
    prescription: NapPrescription,
    onSetAlarmFallback: (LocalTime) -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.tertiaryContainer),
        elevation = CardDefaults.cardElevation(defaultElevation = 4.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Lightbulb, // Using Lightbulb as metaphor for energy/idea
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onTertiaryContainer
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.nap_recommendation_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onTertiaryContainer
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            
            Text(
                text = "${getNapTypeDescription(prescription.type)} (${prescription.duration} min)",
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onTertiaryContainer
            )
            Spacer(modifier = Modifier.height(4.dp))
            
            val reasonMessage = when (prescription.reason) {
                NapReason.MicroAlertness -> stringResource(R.string.nap_reason_micro_alertness)
                NapReason.MicroFatigue -> stringResource(R.string.nap_reason_micro_fatigue)
                NapReason.PowerRecovery -> stringResource(R.string.nap_reason_power_recovery)
                NapReason.FullRestoration -> stringResource(R.string.nap_reason_full_restoration)
            }
            
            Text(
                text = "Recommended at ${prescription.time.format(DateTimeFormatter.ofPattern("HH:mm"))}\n$reasonMessage",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onTertiaryContainer.copy(alpha = 0.8f)
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            val napTypeDesc = getNapTypeDescription(prescription.type)
            Button(
                onClick = {
                    val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                        putExtra(AlarmClock.EXTRA_MESSAGE, "ShiftSleep: $napTypeDesc")
                        putExtra(AlarmClock.EXTRA_HOUR, prescription.time.hour)
                        putExtra(AlarmClock.EXTRA_MINUTES, prescription.time.minute)
                        putExtra(AlarmClock.EXTRA_SKIP_UI, true)
                        // Add flag to start in new task to prevent back stack issues
                        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                    }
                    try {
                        context.startActivity(intent)
                        android.widget.Toast.makeText(context, "Alarm set for ${prescription.time}", android.widget.Toast.LENGTH_SHORT).show()
                    } catch (e: android.content.ActivityNotFoundException) {
                         // Fallback: Use internal AlarmScheduler to notify user
                         onSetAlarmFallback(prescription.time)
                         android.widget.Toast.makeText(context, "Using app notification for alarm", android.widget.Toast.LENGTH_SHORT).show()
                    }
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.tertiaryContainer
                ),
                modifier = Modifier.align(Alignment.End)
            ) {
                Text(stringResource(R.string.nap_set_alarm))
            }
        }
    }
}

@Composable
fun getNapTypeDescription(type: NapType): String {
    return when (type) {
        NapType.MICRO_NAP -> stringResource(R.string.nap_type_micro)
        NapType.POWER_NAP -> stringResource(R.string.nap_type_power)
        NapType.FULL_CYCLE -> stringResource(R.string.nap_type_full)
    }
}

@Composable
fun LightTherapyCard(advice: LightTherapyAdvice) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (advice.type == LightTherapyType.SEEK_LIGHT) "☀️" else "🕶️",
                    style = MaterialTheme.typography.displaySmall
                )
                Spacer(modifier = Modifier.width(12.dp))
                Column {
                    Text(
                        text = stringResource(R.string.pt_title),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = when (advice.timing) {
                            LightTherapyTiming.WakeUp -> stringResource(R.string.pt_timing_wake_up)
                            LightTherapyTiming.Evening -> stringResource(R.string.pt_timing_evening)
                            LightTherapyTiming.PostWork -> stringResource(R.string.pt_timing_post_work)
                        },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            val message = when (advice.reason) {
                LightTherapyReason.CircadianAdvance -> stringResource(R.string.pt_reason_advance, advice.durationMinutes)
                LightTherapyReason.CircadianDelay -> stringResource(R.string.pt_reason_delay, advice.durationMinutes)
                LightTherapyReason.Alertness -> stringResource(R.string.pt_reason_alertness, advice.durationMinutes)
                LightTherapyReason.MelatoninPreservation -> stringResource(R.string.pt_reason_melatonin)
            }
            
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f)
            )
        }
    }
}

@Composable
fun CaffeineStatusCard(limitTime: java.time.LocalDateTime) {
    val now = java.time.LocalDateTime.now()
    val isCaffeineAllowed = now.isBefore(limitTime)
    
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (isCaffeineAllowed) 
                MaterialTheme.colorScheme.secondaryContainer 
            else 
                MaterialTheme.colorScheme.errorContainer
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = if (isCaffeineAllowed) "☕" else "🚫",
                style = MaterialTheme.typography.displaySmall
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column {
                Text(
                    text = if (isCaffeineAllowed) stringResource(R.string.caffeine_status_ok) else stringResource(R.string.caffeine_status_avoid),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (isCaffeineAllowed) 
                        MaterialTheme.colorScheme.onSecondaryContainer 
                    else 
                        MaterialTheme.colorScheme.onErrorContainer
                )
                Text(
                    text = "Cutoff: ${limitTime.format(java.time.format.DateTimeFormatter.ofPattern("HH:mm"))}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = if (isCaffeineAllowed) 
                        MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
                    else 
                        MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.8f)
                )
            }
        }
    }
}


@Composable
fun SWSDWarningCard(type: SWSDType) {
    if (type == SWSDType.NONE) return

    val (containerColor, contentColor, titleRes, msgRes) = when (type) {
        SWSDType.HIGH_RISK -> Quadruple(
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
            R.string.swsd_title_high,
            R.string.swsd_msg_high
        )
        SWSDType.MEDIUM_RISK -> Quadruple(
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
            R.string.swsd_title_medium,
            R.string.swsd_msg_medium
        )
        else -> return
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = containerColor
        )
    ) {
        Column(
            modifier = Modifier.padding(16.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Default.Warning,
                    contentDescription = null,
                    tint = contentColor
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(titleRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = contentColor
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(msgRes),
                style = MaterialTheme.typography.bodyMedium,
                color = contentColor
            )
        }
    }
}

data class Quadruple<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)
