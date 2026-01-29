package com.japygo.shiftsleep.ui.feature.settings

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowBack
import androidx.compose.material.icons.filled.ArrowForward
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch
import androidx.hilt.navigation.compose.hiltViewModel
import com.japygo.shiftsleep.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    onNavigateBack: () -> Unit,
    onNavigateToBatteryGuide: () -> Unit,
    viewModel: SettingsViewModel = hiltViewModel()
) {
    val preferences by viewModel.userPreferences.collectAsState()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    
    var showDeleteConfirm by remember { mutableStateOf<Int?>(null) } // null: none, -1: all, 6: 6 months

    if (showDeleteConfirm != null) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = null },
            title = { Text(stringResource(R.string.settings_delete_confirm_title)) },
            text = { Text(stringResource(R.string.settings_delete_confirm_msg)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        val months = showDeleteConfirm
                        if (months == -1) viewModel.deleteAllSleepData()
                        else if (months != null) viewModel.deleteOldSleepData(months)
                        
                        showDeleteConfirm = null
                        val message = context.getString(R.string.settings_delete_success)
                        scope.launch {
                            snackbarHostState.showSnackbar(message)
                        }
                    },
                    colors = ButtonDefaults.textButtonColors(contentColor = MaterialTheme.colorScheme.error)
                ) {
                    Text(stringResource(R.string.analysis_done)) // Or "Confirm" but reuse R.string.analysis_done? No, let's use a generic one if exists
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = null }) {
                    Text(stringResource(R.string.dialog_action_close))
                }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            CenterAlignedTopAppBar(
                title = { Text(stringResource(R.string.settings_title)) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(
                            imageVector = androidx.compose.material.icons.Icons.Default.ArrowBack,
                            contentDescription = "Back"
                        )
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Notification Section
            Text(
                text = stringResource(R.string.settings_notification_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            
            SettingsSwitchItem(
                label = stringResource(R.string.settings_caffeine_noti),
                checked = preferences.caffeineNotiEnabled,
                onCheckedChange = { viewModel.toggleCaffeineNotification(it) }
            )

            SettingsSwitchItem(
                label = stringResource(R.string.settings_photo_noti),
                checked = preferences.photoNotiEnabled,
                onCheckedChange = { viewModel.togglePhotoNotification(it) }
            )

            SettingsSwitchItem(
                label = stringResource(R.string.settings_bedtime_noti),
                checked = preferences.isBedtimeNotificationEnabled,
                onCheckedChange = { viewModel.toggleBedtimeNotification(it) }
            )

            Divider(modifier = Modifier.padding(vertical = 8.dp))
            
            // Measurement Section
            Text(
                text = stringResource(R.string.settings_section_measurement),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            
            SettingsSwitchItem(
                label = stringResource(R.string.settings_auto_start),
                checked = preferences.isAutoStartEnabled,
                onCheckedChange = { viewModel.toggleAutoStart(it) }
            )

            if (preferences.isAutoStartEnabled) {
                Text(
                    text = stringResource(R.string.settings_auto_start_delay) + ": ${preferences.autoStartDelaySeconds}s",
                    style = MaterialTheme.typography.bodyMedium,
                    modifier = Modifier.padding(top = 8.dp)
                )
                Slider(
                    value = preferences.autoStartDelaySeconds.toFloat(),
                    onValueChange = { viewModel.setAutoStartDelay(it.toInt()) },
                    valueRange = 0f..60f,
                    steps = 5 // 10s intervals roughly if 60/6
                )
            }

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // New Stability Section
            Text(
                text = stringResource(R.string.settings_section_stability),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )
            
            // Battery Optimization Item
            var isBatteryIgnored by remember { mutableStateOf(true) }
            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            
            DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                        isBatteryIgnored = viewModel.isBatteryOptimizationIgnored(context)
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            Surface(
                onClick = {
                    val intent = android.content.Intent(android.provider.Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
                    context.startActivity(intent)
                },
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.settings_battery_optimization),
                            style = MaterialTheme.typography.bodyLarge
                        )
                        Text(
                            text = if (isBatteryIgnored) stringResource(R.string.settings_battery_unrestricted) 
                                   else stringResource(R.string.settings_battery_optimized),
                            style = MaterialTheme.typography.bodySmall,
                            color = if (isBatteryIgnored) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                        )
                    }
                    Icon(
                        imageVector = androidx.compose.material.icons.Icons.Default.ArrowForward,
                        contentDescription = "Go",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            // Manufacturer specific guide button
            OutlinedButton(
                onClick = onNavigateToBatteryGuide,
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.ArrowForward, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.battery_optimize_dontkillmyapp))
            }

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // 2. Schedule Section
            Text(
                text = stringResource(R.string.settings_section_schedule),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = stringResource(R.string.settings_commute_time, preferences.commuteTimeMinutes),
                style = MaterialTheme.typography.bodyMedium
            )
            Slider(
                value = preferences.commuteTimeMinutes.toFloat(),
                onValueChange = { viewModel.setCommuteTime(it.toInt()) },
                valueRange = 0f..120f,
                steps = 11 // 10 min steps roughly
            )

            Text(
                text = stringResource(R.string.settings_wind_down),
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(60, 90, 120).forEach { minutes ->
                    FilterChip(
                        selected = preferences.windDownMinutes == minutes,
                        onClick = { viewModel.setWindDownTime(minutes) },
                        label = { Text(stringResource(R.string.settings_minutes_format, minutes)) }
                    )
                }
            }

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // 3. Alarm Section
            Text(
                text = stringResource(R.string.settings_section_alarm),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Text(
                text = stringResource(R.string.settings_smart_alarm_window),
                style = MaterialTheme.typography.bodyMedium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 45).forEach { minutes ->
                    FilterChip(
                        selected = preferences.smartAlarmWindow == minutes,
                        onClick = { viewModel.setSmartAlarmWindow(minutes) },
                        label = { Text(stringResource(R.string.settings_smart_alarm_window_format, minutes)) }
                    )
                }
            }

            SettingsSwitchItem(
                label = stringResource(R.string.settings_alarm_sound),
                checked = preferences.isAlarmSoundEnabled,
                onCheckedChange = { viewModel.toggleAlarmSound(it) }
            )

            SettingsSwitchItem(
                label = stringResource(R.string.settings_alarm_vibration),
                checked = preferences.isAlarmVibrationEnabled,
                onCheckedChange = { viewModel.toggleAlarmVibration(it) }
            )

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // 4. Nap Section
            Text(
                text = stringResource(R.string.settings_nap_title),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                listOf(15, 30, 90).forEach { duration ->
                    val labelRes = when(duration) {
                        15 -> R.string.settings_nap_15
                        30 -> R.string.settings_nap_30
                        else -> R.string.settings_nap_90
                    }
                    val isSelected = preferences.preferredNapDuration == duration
                    
                    Surface(
                        onClick = { viewModel.setNapDuration(duration) },
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(selected = isSelected, onClick = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(text = stringResource(labelRes))
                        }
                    }
                }
            }

            Divider(modifier = Modifier.padding(vertical = 8.dp))

            // 5. Data Management Section
            Text(
                text = stringResource(R.string.settings_section_data),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.Bold
            )

            OutlinedButton(
                onClick = { showDeleteConfirm = 6 },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
            ) {
                Text(stringResource(R.string.settings_delete_6mo))
            }

            Button(
                onClick = { showDeleteConfirm = -1 },
                modifier = Modifier.fillMaxWidth(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error)
            ) {
                Text(stringResource(R.string.settings_delete_all))
            }
        }
    }
}

@Composable
fun SettingsSwitchItem(
    label: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(text = label, style = MaterialTheme.typography.bodyLarge)
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
