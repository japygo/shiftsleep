package com.japygo.shiftsleep.worker

import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import androidx.hilt.work.HiltWorker
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import com.japygo.shiftsleep.domain.repository.UserPreferencesRepository
import com.japygo.shiftsleep.service.SleepTrackingService
import dagger.assisted.Assisted
import dagger.assisted.AssistedInject
import kotlinx.coroutines.flow.first

@HiltWorker
class SleepTrackingWatchdogWorker @AssistedInject constructor(
    @Assisted private val context: Context,
    @Assisted workerParams: WorkerParameters,
    private val userPreferencesRepository: UserPreferencesRepository
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result {
        Log.d("Watchdog", "Checking sleep tracking status...")

        val isTracking = userPreferencesRepository.isSleepTrackingActive.first()
        if (!isTracking) {
            Log.d("Watchdog", "Tracking not active. Worker sleeping.")
            return Result.success()
        }

        val lastHeartbeat = userPreferencesRepository.lastHeartbeatTimestamp.first()
        val now = System.currentTimeMillis()
        val diffMinutes = (now - lastHeartbeat) / 1000 / 60

        // If heartbeat is older than 20 minutes, service might be dead
        if (diffMinutes > 20) {
            Log.e("Watchdog", "Heartbeat dead! Last heard $diffMinutes mins ago.")
            
            if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
                // Android 11 or lower: Attempt to restart service
                Log.d("Watchdog", "Attempting to restart service (Android < 12)")
                val intent = Intent(context, SleepTrackingService::class.java).apply {
                    action = SleepTrackingService.ACTION_START
                }
                try {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        context.startForegroundService(intent)
                    } else {
                        context.startService(intent)
                    }
                } catch (e: Exception) {
                    Log.e("Watchdog", "Failed to restart service: ${e.message}")
                    handleFailure()
                }
            } else {
                // Android 12+: Cannot start foreground service from background usually.
                // Just mark failure for morning feedback.
                Log.d("Watchdog", "Backgound start restricted (Android 12+). Marking failure.")
                handleFailure()
            }
        } else {
            Log.d("Watchdog", "Service alive. Heartbeat $diffMinutes mins ago.")
        }

        return Result.success()
    }

    private suspend fun handleFailure() {
        userPreferencesRepository.setTrackingFailureOccurred(true)
        userPreferencesRepository.setSleepTrackingActive(false)
    }
}
