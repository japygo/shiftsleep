package com.japygo.shiftsleep.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import android.os.PowerManager
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.WorkManager
import java.util.concurrent.TimeUnit
import com.japygo.shiftsleep.worker.SleepTrackingWatchdogWorker
import com.japygo.shiftsleep.domain.repository.UserPreferencesRepository
import com.japygo.shiftsleep.MainActivity
import com.japygo.shiftsleep.R
import com.japygo.shiftsleep.data.classifier.SleepClassifier
import com.japygo.shiftsleep.data.sensor.AccelerometerManager
import com.japygo.shiftsleep.data.sensor.AudioCaptureManager
import dagger.hilt.android.AndroidEntryPoint
import java.time.LocalDateTime
import javax.inject.Inject
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.launch
import kotlin.math.sqrt
import kotlin.math.log10


@AndroidEntryPoint
class SleepTrackingService : Service() {

    @Inject
    lateinit var accelerometerManager: AccelerometerManager

    @Inject
    lateinit var audioCaptureManager: AudioCaptureManager
    
    @Inject
    lateinit var sleepClassifier: SleepClassifier

    @Inject
    lateinit var sleepRepository: com.japygo.shiftsleep.domain.repository.SleepRepository

    @Inject
    lateinit var userPreferencesRepository: UserPreferencesRepository

    @Inject
    lateinit var sleepScoreCalculator: com.japygo.shiftsleep.domain.util.SleepScoreCalculator

    private var wakeLock: PowerManager.WakeLock? = null

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    // Session Data
    private var sessionStartTime: LocalDateTime? = null
    private val sleepLogs = mutableListOf<com.japygo.shiftsleep.data.local.entity.SleepLogEntity>()

    // Smart Alarm Data
    private var targetWakeUpTime: LocalDateTime? = null
    private var smartAlarmWindowMinutes: Long = 30
    private var isSmartAlarmEnabled: Boolean = false
    private var isAlarmTriggered: Boolean = false
    private var isAlarmSoundEnabled: Boolean = true
    private var isAlarmVibrationEnabled: Boolean = true
    
    // Smart Alarm Movement Queue (stores max movement per minute for last 30 mins)
    private val movementQueue = java.util.ArrayDeque<Float>(30)
    private var adaptiveThreshold: Float = com.japygo.shiftsleep.domain.model.SmartAlarmThresholds.MOVEMENT_THRESHOLD
    
    // Auto Start
    private var autoStartDelaySeconds: Int = 10

    companion object {
        const val CHANNEL_ID = "sleep_tracking_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"
        const val ACTION_PREPARE_AUTO_START = "ACTION_PREPARE_AUTO_START" // Legacy or kept for reference
        const val ACTION_AUTO_START_COUNTDOWN = "ACTION_AUTO_START_COUNTDOWN"
        const val ACTION_CANCEL_AUTO_START = "ACTION_CANCEL_AUTO_START"
        
        const val EXTRA_TARGET_TIME = "EXTRA_TARGET_TIME" // ISO String
        const val EXTRA_SMART_WINDOW = "EXTRA_SMART_WINDOW" // Int
        const val EXTRA_ALARM_SOUND = "EXTRA_ALARM_SOUND" // Boolean
        const val EXTRA_ALARM_VIBRATION = "EXTRA_ALARM_VIBRATION" // Boolean
        const val EXTRA_INTERRUPTION_CODE = "EXTRA_INTERRUPTION_CODE" // String

        private val _isTracking = MutableStateFlow(false)
        val isTracking = _isTracking.asStateFlow()
        
        private val _currentDecibel = MutableStateFlow(0f)
        val currentDecibel = _currentDecibel.asStateFlow()
    }
    
    private var autoStartJob: kotlinx.coroutines.Job? = null

