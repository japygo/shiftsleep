package com.japygo.shiftsleep.ui.feature.sleep

import android.Manifest
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import com.japygo.shiftsleep.R
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import androidx.compose.ui.draw.scale

@Composable
fun SlideToUnlockButton(
    onUnlock: () -> Unit,
    modifier: Modifier = Modifier
) {
    var offsetX by remember { mutableStateOf(0f) }
    val width = 300.dp
    val thumbSize = 56.dp
    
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
                        val maxDrag = 600f // Approximate px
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
                imageVector = Icons.Default.ChevronRight,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
fun WaveAnimation(decibel: Float) {
    // Normalize decibel (approx 20-80dB range to 0.2-1.5 scale)
    val targetScale = (decibel / 40f).coerceIn(0.5f, 2.0f)
    
    // Smoothly animate the scale based on decibel input
    val animatedScale by androidx.compose.animation.core.animateFloatAsState(
        targetValue = targetScale,
        animationSpec = tween(300), label = "scale"
    )

    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    
    // Create 3 phases for ripples
    val phase1 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart
        ),
        label = "phase1"
    )
    
    val phase2 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart,
            initialStartOffset = androidx.compose.animation.core.StartOffset(666)
        ),
        label = "phase2"
    )
    
     val phase3 by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(2000, easing = androidx.compose.animation.core.LinearEasing),
            repeatMode = androidx.compose.animation.core.RepeatMode.Restart, 
            initialStartOffset = androidx.compose.animation.core.StartOffset(1333)
        ),
        label = "phase3"
    )

    val lavender = Color(0xFFE6E6FA)
    val baseRadius = 80.dp

    Box(contentAlignment = Alignment.Center) {
        // Draw Ripples
        Canvas(modifier = Modifier.size(300.dp)) {
            val center = this.center
            val maxRadius = size.minDimension / 2
            
            // Function to draw a ripple ring
            fun drawRipple(progress: Float) {
                val radius = (baseRadius.toPx() * animatedScale) + ((maxRadius - baseRadius.toPx()) * progress)
                val alpha = (1f - progress).coerceIn(0f, 1f) * 0.5f
                
                drawCircle(
                    color = lavender.copy(alpha = alpha),
                    radius = radius,
                    center = center
                )
            }
            
            drawRipple(phase1)
            drawRipple(phase2)
            drawRipple(phase3)
        }
        
        // Central Core
        Box(
            modifier = Modifier
                .size(100.dp)
                .scale(animatedScale) // Pulse the core
                .clip(CircleShape)
                .background(
                    androidx.compose.ui.graphics.Brush.radialGradient(
                        colors = listOf(
                            lavender.copy(alpha = 0.9f),
                            lavender.copy(alpha = 0.3f)
                        )
                    )
                )
        )
    }
}

@Composable
fun BatteryOptimizationCard(
    isOptimized: Boolean,
    onNavigateToSettings: () -> Unit
) {
    val context = LocalContext.current
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 24.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isOptimized) 
                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
            else 
                MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.8f)
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (isOptimized) Icons.Default.CheckCircle else Icons.Default.Warning,
                contentDescription = null,
                tint = if (isOptimized) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.battery_optimize_title),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if (isOptimized) 
                        stringResource(R.string.battery_optimize_already_done)
                    else 
                        stringResource(R.string.battery_optimize_desc),
                    style = MaterialTheme.typography.bodySmall
                )
                
                Spacer(modifier = Modifier.height(4.dp))
                
                TextButton(
                    onClick = {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://dontkillmyapp.com"))
                        context.startActivity(intent)
                    },
                    contentPadding = PaddingValues(0.dp)
                ) {
                    Text(
                        text = stringResource(R.string.battery_optimize_dontkillmyapp),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textDecoration = androidx.compose.ui.text.style.TextDecoration.Underline
                    )
                }
            }
            if (!isOptimized) {
                TextButton(onClick = onNavigateToSettings) {
                    Text(stringResource(R.string.battery_optimize_button))
                }
            }
        }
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
    val showInterruptionDialog by viewModel.showInterruptionDialog.collectAsState()
    
    val context = LocalContext.current
    
    if (showInterruptionDialog) {
        AlertDialog(
            onDismissRequest = { viewModel.setShowInterruptionDialog(false) },
            title = { Text(stringResource(R.string.dialog_interruption_title)) },
            text = { 
                Column {
                    Text(stringResource(R.string.dialog_interruption_message))
                    Spacer(modifier = Modifier.height(16.dp))
                    
                    val reasons = listOf(
                        com.japygo.shiftsleep.domain.model.InterruptionReason.USER_WOKE_UP to stringResource(R.string.interruption_reason_wake_up),
                        com.japygo.shiftsleep.domain.model.InterruptionReason.USER_ACCIDENTAL to stringResource(R.string.interruption_reason_accidental),
                        com.japygo.shiftsleep.domain.model.InterruptionReason.USER_EMERGENCY to stringResource(R.string.interruption_reason_emergency)
                    )
                    
                    reasons.forEach { (reason, label) ->
                        OutlinedButton(
                            onClick = {
                                viewModel.stopTracking(reason.code)
                                onNavigateToAnalysis()
                            },
                            modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.primary)
                        ) {
                            Text(label)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { viewModel.setShowInterruptionDialog(false) }) {
                    Text(stringResource(R.string.dialog_action_resume))
                }
            }
        )
    }
    val powerManager = remember { context.getSystemService(Context.POWER_SERVICE) as PowerManager }
    var isBatteryOptimized by remember { 
        mutableStateOf(powerManager.isIgnoringBatteryOptimizations(context.packageName)) 
    }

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
        if (!isTracking) {
            BatteryOptimizationCard(
                isOptimized = isBatteryOptimized,
                onNavigateToSettings = {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    try {
                        context.startActivity(intent)
                    } catch (e: Exception) {
                        val generalIntent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                        context.startActivity(generalIntent)
                    }
                }
            )
        }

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
                     viewModel.setShowInterruptionDialog(true)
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
