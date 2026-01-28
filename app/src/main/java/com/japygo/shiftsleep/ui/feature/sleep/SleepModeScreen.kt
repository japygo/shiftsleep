package com.japygo.shiftsleep.ui.feature.sleep

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.japygo.shiftsleep.R
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.ui.unit.IntOffset
import java.time.LocalTime
import java.time.format.DateTimeFormatter

@Composable
fun SlideToUnlockButton(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableStateOf(0f) }
    val width = 300.dp
    val thumbSize = 56.dp
    
    // Convert to pixels for threshold calculation - simplified for now
    // Actually we need `BoxWithConstraints` to get proper width in pixels
    
    Box(
        modifier = modifier
            .width(width)
            .height(thumbSize)
            .clip(CircleShape)
            .background(Color.DarkGray)
    ) {
        Text(
            text = stringResource(R.string.sleep_mode_slide_to_unlock),
            color = Color.White.copy(alpha = 0.5f),
            modifier = Modifier.align(Alignment.Center)
        )
        
        Box(
            modifier = Modifier
                .offset { IntOffset(offsetX.toInt(), 0) }
                .size(thumbSize)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.error)
                .draggable(
                    orientation = Orientation.Horizontal,
                    state = rememberDraggableState { delta ->
                        // Simple locking logic
                        // In real app, convert dp to px. 
                        // Assuming 300dp width roughly maps to some px. 
                        // Limit dragging.
                        val maxDrag = 600f // Approximate px for ~240dp
                        val newOffset = (offsetX + delta).coerceIn(0f, maxDrag)
                        offsetX = newOffset
                    },
                    onDragStopped = {
                        if (offsetX > 400f) { // Threshold
                            onUnlock()
                        } else {
                            offsetX = 0f
                        }
                    }
                )
        ) {
            Icon(
                imageVector = androidx.compose.material.icons.Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
fun WaveAnimation(decibel: Float) {
    val infiniteTransition = androidx.compose.animation.core.rememberInfiniteTransition()
    val scale by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.5f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(2000),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        )
    )
    val alpha by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            animation = androidx.compose.animation.core.tween(2000),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        )
    )
    
    // Use decibel to adjust base size or color
    // Lavender color: 0xFFE6E6FA (Web) -> Color(0xFFE6E6FA)
    val lavender = Color(0xFFE6E6FA)

    Box(contentAlignment = Alignment.Center) {
        // Pulse 1
        androidx.compose.foundation.Canvas(modifier = Modifier.size(200.dp)) {
            drawCircle(
                color = lavender.copy(alpha = alpha),
                radius = size.minDimension / 2 * scale
            )
        }
        // Pulse 2 (offset)
        // ... simplified for now
        
        // Central Core
        Box(
            modifier = Modifier
                .size(100.dp)
                .clip(CircleShape)
                .background(lavender.copy(alpha = 0.8f))
        )
    }
}

@Composable
fun SleepModeScreen(
    viewModel: SleepViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToAnalysis: () -> Unit
) {
    val isTracking by viewModel.isTracking.collectAsState()
    val currentDecibel by viewModel.currentDecibel.collectAsState()
    
    val context = LocalContext.current
    val permissionsToRequest = mutableListOf(Manifest.permission.RECORD_AUDIO)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        permissionsToRequest.add(Manifest.permission.POST_NOTIFICATIONS)
    }

    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            viewModel.toggleTracking(true)
        }
    }

    // Timer
    var currentTime by remember { mutableStateOf(LocalTime.now()) }
    LaunchedEffect(Unit) {
        while(true) {
            currentTime = LocalTime.now()
            kotlinx.coroutines.delay(1000)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = currentTime.format(DateTimeFormatter.ofPattern("HH:mm")),
            style = MaterialTheme.typography.displayLarge,
            color = Color.White.copy(alpha = 0.9f),
            fontWeight = FontWeight.Thin
        )

        Spacer(modifier = Modifier.height(48.dp))

        if (isTracking) {
            Text(
                text = stringResource(R.string.sleep_tracking_status),
                color = MaterialTheme.colorScheme.primary,
                style = MaterialTheme.typography.headlineSmall
            )
            
            Spacer(modifier = Modifier.height(48.dp))
            
            WaveAnimation(decibel = currentDecibel)
            
            Spacer(modifier = Modifier.height(48.dp))

        } else {
             Text(
                text = stringResource(R.string.sleep_mode_title),
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        if (isTracking) {
             SlideToUnlockButton(
                 onUnlock = {
                     viewModel.toggleTracking(false)
                     onNavigateToAnalysis()
                 },
                 modifier = Modifier.align(Alignment.CenterHorizontally)
             )
        } else {
            Button(
                onClick = {
                    launcher.launch(permissionsToRequest.toTypedArray())
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(56.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = stringResource(R.string.start_tracking_button),
                    fontSize = 18.sp
                )
            }
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        if (!isTracking) {
            TextButton(onClick = onNavigateBack) {
                Text(stringResource(R.string.back_button), color = Color.Gray)
            }
        }
    }
}
