package com.japygo.shiftsleep.ui.feature.analysis

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.hilt.navigation.compose.hiltViewModel
import com.japygo.shiftsleep.R
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import com.japygo.shiftsleep.ui.components.*
import java.time.format.DateTimeFormatter
import kotlin.math.cos
import kotlin.math.sin

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepAnalysisScreen(
    onNavigateBack: () -> Unit,
    viewModel: SleepAnalysisViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsState()

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.analysis_title),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(imageVector = androidx.compose.material.icons.Icons.Default.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            )
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (val state = uiState) {
                is SleepSessionUiState.Loading -> {
                    CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                }
                is SleepSessionUiState.Empty -> {
                    Text(
                        text = stringResource(R.string.analysis_empty_msg),
                        modifier = Modifier.align(Alignment.Center)
                    )
                    Button(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp)
                    ) {
                        Text(stringResource(R.string.analysis_btn_back))
                    }
                }
                is SleepSessionUiState.Success -> {
                    SleepSessionContent(
                        session = state.session,
                        logs = state.logs,
                        napPrescription = state.napPrescription,
                        lightTherapyAdvice = state.lightTherapyAdvice,
                        caffeineLimitTime = state.caffeineLimitTime,
                        onDone = onNavigateBack
                    )
                }
            }
        }
    }
}

@Composable
fun SleepSessionContent(
    session: SleepSessionEntity,
    logs: List<com.japygo.shiftsleep.data.local.entity.SleepLogEntity> = emptyList(),
    napPrescription: com.japygo.shiftsleep.domain.model.NapPrescription? = null,
    lightTherapyAdvice: com.japygo.shiftsleep.domain.model.LightTherapyAdvice? = null,
    caffeineLimitTime: java.time.LocalDateTime? = null,
    onDone: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(24.dp)
    ) {
        // 1. Date & Time Header
        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f))
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = session.startTime.format(DateTimeFormatter.ofPattern("EEEE, MMM dd")),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "${session.startTime.format(DateTimeFormatter.ofPattern("HH:mm"))} - ${session.endTime.format(DateTimeFormatter.ofPattern("HH:mm"))}",
                    style = MaterialTheme.typography.bodyLarge,
                    fontWeight = FontWeight.Medium
                )
            }
        }

        // 2. Main Score Gauge (5-Tier)
        val (gradeRes, gradeColor) = when {
            session.sleepScore >= 90 -> Pair(R.string.analysis_grade_highest, Color(0xFF4CAF50)) // Highest
            session.sleepScore >= 75 -> Pair(R.string.analysis_grade_excellent, Color(0xFF81C784)) // Excellent
            session.sleepScore >= 60 -> Pair(R.string.analysis_grade_normal, Color(0xFFFFC107)) // Normal
            session.sleepScore >= 40 -> Pair(R.string.analysis_grade_poor, Color(0xFFFF9800)) // Poor
            else -> Pair(R.string.analysis_grade_bad, Color(0xFFF44336)) // Bad
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(220.dp)
        ) {
            CircularProgressIndicator(
                progress = { 1f },
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.outlineVariant,
                strokeWidth = 16.dp,
                strokeCap = StrokeCap.Round
            )
            CircularProgressIndicator(
                progress = { session.sleepScore / 100f },
                modifier = Modifier.fillMaxSize(),
                color = gradeColor,
                strokeWidth = 16.dp,
                strokeCap = StrokeCap.Round
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = "${session.sleepScore}",
                    style = MaterialTheme.typography.displayLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = stringResource(gradeRes),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = gradeColor
                )
                // Stars
                Row {
                    val stars = when {
                        session.sleepScore >= 90 -> 5
                        session.sleepScore >= 75 -> 4
                        session.sleepScore >= 60 -> 3
                        session.sleepScore >= 40 -> 2
                        else -> 1
                    }
                    repeat(stars) {
                        Text("★", color = gradeColor, fontSize = 16.sp)
                    }
                    repeat(5 - stars) {
                        Text("☆", color = Color.Gray.copy(alpha=0.5f), fontSize = 16.sp)
                    }
                }
            }
        }

        // 3. Detailed Stats Grid
        Text(
            text = "상세 지표",
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )
        
        DetailedStatsGrid(session)

        // 4. Sleep Timeline (Graph)
        Text(
            text = stringResource(R.string.analysis_timeline_label),
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.align(Alignment.Start)
        )
        SleepTimelineGraph(session, logs)

        // 5. Prescription Cards (Only if score is low)
        if (session.sleepScore < 70) {
            Text(
                text = "추천 재처방",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.align(Alignment.Start)
            )
            
            napPrescription?.let {
                NapSuggestionCard(prescription = it, onSetAlarmFallback = {})
            }
            
            lightTherapyAdvice?.let { advice ->
                LightTherapyCard(advice = advice)
            }
            
            caffeineLimitTime?.let { limitTime ->
                CaffeineStatusCard(limitTime = limitTime)
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        Button(
            onClick = onDone,
            modifier = Modifier.fillMaxWidth().height(56.dp),
            shape = RoundedCornerShape(12.dp)
        ) {
            Text(stringResource(R.string.analysis_done), style = MaterialTheme.typography.titleMedium)
        }
    }
}

