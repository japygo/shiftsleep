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
                colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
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
                        text = "No sleep data available.",
                        modifier = Modifier.align(Alignment.Center)
                    )
                    Button(
                        onClick = onNavigateBack,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .padding(16.dp)
                    ) {
                        Text("Go Back")
                    }
                }
                is SleepSessionUiState.Success -> {
                    SleepSessionContent(
                        session = state.session,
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

        // 2. Main Score Gauge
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
                color = if (session.sleepScore >= 80) Color(0xFF4CAF50) else if (session.sleepScore >= 60) Color(0xFFFFC107) else Color(0xFFF44336),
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
                    text = when {
                        session.sleepScore >= 80 -> stringResource(R.string.analysis_grade_good)
                        session.sleepScore >= 60 -> stringResource(R.string.analysis_grade_fair)
                        else -> stringResource(R.string.analysis_grade_poor)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (session.sleepScore >= 80) Color(0xFF4CAF50) else if (session.sleepScore >= 60) Color(0xFFFFC107) else Color(0xFFF44336)
                )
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
        SleepTimelineGraph(session)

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
fun SleepTimelineGraph(session: SleepSessionEntity) {
    // Mocking a timeline pattern based on duration if no detailed log exists
    Canvas(
        modifier = Modifier
            .fillMaxWidth()
            .height(120.dp)
            .background(MaterialTheme.colorScheme.surfaceContainerLowest, RoundedCornerShape(8.dp))
    ) {
        val width = size.width
        val height = size.height
        val segments = 60 // 60 data points for smoothness
        
        // Pattern: Starts with Light, drops to Deep, cycles...
        // We'll use a deterministic pseudo-random pattern based on session.id or startTime
        val seed = session.id
        
        for (i in 0 until segments) {
            val x = (i.toFloat() / segments) * width
            val nextX = ((i + 1).toFloat() / segments) * width
            
            // Determine "Stage" height (0 = Deep, 0.4 = Light, 0.8 = Snoring/Awake?)
            // Simple sin/cos pattern for mockup
            val stageValue = if (i % 20 < 8) 0.8f else if (i % 20 < 15) 0.4f else 0.1f
            val stageHeight = height * (1f - stageValue)
            
            val color = when {
                stageValue < 0.3f -> Color(0xFF3F51B5) // Deep
                stageValue < 0.6f -> Color(0xFF03A9F4) // Light
                else -> Color(0xFFF44336) // Snoring/Awake
            }
            
            drawRect(
                color = color,
                topLeft = androidx.compose.ui.geometry.Offset(x, stageHeight),
                size = androidx.compose.ui.geometry.Size(nextX - x, height - stageHeight)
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
