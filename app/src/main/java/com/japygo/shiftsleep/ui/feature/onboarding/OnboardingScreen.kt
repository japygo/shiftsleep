package com.japygo.shiftsleep.ui.feature.onboarding

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import com.japygo.shiftsleep.R
import com.japygo.shiftsleep.data.local.entity.WorkTypeEntity
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale
import com.japygo.shiftsleep.ui.feature.onboarding.OnboardingViewModel
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.foundation.lazy.items

@Composable
fun OnboardingScreen(
    viewModel: OnboardingViewModel = hiltViewModel(),
    onOnboardingFinished: () -> Unit
) {
    val pagerState = androidx.compose.foundation.pager.rememberPagerState(pageCount = { 3 })
    val scope = rememberCoroutineScope()
    var permissionsGranted by remember { mutableStateOf(false) }
    val workTypes by viewModel.workTypes.collectAsState()
    val initialSchedules = remember { mutableStateOf(mapOf<LocalDate, WorkTypeEntity>()) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        HorizontalPager(
            state = pagerState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) { page ->
            when (page) {
                0 -> WelcomePage()
                1 -> PermissionsPage(onPermissionsGranted = { permissionsGranted = true })
                2 -> ScheduleInputPage(
                    workTypes = workTypes,
                    onSchedulesChanged = { initialSchedules.value = it }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Indicators
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                repeat(3) { iteration ->
                    val color = if (pagerState.currentPage == iteration) MaterialTheme.colorScheme.primary else Color.Gray
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .background(color, MaterialTheme.shapes.small)
                    )
                }
            }

            Button(
                onClick = {
                    when (pagerState.currentPage) {
                        0 -> scope.launch { pagerState.animateScrollToPage(1) }
                        1 -> scope.launch { pagerState.animateScrollToPage(2) }
                        2 -> {
                            viewModel.saveInitialSchedules(initialSchedules.value)
                            viewModel.completeOnboarding()
                            onOnboardingFinished()
                        }
                    }
                },
                enabled = when (pagerState.currentPage) {
                    0 -> true
                    1 -> permissionsGranted
                    2 -> initialSchedules.value.size >= 1 // At least today scheduled
                    else -> false
                }
            ) {
                Text(text = if (pagerState.currentPage < 2) stringResource(R.string.onboarding_next) else stringResource(R.string.onboarding_start))
            }
        }
    }
}

@Composable
fun WelcomePage() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_launcher_foreground), // Placeholder
            contentDescription = null,
            modifier = Modifier.size(120.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(32.dp))
        Text(
            text = stringResource(R.string.app_name),
            style = MaterialTheme.typography.displayLarge,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.onboarding_welcome_msg),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge
        )
    }
}

@Composable
fun PermissionsPage(onPermissionsGranted: () -> Unit) {
    val context = LocalContext.current
    
    // Check battery optimization
    val powerManager = context.getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
    val isIgnoringBatteryOptimizations = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
        powerManager.isIgnoringBatteryOptimizations(context.packageName)
    } else {
        true
    }
    
    var batteryOptimizationGranted by remember { mutableStateOf(isIgnoringBatteryOptimizations) }
    
    // Check permissions
    val permissions = mutableListOf<String>()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        permissions.add(Manifest.permission.POST_NOTIFICATIONS)
    }
    permissions.add(Manifest.permission.RECORD_AUDIO)
    
    val launcher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { _ ->
        // Simplified: Proceed regardless, user can decline. But ideally check.
        onPermissionsGranted()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = stringResource(R.string.onboarding_permission_title),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.onboarding_permission_desc),
            textAlign = TextAlign.Center
        )
        
        Spacer(modifier = Modifier.height(32.dp))

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !batteryOptimizationGranted) {
            OutlinedButton(
                onClick = {
                    val intent = Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS).apply {
                        data = Uri.parse("package:${context.packageName}")
                    }
                    context.startActivity(intent)
                    batteryOptimizationGranted = true // Optimistic UI update or need real check on resume
                }
            ) {
                Text(stringResource(R.string.onboarding_battery_opt))
            }
            Spacer(modifier = Modifier.height(8.dp))
        }

        Button(onClick = {
            launcher.launch(permissions.toTypedArray())
        }) {
            Text(stringResource(R.string.onboarding_grant_permission))
        }
    }
}

@Composable
fun ScheduleInputPage(
    workTypes: List<WorkTypeEntity>,
    onSchedulesChanged: (Map<LocalDate, WorkTypeEntity>) -> Unit
) {
    var selectedSchedules by remember { mutableStateOf(mapOf<LocalDate, WorkTypeEntity>()) }
    val today = LocalDate.now()
    val dates = listOf(today, today.plusDays(1), today.plusDays(2))

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = stringResource(R.string.onboarding_schedule_title),
            style = MaterialTheme.typography.headlineMedium,
            fontWeight = FontWeight.Bold
        )
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = stringResource(R.string.onboarding_schedule_desc),
            textAlign = TextAlign.Center,
            style = MaterialTheme.typography.bodyLarge
        )
        
        Spacer(modifier = Modifier.height(32.dp))

        dates.forEach { date ->
            val dateLabel = date.format(DateTimeFormatter.ofPattern("M/d (E)", Locale.getDefault()))
            val selectedWorkType = selectedSchedules[date]

            Column(modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                Text(
                    text = dateLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(8.dp))
                androidx.compose.foundation.lazy.LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(workTypes) { workType ->
                        val isSelected = selectedWorkType == workType
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                val newSchedules = selectedSchedules.toMutableMap()
                                if (isSelected) newSchedules.remove(date) else newSchedules[date] = workType
                                selectedSchedules = newSchedules
                                onSchedulesChanged(newSchedules)
                            },
                            label = { Text("${workType.icon} ${workType.name}") }
                        )
                    }
                }
            }
        }
    }
}
