package com.japygo.shiftsleep.ui.feature.analysis.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.japygo.shiftsleep.domain.util.SleepDebtCalculator
import com.japygo.shiftsleep.R

@Composable
fun DebtAccumulationChart(history: SleepDebtCalculator.SleepDebtHistory) {
    Card(
        modifier = Modifier.fillMaxWidth().padding(top = 16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(
                "누적 수면 부채 (Accumulated Sleep Debt)",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            
            Spacer(modifier = Modifier.height(16.dp))
            
            // Bar Chart
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(150.dp)
            ) {
                 Canvas(modifier = Modifier.fillMaxSize()) {
                    val maxDebt = 240f // 4 hours as baseline max for visualization scaling
                    val barWidth = size.width / 9 // 7 bars + spaces
                    val space = barWidth / 4
                    
                    history.dailyDebts.take(7).forEachIndexed { index, debtMinutes ->
                        val debtHours = debtMinutes / 60f
                        val barHeight = (debtHours / 4f).coerceAtMost(1f) * size.height
                        
                        val color = when {
                            debtHours < 1 -> Color.Green
                            debtHours < 2 -> Color.Yellow
                            else -> Color.Red
                        }
                        
                        // Use 0xFF prefix for Long color or generic Color
                        
                        drawRect(
                            color = color,
                            topLeft = Offset(
                                x = index * (barWidth + space),
                                y = size.height - barHeight
                            ),
                            size = Size(barWidth, barHeight)
                        )
                    }
                 }
            }
            
            Spacer(modifier = Modifier.height(8.dp))
            
            // Labels (Simplified)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text("7d ago", style = MaterialTheme.typography.labelSmall)
                Text("Today", style = MaterialTheme.typography.labelSmall)
            }

            Spacer(modifier = Modifier.height(16.dp))

            // 누적 부채 표시
            Text("총 누적 부채: ${String.format("%.1f", history.totalDebt / 60f)}시간")

            // 연속 저품질 경고
            if (history.consecutiveLowScoreDays >= 3) {
                 Spacer(modifier = Modifier.height(8.dp))
                 Card(colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)) {
                     Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                         Text("⚠️", modifier = Modifier.padding(end = 8.dp))
                         Text("${history.consecutiveLowScoreDays}일 연속 저품질 수면 (Consecutive Low Quality Days)")
                     }
                 }
            }
        }
    }
}
