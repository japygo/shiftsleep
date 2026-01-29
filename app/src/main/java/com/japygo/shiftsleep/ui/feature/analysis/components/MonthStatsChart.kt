package com.japygo.shiftsleep.ui.feature.analysis.components

import android.graphics.Paint
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate

data class DailyScoreData(
    val date: LocalDate,
    val score: Int
)

@Composable
fun MonthStatsChart(
    data: List<DailyScoreData>,
    modifier: Modifier = Modifier
) {
    if (data.isEmpty()) return

    val density = LocalDensity.current
    val textPaint = remember(density) {
        Paint().apply {
            color = android.graphics.Color.GRAY
            textAlign = Paint.Align.CENTER
            textSize = density.run { 10.sp.toPx() }
        }
    }
    
    val lineColor = MaterialTheme.colorScheme.primary
    val pointColor = MaterialTheme.colorScheme.primaryContainer

    Canvas(modifier = modifier.fillMaxWidth().height(200.dp).padding(16.dp)) {
        val width = size.width
        val height = size.height
        
        val xStep = width / (data.size - 1).coerceAtLeast(1)
        val yStep = height / 100f // Score 0-100
        
        val path = Path()
        
        data.forEachIndexed { index, dayData ->
            val x = index * xStep
            val y = height - (dayData.score * yStep)
            
            if (index == 0) {
                path.moveTo(x, y)
            } else {
                path.lineTo(x, y)
            }
            
            // Draw point
            drawCircle(
                color = pointColor,
                radius = 8f,
                center = Offset(x, y)
            )
            
            // Draw Date every 5 days
            if (index % 5 == 0 || index == data.size - 1) {
                drawContext.canvas.nativeCanvas.drawText(
                    "${dayData.date.dayOfMonth}",
                    x,
                    height + 30f,
                    textPaint
                )
            }
        }
        
        drawPath(
            path = path,
            color = lineColor,
            style = Stroke(width = 4f)
        )
    }
}
