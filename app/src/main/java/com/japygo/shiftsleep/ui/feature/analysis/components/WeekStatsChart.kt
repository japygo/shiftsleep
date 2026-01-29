package com.japygo.shiftsleep.ui.feature.analysis.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.DayOfWeek
import java.time.format.TextStyle
import java.util.Locale

data class DailySleepData(
    val dayOfWeek: DayOfWeek,
    val durationMinutes: Int,
    val targetMinutes: Int,
    val score: Int
)

@Composable
fun WeekStatsChart(
    data: List<DailySleepData>,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val textPaint = remember(density) {
        Paint().apply {
            color = android.graphics.Color.GRAY
            textAlign = Paint.Align.CENTER
            textSize = density.run { 12.sp.toPx() }
        }
    }
    
    val barColor = MaterialTheme.colorScheme.primary
    val targetLineColor = MaterialTheme.colorScheme.secondary.copy(alpha = 0.5f)
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant

    Column(modifier = modifier) {
        // Legend or Summary could go here
        
        Canvas(modifier = Modifier.fillMaxWidth().height(200.dp)) {
            val barWidth = size.width / (data.size * 2f)
            val spacing = size.width / (data.size * 2f)
            val maxMinutes = 12 * 60f // Max 12 hours for scaling
            
            data.forEachIndexed { index, dayData ->
                val x = spacing + (index * (barWidth + spacing))
                
                // Draw Target Line Marker (simplified as a small dash or just handled by bar height relative)
                // Let's actually draw the bar
                
                val barHeight = (dayData.durationMinutes / maxMinutes) * size.height
                val top = size.height - barHeight
                
                // Background bar (Target)
                val targetHeight = (dayData.targetMinutes / maxMinutes) * size.height
                val targetTop = size.height - targetHeight
                
                drawRoundRect(
                    color = emptyColor,
                    topLeft = Offset(x, size.height - (12 * 60f / maxMinutes) * size.height), // Max height container ? No, just empty track
                    size = Size(barWidth, size.height),
                    cornerRadius = CornerRadius(8f)
                )

                // Foreground Bar (Actual)
                drawRoundRect(
                    color = getScoreColor(dayData.score, barColor), // Or based on score
                    topLeft = Offset(x, top),
                    size = Size(barWidth, barHeight),
                    cornerRadius = CornerRadius(8f)
                )
                
                // Draw Target Indicator
                drawLine(
                    color = targetLineColor,
                    start = Offset(x, targetTop),
                    end = Offset(x + barWidth, targetTop),
                    strokeWidth = 4f
                )

                // Draw Day Label
                drawContext.canvas.nativeCanvas.drawText(
                    dayData.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.getDefault()),
                    x + barWidth / 2,
                    size.height + 40f,
                    textPaint
                )
            }
        }
    }
}

private fun getScoreColor(score: Int, defaultColor: Color): Color {
    return when {
        score >= 80 -> Color(0xFF4CAF50) // Green
        score >= 60 -> Color(0xFFFFC107) // Amber
        else -> Color(0xFFF44336) // Red
    }
}