    private val batteryReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == Intent.ACTION_BATTERY_LOW) {
                stopTracking(com.japygo.shiftsleep.domain.model.InterruptionReason.LOW_BATTERY)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
        registerReceiver(batteryReceiver, android.content.IntentFilter(Intent.ACTION_BATTERY_LOW))
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_AUTO_START_COUNTDOWN -> {
                prepareAutoStart(intent)
            }
            ACTION_CANCEL_AUTO_START -> {
                autoStartJob?.cancel()
                val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                notificationManager.cancel(NOTIFICATION_ID)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
            }
            ACTION_START -> {
                autoStartJob?.cancel() // Ensure auto-start is cancelled if manual start comes in or auto-start completes
                startTracking(intent)
            }
            ACTION_STOP -> {
                autoStartJob?.cancel()
                val code = intent?.getStringExtra(EXTRA_INTERRUPTION_CODE)
                val reason = com.japygo.shiftsleep.domain.model.InterruptionReason.fromCode(code)
                stopTracking(reason)
            }
        }
        return START_STICKY
    }
    
    private fun prepareAutoStart(intent: Intent) {
        val cancelIntent = Intent(this, SleepTrackingService::class.java).apply {
            action = ACTION_CANCEL_AUTO_START
        }
        val cancelPendingIntent = PendingIntent.getService(this, 0, cancelIntent, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)

        startXCountdown(intent, cancelPendingIntent)
    }

    private fun startXCountdown(originalIntent: Intent, cancelPendingIntent: PendingIntent) {
        autoStartJob = serviceScope.launch {
            for (i in 10 downTo 1) {
                showCountdownNotification(i, cancelPendingIntent)
                kotlinx.coroutines.delay(1000)
            }
            // Start actual tracking logic
            // We need to construct the intent for startTracking based on preferences implicitly or originalIntent
            // Assuming auto-start uses defaults.
            val startIntent = Intent(this@SleepTrackingService, SleepTrackingService::class.java).apply {
                action = ACTION_START
                // Add any extras from originalIntent if passed from Alarm
            }
            startTracking(startIntent)
        }
    }

    private fun showCountdownNotification(secondsLeft: Int, cancelPendingIntent: PendingIntent) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_auto_start_title))
            .setContentText(getString(R.string.notification_auto_start_msg, secondsLeft))
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_SERVICE)
            .addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.notification_auto_start_cancel), cancelPendingIntent)
            .setOngoing(true)
            .build()
        
        startForeground(NOTIFICATION_ID, notification)
    }


    
    // Extracted logic from ACTION_START handling to method
    private fun startTracking(intent: Intent?) {
        val targetStr = intent?.getStringExtra(EXTRA_TARGET_TIME)
        if (targetStr != null) {
            targetWakeUpTime = LocalDateTime.parse(targetStr)
            isSmartAlarmEnabled = true
        }
        smartAlarmWindowMinutes = intent?.getIntExtra(EXTRA_SMART_WINDOW, 30)?.toLong() ?: 30L
        
        // Alarm Settings
        isAlarmSoundEnabled = intent?.getBooleanExtra(EXTRA_ALARM_SOUND, true) ?: true
        isAlarmVibrationEnabled = intent?.getBooleanExtra(EXTRA_ALARM_VIBRATION, true) ?: true
        
        startTracking()
    }

    // AI Metrics
    private var accumulatedSnoringMinutes: Int = 0
    private var accumulatedNoiseEvents: Int = 0
    private var currentMinuteSnoreDetected: Boolean = false // Flag to avoid double counting per minute
    private var currentMinuteMaxMovement: Float = 0f
    private var minuteTrackerTime: Long = 0L

    // ... (existing code)

    private fun startTracking() {
        if (_isTracking.value) return
        
        startForegroundService()
        _isTracking.value = true
        sessionStartTime = LocalDateTime.now()
        isAlarmTriggered = false
        sleepLogs.clear()
        
        accumulatedSnoringMinutes = 0
        accumulatedNoiseEvents = 0
        currentMinuteSnoreDetected = false
        currentMinuteMaxMovement = 0f
        minuteTrackerTime = System.currentTimeMillis()
        
        acquireWakeLock()
        scheduleWatchdog()

        if (!checkPermissions()) {
            return
        }

        serviceScope.launch { userPreferencesRepository.setSleepTrackingActive(true) }
        
        accelerometerManager.start()
        
        // Minute Ticker for movement queue and metrics
        serviceScope.launch {
            while (_isTracking.value) {
                kotlinx.coroutines.delay(60_000) // Every minute
                
                // Update movement queue (max 30 minutes of data)
                if (movementQueue.size >= 30) movementQueue.pollFirst()
                movementQueue.addLast(currentMinuteMaxMovement)
                
                // Update adaptive threshold based on recent data (simple average * factor)
                if (movementQueue.size >= 10) {
                    val recentAvg = movementQueue.average().toFloat()
                    // Light sleep threshold: slightly above average movement
                    adaptiveThreshold = (recentAvg * 1.5f).coerceAtLeast(
                        com.japygo.shiftsleep.domain.model.SmartAlarmThresholds.MOVEMENT_THRESHOLD * 0.8f
                    ).coerceAtMost(
                        com.japygo.shiftsleep.domain.model.SmartAlarmThresholds.MOVEMENT_THRESHOLD * 1.5f
                    )
                }
                
                // Reset minute metrics
                if (currentMinuteSnoreDetected) accumulatedSnoringMinutes++
                currentMinuteSnoreDetected = false
                currentMinuteMaxMovement = 0f
            }
        }
        
        serviceScope.launch {
            accelerometerManager.movementFlow.collect { magnitude ->
                // Smart Alarm Logic with improved light sleep detection
                if (isSmartAlarmEnabled && !isAlarmTriggered) {
                     val now = LocalDateTime.now()
                     val target = targetWakeUpTime
                     if (target != null) {
                         val windowStart = target.minusMinutes(smartAlarmWindowMinutes)
                         val inWindow = now.isAfter(windowStart) && now.isBefore(target)
                         val isOverdue = now.isAfter(target)
                         
                         // Trigger on first light sleep detection in window, or if overdue
                         val isLightSleep = magnitude > adaptiveThreshold
                         if ((inWindow && isLightSleep) || isOverdue) {
                             triggerAlarm()
                         }
                         
                         // Auto Stop Logic (PRD 2.1)
                         if (now.isAfter(target.plusHours(com.japygo.shiftsleep.domain.model.SmartAlarmThresholds.AUTO_STOP_DELAY_HOURS))) {
                             stopTracking(com.japygo.shiftsleep.domain.model.InterruptionReason.ALARM_AUTO_STOP)
                             showNotification(
                                 getString(R.string.notification_auto_stop_title),
                                 getString(R.string.notification_auto_stop_msg)
                             )
                             return@collect
                         }
                     }
                }

                // Track peak movement for the current minute
                if (magnitude > currentMinuteMaxMovement) {
                    currentMinuteMaxMovement = magnitude
                }

                if (magnitude > 1.2f) { 
                    sleepLogs.add(
                        com.japygo.shiftsleep.data.local.entity.SleepLogEntity(
                            sessionId = 0,
                            timestamp = LocalDateTime.now(),
                            type = com.japygo.shiftsleep.data.local.entity.LogType.MOVEMENT,
                            value = magnitude
                        )
                    )
                }
            }
        }
        
        serviceScope.launch {
            // YAMNet typically expects ~0.975s at 16kHz = 15600 samples.
            val requiredSamples = 15600 
            val audioBufferAccumulator = ShortArray(requiredSamples)
            var bufferIndex = 0
            
            audioCaptureManager.startListening { chunk ->
                val db = calculateDb(chunk)
                _currentDecibel.value = db
                
                // Copy chunk to accumulator
                val remainingSpace = requiredSamples - bufferIndex
                val canCopy = minOf(chunk.size, remainingSpace)
                
                System.arraycopy(chunk, 0, audioBufferAccumulator, bufferIndex, canCopy)
                bufferIndex += canCopy
                
                if (bufferIndex >= requiredSamples) {
                     val processingBuffer = audioBufferAccumulator.copyOf()
                     
                     // Reset buffer (simple non-overlapping)
                     bufferIndex = 0
                     
                     serviceScope.launch {
                        val result = sleepClassifier.classify(processingBuffer) 

                        if (result.isSnoring) {
                            currentMinuteSnoreDetected = true
                            
                            if (db > 40) { 
                                 sleepLogs.add(
                                    com.japygo.shiftsleep.data.local.entity.SleepLogEntity(
                                        sessionId = 0,
                                        timestamp = LocalDateTime.now(),
                                        type = com.japygo.shiftsleep.data.local.entity.LogType.AUDIO,
                                        value = db,
                                        label = "Snoring: ${result.topLabel}"
                                    )
                                )
                            }
                        } else if (result.isNoise && db > 50) {
                            accumulatedNoiseEvents++
                        }

                        // Simple 1-minute bucket tracking
                        val now = System.currentTimeMillis()
                        if (now - minuteTrackerTime > 60000) {
                            // Save the peak movement for this minute if it hasn't been logged yet
                            // (We log high movements immediately, but need a baseline for quiet minutes)
                            sleepLogs.add(
                                com.japygo.shiftsleep.data.local.entity.SleepLogEntity(
                                    sessionId = 0,
                                    timestamp = LocalDateTime.now(),
                                    type = com.japygo.shiftsleep.data.local.entity.LogType.MOVEMENT,
                                    value = currentMinuteMaxMovement
                                )
                            )

                            if (currentMinuteSnoreDetected) {
                                accumulatedSnoringMinutes++
                                currentMinuteSnoreDetected = false
                            }
                            currentMinuteMaxMovement = 0f
                            minuteTrackerTime = now
                            serviceScope.launch { userPreferencesRepository.updateHeartbeat() }
                        }
                    }
                }
            }
        }
    }

    private fun stopTracking(reason: com.japygo.shiftsleep.domain.model.InterruptionReason = com.japygo.shiftsleep.domain.model.InterruptionReason.USER_WOKE_UP) {
        if (!_isTracking.value) return

        accelerometerManager.stop()
        audioCaptureManager.stopListening()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
        _isTracking.value = false
        
        releaseWakeLock()
        cancelWatchdog()
        serviceScope.launch { userPreferencesRepository.setSleepTrackingActive(false) }
        
        val endTime = LocalDateTime.now()
        val startTime = sessionStartTime ?: endTime.minusHours(8)
        
        serviceScope.launch {
            val logList = sleepLogs.toList()
            val durationMinutes = java.time.temporal.ChronoUnit.MINUTES.between(startTime, endTime)

            // Interruption Logic Handling
            when (val result = handleTrackingInterruption(durationMinutes.toInt())) {
                is MeasurementResult.Discarded -> {
                    showDiscardNotification()
                    return@launch
                }
                is MeasurementResult.SavedAsNap -> {
                    saveSleepSession(startTime, endTime, logList, "NAP", reason, result)
                }
                is MeasurementResult.Incomplete -> {
                     saveSleepSession(startTime, endTime, logList, "NORMAL", reason, result)
                }
                is MeasurementResult.Completed -> {
                    saveSleepSession(startTime, endTime, logList, "NORMAL", reason, result)
                }
            }
        }
    }

    private fun handleTrackingInterruption(durationMinutes: Int): MeasurementResult {
        return when {
            durationMinutes < 60 -> MeasurementResult.Discarded
            durationMinutes < 180 -> MeasurementResult.SavedAsNap
            else -> MeasurementResult.Incomplete
        }
    }

    private suspend fun saveSleepSession(
        startTime: LocalDateTime,
        endTime: LocalDateTime,
        logsToSave: List<com.japygo.shiftsleep.data.local.entity.SleepLogEntity>,
        sleepType: String,
        reason: com.japygo.shiftsleep.domain.model.InterruptionReason,
        resultType: MeasurementResult
    ) {
         // Get user target preference for fallback
         val prefs = userPreferencesRepository.getUserPreferences().first()
         val userTargetMinutes = (prefs.targetSleepHours * 60).toInt()

         // Calculate Target Sleep Duration (minutes)
         val targetMinutes = if (targetWakeUpTime != null && targetWakeUpTime!!.isAfter(startTime)) {
             java.time.temporal.ChronoUnit.MINUTES.between(startTime, targetWakeUpTime).toInt()
         } else {
             userTargetMinutes
         }

         // Calculate Score
         val yesterdayDebt = sleepRepository.getYesterdayDebtMinutes() ?: 0
         val isPreviousDayDebtHigh = yesterdayDebt >= 90
         
         val scoreResult = sleepScoreCalculator.calculate(
             startTime = startTime,
             endTime = endTime,
             logs = logsToSave,
             snoringMinutes = accumulatedSnoringMinutes,
             noiseEvents = accumulatedNoiseEvents,
             targetSleepMinutes = targetMinutes,
             isPreviousDayDebtHigh = isPreviousDayDebtHigh
         )
         
         sleepRepository.saveSession(
             startTime = startTime, 
             endTime = endTime, 
             logs = logsToSave, 
             snoringMinutes = accumulatedSnoringMinutes, 
             noiseEvents = accumulatedNoiseEvents,
             scoreResult = scoreResult,
             targetSleepMinutes = targetMinutes,
             sleepType = sleepType,
             interruptionReason = reason.code
         )
         
         // Save debt history for this session
         val durationMinutes = java.time.temporal.ChronoUnit.MINUTES.between(startTime, endTime).toInt()
         val debtChange = (targetMinutes - durationMinutes).toInt()
         val sleepDebtMinutes = (yesterdayDebt + debtChange).coerceAtLeast(0)
         
         // Logic for incomplete sleep vs full sleep affecting debt could be refined here
         // For now, using duration
         val isLowSleepDay = durationMinutes < 360 // Less than 6h
         val previousHistory = sleepRepository.getMaxConsecutiveLowSleepDays(java.time.LocalDate.now().minusDays(7))
         val consecutiveLowDays = if (isLowSleepDay) (previousHistory ?: 0) + 1 else 0
         
         sleepRepository.saveDebtHistory(
             date = java.time.LocalDate.now(),
             cumulativeDebtMinutes = sleepDebtMinutes,
             dailyChangeMinutes = debtChange,
             consecutiveLowSleepDays = consecutiveLowDays
         )
    }

    sealed interface MeasurementResult {
        object Discarded : MeasurementResult
        object SavedAsNap : MeasurementResult
        object Incomplete : MeasurementResult
        object Completed : MeasurementResult
    }

    private fun showDiscardNotification() {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("측정 취소됨 (Measurement Cancelled)")
            .setContentText("1시간 미만은 저장되지 않습니다 (Not saved < 1h)")
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(1003, notification)
    }

    private fun startForegroundService(isPreStart: Boolean = false) {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val notificationBuilder = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)

        if (isPreStart) {
             notificationBuilder
                 .setContentTitle(getString(R.string.notification_auto_start_title))
                 .setContentText(getString(R.string.notification_auto_start_msg, autoStartDelaySeconds))
                 .setPriority(NotificationCompat.PRIORITY_HIGH) // Heads-up
                 
             // Add Cancel Action
             val cancelIntent = Intent(this, SleepTrackingService::class.java).apply {
                 action = ACTION_CANCEL_AUTO_START
             }
             val cancelPendingIntent = PendingIntent.getService(
                 this, 0, cancelIntent, PendingIntent.FLAG_IMMUTABLE
             )
             notificationBuilder.addAction(android.R.drawable.ic_menu_close_clear_cancel, getString(R.string.notification_auto_start_cancel), cancelPendingIntent)
        } else {
             notificationBuilder
                 .setContentTitle(getString(R.string.app_name))
                 .setContentText(getString(R.string.notification_content_text))
        }
            
        val notification = notificationBuilder.build()
            
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ServiceCompat.startForeground(
                this,
                NOTIFICATION_ID,
                notification,
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE
                } else {
                    0
                }
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel_name),
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = getString(R.string.notification_channel_description)
            }
            val manager = getSystemService(NotificationManager::class.java)
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        if (_isTracking.value) {
            stopTracking(com.japygo.shiftsleep.domain.model.InterruptionReason.SYSTEM_KILLED)
        }
        super.onDestroy()
        unregisterReceiver(batteryReceiver)
        serviceScope.cancel()
    }
    
    private fun calculateDb(buffer: ShortArray): Float {
        var sum = 0.0
        for (i in buffer.indices) {
            sum += buffer[i].toDouble() * buffer[i]
        }
        if (buffer.isNotEmpty()) {
            val rms = sqrt(sum / buffer.size)
            if (rms > 0) {
                return (20 * log10(rms)).toFloat()
            }
        }
        return 0f
    }

    private fun checkPermissions(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val hasActivityRecognition = androidx.core.content.ContextCompat.checkSelfPermission(
                this, android.Manifest.permission.ACTIVITY_RECOGNITION
            ) == android.content.pm.PackageManager.PERMISSION_GRANTED
            
            if (!hasActivityRecognition) {
                // Assuming PERMISSION_REVOKED is defined in InterruptionReason as per prompt
                stopTracking(com.japygo.shiftsleep.domain.model.InterruptionReason.PERMISSION_REVOKED)
                showPermissionRevokedNotification()
                return false
            }
        }
        return true
    }

    private fun showPermissionRevokedNotification() {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.notification_permission_revoked_title))
            .setContentText(getString(R.string.notification_permission_revoked_msg))
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .build()
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(1005, notification)
    }
    
    private fun triggerAlarm() {
        isAlarmTriggered = true
        // Trigger generic Notification with Full Screen Intent (High Priority)
        val notification = com.japygo.shiftsleep.domain.util.NotificationHelper.buildAlarmNotification(
            this,
            isAlarmSoundEnabled,
            isAlarmVibrationEnabled
        )
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(1002, notification)
    }

    private fun acquireWakeLock() {
        val powerManager = getSystemService(Context.POWER_SERVICE) as PowerManager
        wakeLock = powerManager.newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "ShiftSleep:SleepTrackingService")
        wakeLock?.acquire(10 * 60 * 60 * 1000L) // 10 hours safety timeout
    }

    private fun releaseWakeLock() {
        if (wakeLock?.isHeld == true) {
            wakeLock?.release()
        }
        wakeLock = null
    }

    private fun scheduleWatchdog() {
        val request = PeriodicWorkRequestBuilder<SleepTrackingWatchdogWorker>(15, TimeUnit.MINUTES)
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "sleep_tracking_watchdog",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }

    private fun showNotification(title: String, message: String) {
        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(title)
            .setContentText(message)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .build()
        val manager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.notify(1004, notification)
    }

    private fun cancelWatchdog() {
        WorkManager.getInstance(this).cancelUniqueWork("sleep_tracking_watchdog")
    }
}