@Composable
fun DetailedStatsGrid(session: SleepSessionEntity) {
    val stats = listOf(
        StatData(stringResource(R.string.analysis_stat_duration), "${session.durationMinutes / 60}h ${session.durationMinutes % 60}m", session.scoreQuantity),
        StatData(stringResource(R.string.analysis_stat_efficiency), "${(session.scoreEfficiency)}%", session.scoreEfficiency),
        StatData(stringResource(R.string.analysis_stat_deep), "${session.scoreDeep}%", session.scoreDeep),
        StatData(stringResource(R.string.analysis_stat_snoring), "${session.snoringMinutes}m", 100 - (session.snoringMinutes * 2).coerceAtMost(100)),
        StatData(stringResource(R.string.analysis_stat_noise), "${session.noiseEvents}", 100 - (session.noiseEvents * 10).coerceAtMost(100))
    )

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        for (i in stats.indices step 2) {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                StatCard(stats[i], modifier = Modifier.weight(1f))
                if (i + 1 < stats.size) {
                    StatCard(stats[i + 1], modifier = Modifier.weight(1f))
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
    }
}

data class StatData(val label: String, val value: String, val score: Int)

@Composable
fun StatCard(data: StatData, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(modifier = Modifier.padding(12.dp)) {
            Text(text = data.label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Text(text = data.value, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(4.dp))
            LinearProgressIndicator(
                progress = { data.score / 100f },
                modifier = Modifier.fillMaxWidth().height(4.dp).clip(CircleShape),
                color = if (data.score >= 70) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error,
                trackColor = MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}

@Composable
fun SleepTimelineGraph(
    session: SleepSessionEntity,
    logs: List<com.japygo.shiftsleep.data.local.entity.SleepLogEntity> = emptyList()
) {
    if (logs.isEmpty()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(120.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center
        ) {
            Text("No detailed log data", style = MaterialTheme.typography.bodySmall)
        }
        return
    }
    // Process logs: Filter Movement and Audio
    // Normalize time to 0..1 based on session duration
    val startTime = session.startTime
    val durationMin = session.durationMinutes.coerceAtLeast(1)
    
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(150.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(8.dp))
    ) {
        val width = size.width
        val height = size.height
        
        // Group logs into buckets (e.g., 5-minute buckets) for smoother graph
        val buckets = 50 
        val bucketWidth = width / buckets
        val bucketDurationMinutes = durationMin.toDouble() / buckets
        
        for (i in 0 until buckets) {
            val bucketStartMin = i * bucketDurationMinutes
            val bucketEndMin = (i + 1) * bucketDurationMinutes
            
            // Filter logs in this bucket
            val logsInBucket = logs.filter { log ->
                val logMin = java.time.temporal.ChronoUnit.MINUTES.between(startTime, log.timestamp)
                logMin >= bucketStartMin && logMin < bucketEndMin
            }
            
            val maxMovement = logsInBucket
                .filter { it.type == com.japygo.shiftsleep.data.local.entity.LogType.MOVEMENT }
                .maxOfOrNull { it.value } ?: 0f
                
            val maxAudio = logsInBucket
                .filter { it.type == com.japygo.shiftsleep.data.local.entity.LogType.AUDIO }
                .maxOfOrNull { it.value } ?: 0f
            
            // Determine Color & Height
            val activityScore = (maxMovement * 10) + (maxAudio / 2) // Rough heuristic
            
            val stageHeightRatio = when {
                activityScore > 50 -> 0.2f // Awake/Disturbed
                activityScore > 20 -> 0.5f // Light
                else -> 0.9f // Deep
            }
             
            val color = when {
                activityScore > 50 -> Color(0xFFEF5350) // Red (Awake/Noise)
                activityScore > 20 -> Color(0xFF42A5F5) // Blue (Light)
                else -> Color(0xFF3F51B5) // Indigo (Deep)
            }
            
            val barHeight = height * stageHeightRatio
            
            drawRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(i * bucketWidth, height - barHeight),
                size = androidx.compose.ui.geometry.Size(bucketWidth - 1f, barHeight)
            )
        }
    }
    
    // Legend
    Row(
        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        LegendItem(Color(0xFF3F51B5), stringResource(R.string.analysis_stage_deep))
        Spacer(modifier = Modifier.width(16.dp))
        LegendItem(Color(0xFF03A9F4), stringResource(R.string.analysis_stage_light))
        Spacer(modifier = Modifier.width(16.dp))
        LegendItem(Color(0xFFF44336), stringResource(R.string.analysis_stage_snore))
    }
}

@Composable
fun LegendItem(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(modifier = Modifier.size(10.dp).clip(CircleShape).background(color))
        Spacer(modifier = Modifier.width(4.dp))
        Text(text = label, style = MaterialTheme.typography.labelSmall)
    }
}
