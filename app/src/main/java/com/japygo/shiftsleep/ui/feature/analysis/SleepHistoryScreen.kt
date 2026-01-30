package com.japygo.shiftsleep.ui.feature.analysis

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.japygo.shiftsleep.R
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import java.time.format.DateTimeFormatter
import com.japygo.shiftsleep.ui.feature.analysis.components.WeekStatsChart
import com.japygo.shiftsleep.ui.feature.analysis.components.MonthStatsChart
import com.japygo.shiftsleep.ui.feature.analysis.components.DebtAccumulationChart
import com.japygo.shiftsleep.domain.util.SleepDebtCalculator

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepHistoryScreen(
    onNavigateBack: () -> Unit,
    onNavigateToDetail: (Long) -> Unit,
    viewModel: SleepHistoryViewModel = hiltViewModel()
) {
    val history by viewModel.history.collectAsState()
    val weeklyStats by viewModel.weeklyStats.collectAsState()
    val monthlyStats by viewModel.monthlyStats.collectAsState()

    var selectedTab by remember { mutableIntStateOf(0) }
    val tabs = listOf(
        stringResource(R.string.history_tab_list), 
        stringResource(R.string.history_tab_weekly), 
        stringResource(R.string.history_tab_monthly)
    )

    Scaffold(
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.history_screen_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.Default.ArrowBack, contentDescription = stringResource(R.string.back_button))
                    }
                }
            )
        }
    ) { padding ->
        Column(modifier = Modifier.padding(padding)) {
            TabRow(selectedTabIndex = selectedTab) {
                tabs.forEachIndexed { index, title ->
                    Tab(
                        selected = selectedTab == index,
                        onClick = { selectedTab = index },
                        text = { Text(title) }
                    )
                }
            }
            
            when (selectedTab) {
                0 -> HistoryListTab(history, onNavigateToDetail)
                1 -> Column(
                    modifier = Modifier.fillMaxSize()
                        .padding(16.dp)
                        .verticalScroll(rememberScrollState())
                ) {
                    Text(
                        stringResource(R.string.history_tab_weekly),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    WeekStatsChart(data = weeklyStats)
                    
                    val sleepDebtHistory by viewModel.sleepDebtHistory.collectAsState()
                    val showMedicalConsultation by viewModel.shouldRecommendMedicalConsultation.collectAsState()

                    if (showMedicalConsultation) {
                        MedicalConsultationCard()
                        Spacer(modifier = Modifier.height(16.dp))
                    }

                    DebtAccumulationChart(history = sleepDebtHistory)

                    if (weeklyStats.isNotEmpty()) {
                        val estimate by viewModel.performanceEstimate.collectAsState()
                        estimate?.let { PerformanceEstimateSection(it) }
                    }
                    
                    if (weeklyStats.isEmpty()) {
                        Text(stringResource(R.string.history_empty_list), color = Color.Gray, modifier = Modifier.padding(top = 16.dp))
                    }
                    
                    Spacer(modifier = Modifier.height(24.dp))
                    DeepSleepEducationCard()
                    Spacer(modifier = Modifier.height(16.dp))
                    AccuracyDisclaimerCard()
                }
                2 -> Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                     Text(
                        stringResource(R.string.history_tab_monthly),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    MonthStatsChart(data = monthlyStats)
                    if (monthlyStats.isEmpty()) {
                         Text(stringResource(R.string.history_empty_list), color = Color.Gray, modifier = Modifier.padding(top = 16.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun HistoryListTab(
    history: List<SleepSessionEntity>,
    onNavigateToDetail: (Long) -> Unit
) {
    if (history.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(stringResource(R.string.history_empty_list))
        }
    } else {
        LazyColumn(
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(history.sortedByDescending { it.startTime }) { session ->
                HistoryItem(session, onClick = { onNavigateToDetail(session.id) })
            }
        }
    }
}

@Composable
fun MedicalConsultationCard() {
    Card(
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.errorContainer,
            contentColor = MaterialTheme.colorScheme.onErrorContainer
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = androidx.compose.material.icons.Icons.Default.Warning,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp)
                )
                Text(
                    text = stringResource(R.string.swsd_title_high),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.swsd_msg_high),
                style = MaterialTheme.typography.bodyMedium
            )
        }
    }
}

@Composable
fun HistoryItem(session: SleepSessionEntity, onClick: () -> Unit) {
    Card(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onClick),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    text = session.startTime.format(DateTimeFormatter.ofPattern(stringResource(R.string.history_date_pattern))),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "${session.startTime.format(DateTimeFormatter.ofPattern("HH:mm"))} - ${session.endTime.format(DateTimeFormatter.ofPattern("HH:mm"))}",
                    style = MaterialTheme.typography.bodyMedium
                )
            }
            
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = "${session.sleepScore}${stringResource(R.string.history_score_point)}",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = getScoreColor(session.sleepScore)
                )
                Text(
                    text = "${session.durationMinutes / 60}${stringResource(R.string.history_duration_hour)} ${session.durationMinutes % 60}${stringResource(R.string.history_duration_minute)}",
                    style = MaterialTheme.typography.bodySmall
                )
            }
        }
    }
}

@Composable
fun PlaceholderTab(message: String) {
    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(message, color = Color.Gray)
    }
}

fun getScoreColor(score: Int): Color {
    return when {
        score >= 90 -> Color(0xFF4CAF50)
        score >= 75 -> Color(0xFF81C784)
        score >= 60 -> Color(0xFFFFC107)
        score >= 40 -> Color(0xFFFF9800)
        else -> Color(0xFFF44336)
    }
}
@Composable
fun PerformanceEstimateSection(estimate: com.japygo.shiftsleep.domain.util.SleepDebtCalculator.PerformanceEstimate) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("⚠️", fontSize = 24.sp)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    stringResource(R.string.debt_info_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onErrorContainer
                )
            }
            Text(
                stringResource(R.string.debt_info_description),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onErrorContainer,
                modifier = Modifier.padding(vertical = 8.dp)
            )
            
            HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp), color = MaterialTheme.colorScheme.onErrorContainer.copy(alpha = 0.2f))
            
            ImpairmentRow(stringResource(R.string.impairment_cognitive_label), "${estimate.cognitiveImpairmentPercent}%")
            ImpairmentRow(stringResource(R.string.impairment_wake_equivalent), "${estimate.equivalentWakeHours}h")
            ImpairmentRow(stringResource(R.string.impairment_bac_equivalent), "BAC ${String.format("%.3f", estimate.bacEquivalent)}%")
            ImpairmentRow(stringResource(R.string.impairment_risk_multiplier), "x${String.format("%.1f", estimate.accidentRiskMultiplier)}")
        }
    }
}

@Composable
fun ImpairmentRow(label: String, value: String) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onErrorContainer)
        Text(value, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.onErrorContainer)
    }
}

@Composable
fun DeepSleepEducationCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.3f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                stringResource(R.string.deep_sleep_edu_title),
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                stringResource(R.string.deep_sleep_edu_content),
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(top = 8.dp)
            )
        }
    }
}

@Composable
fun AccuracyDisclaimerCard() {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Text(
            stringResource(R.string.analysis_accuracy_disclaimer),
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(12.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
