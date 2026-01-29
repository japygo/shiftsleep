package com.japygo.shiftsleep.ui.feature.analysis

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.japygo.shiftsleep.R
import com.japygo.shiftsleep.data.local.entity.SleepSessionEntity
import java.time.format.DateTimeFormatter
import com.japygo.shiftsleep.ui.feature.analysis.components.WeekStatsChart
import com.japygo.shiftsleep.ui.feature.analysis.components.MonthStatsChart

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
                1 -> Column(modifier = Modifier.fillMaxSize().padding(16.dp)) {
                    Text(
                        stringResource(R.string.history_tab_weekly),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    WeekStatsChart(data = weeklyStats)
                    if (weeklyStats.isEmpty()) {
                        Text(stringResource(R.string.history_empty_list), color = Color.Gray, modifier = Modifier.padding(top = 16.dp))
                    }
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
