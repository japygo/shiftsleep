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
import kotlinx.coroutines.launch
import java.time.LocalTime
import java.time.format.DateTimeFormatter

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
        // Handle permission results
        val allGranted = permissions.values.all { it }
        if (allGranted) {
            viewModel.toggleTracking(true)
        }
    }

    // Timer for display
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
            .background(Color.Black) // OLED safe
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
            
            Spacer(modifier = Modifier.height(24.dp))
            
            // Simple visualizer
            val animatedDb by animateFloatAsState(targetValue = currentDecibel, label = "db")
            Text(
                text = "${stringResource(R.string.noise_level_label)}: ${animatedDb.toInt()}",
                color = Color.Gray,
                style = MaterialTheme.typography.bodyMedium
            )
            
            // Visual circle responding to dB
            Box(
                modifier = Modifier
                    .size((100 + animatedDb).dp.coerceIn(100.dp, 300.dp))
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f))
            )
        } else {
             Text(
                text = stringResource(R.string.sleep_mode_title),
                color = Color.White,
                style = MaterialTheme.typography.headlineSmall
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Button(
            onClick = {
                if (isTracking) {
                    viewModel.toggleTracking(false)
                    onNavigateToAnalysis()
                } else {
                    launcher.launch(permissionsToRequest.toTypedArray())
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = if (isTracking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary
            )
        ) {
            Text(
                text = if (isTracking) stringResource(R.string.stop_tracking_button) else stringResource(R.string.start_tracking_button),
                fontSize = 18.sp
            )
        }
        
        Spacer(modifier = Modifier.height(16.dp))
        
        if (!isTracking) {
            TextButton(onClick = onNavigateBack) {
                Text(stringResource(R.string.back_button), color = Color.Gray)
            }
        }
    }
}
