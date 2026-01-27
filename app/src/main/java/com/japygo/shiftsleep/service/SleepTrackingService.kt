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
import com.japygo.shiftsleep.MainActivity
import com.japygo.shiftsleep.R
import com.japygo.shiftsleep.data.classifier.SleepClassifier
import com.japygo.shiftsleep.data.sensor.AccelerometerManager
import com.japygo.shiftsleep.data.sensor.AudioCaptureManager
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject
import kotlin.math.log10
import kotlin.math.sqrt

@AndroidEntryPoint
class SleepTrackingService : Service() {

    @Inject
    lateinit var accelerometerManager: AccelerometerManager

    @Inject
    lateinit var audioCaptureManager: AudioCaptureManager
    
    @Inject
    lateinit var sleepClassifier: SleepClassifier // New injection

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    companion object {
        const val CHANNEL_ID = "sleep_tracking_channel"
        const val NOTIFICATION_ID = 1001
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP = "ACTION_STOP"

        // Simple state storage for MVP (Better in a specific Repository)
        private val _isTracking = MutableStateFlow(false)
        val isTracking = _isTracking.asStateFlow()
        
        // Debugging / Realtime UI
        private val _currentDecibel = MutableStateFlow(0f)
        val currentDecibel = _currentDecibel.asStateFlow()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTracking()
            ACTION_STOP -> stopTracking()
        }
        return START_STICKY
    }

    private fun startTracking() {
        if (_isTracking.value) return
        
        startForegroundService()
        _isTracking.value = true
        
        accelerometerManager.start()
        
        serviceScope.launch {
            accelerometerManager.movementFlow.collect { magnitude ->
                // TODO: Store movement event
                println("Movement detected: $magnitude")
            }
        }
        
        serviceScope.launch {
            audioCaptureManager.startListening { buffer ->
                // Calculate rough dB for UI visualization
                val db = calculateDb(buffer)
                _currentDecibel.value = db
                
                // Classify audio events
                serviceScope.launch {
                    val result = sleepClassifier.classify(buffer)
                    if (result != "Analyzing..." && result != "No Model") {
                        println("Audio Classification: $result") // Log for now
                    }
                }
            }
        }
    }

    private fun stopTracking() {
        _isTracking.value = false
        accelerometerManager.stop()
        audioCaptureManager.stopListening()
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    private fun startForegroundService() {
        val intent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        }
        val pendingIntent = PendingIntent.getActivity(
            this, 0, intent, PendingIntent.FLAG_IMMUTABLE
        )

        val notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle(getString(R.string.app_name))
            .setContentText(getString(R.string.notification_content_text))
            .setSmallIcon(R.mipmap.ic_launcher) // Replace with proper icon later
            .setContentIntent(pendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
            
        // ServiceCompat for Android 14+ type declaration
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
        super.onDestroy()
        stopTracking() // Ensure cleanup
        serviceScope.cancel()
    }
    
    // Simple RMS to dB calculation
    private fun calculateDb(buffer: ShortArray): Float {
        var sum = 0.0
        for (i in buffer.indices) {
            sum += buffer[i].toDouble() * buffer[i] // Cast to double to avoid overflow
        }
        if (buffer.isNotEmpty()) {
            val rms = sqrt(sum / buffer.size)
            if (rms > 0) {
                // RMS is roughly 0..32767. 
                // 20*log10(1) = 0 dB. 20*log10(32767) ~= 90.3 dB.
                // This is a relative dB scale, not absolute SPL, but good for visualization.
                return (20 * log10(rms)).toFloat()
            }
        }
        return 0f
    }
}
