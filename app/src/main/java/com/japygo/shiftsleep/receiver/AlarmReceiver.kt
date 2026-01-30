package com.japygo.shiftsleep.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.japygo.shiftsleep.domain.util.NotificationHelper
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
import com.japygo.shiftsleep.R
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.CoroutineScope

@dagger.hilt.android.AndroidEntryPoint
class AlarmReceiver : BroadcastReceiver() {

    @javax.inject.Inject
    lateinit var userPreferencesRepository: com.japygo.shiftsleep.domain.repository.UserPreferencesRepository

    companion object {
        const val ACTION_SLEEP_REMINDER = "com.japygo.shiftsleep.action.SLEEP_REMINDER"
        const val ACTION_CAFFEINE_REMINDER = "com.japygo.shiftsleep.action.CAFFEINE_REMINDER"
        const val ACTION_NAP_ALARM = "com.japygo.shiftsleep.action.NAP_ALARM"
        const val ACTION_LIGHT_THERAPY = "com.japygo.shiftsleep.action.LIGHT_THERAPY"
        const val ACTION_AUTO_START_TRIGGER = "com.japygo.shiftsleep.action.AUTO_START_TRIGGER"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        
        // Use GlobalScope or a custom scope for simple execution, 
        // ensuring we finish pendingResult.
        // Using Dispatchers.Main is safe for goAsync lifecycle.
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.Main).launch {
            try {
                // Fetch latest preferences
                val prefs = userPreferencesRepository.getUserPreferences().first()
                
                when (intent.action) {
                    ACTION_CAFFEINE_REMINDER -> {
                        showNotification(
                            context,
                            context.getString(R.string.notification_caffeine_title),
                            context.getString(R.string.notification_caffeine_msg)
                        )
                    }
                    ACTION_SLEEP_REMINDER -> {
                        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        val notification = NotificationHelper.buildSleepReminderNotification(context)
                        notificationManager.notify(2002, notification)
                    }
                    ACTION_NAP_ALARM -> {
                        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        // Use the settings for Sound and Vibration
                        val notification = NotificationHelper.buildAlarmNotification(
                            context,
                            sound = prefs.isAlarmSoundEnabled,
                            vibration = prefs.isAlarmVibrationEnabled
                        )
                        // Use a distinct ID for Alarm Activity Launch
                        notificationManager.notify(2003, notification)
                    }
                    ACTION_LIGHT_THERAPY -> {
                        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                        val notification = NotificationHelper.buildLightTherapyNotification(context)
                        notificationManager.notify(2004, notification)
                    }
                    ACTION_AUTO_START_TRIGGER -> {
                        val serviceIntent = Intent(context, com.japygo.shiftsleep.service.SleepTrackingService::class.java).apply {
                            action = com.japygo.shiftsleep.service.SleepTrackingService.ACTION_AUTO_START_COUNTDOWN
                        }
                        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O) {
                            context.startForegroundService(serviceIntent)
                        } else {
                            context.startService(serviceIntent)
                        }
                    }
                }
            } catch (e: Exception) {
                e.printStackTrace()
            } finally {
                pendingResult.finish()
            }
        }
    }
    
    // Helper for simple text notifications (Caffeine)
    private fun showNotification(context: Context, title: String, message: String, highPriority: Boolean = false) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        val channelId = if (highPriority) "channel_alarm" else "channel_reminder"

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentTitle(title)
            .setContentText(message)
            .setPriority(if (highPriority) NotificationCompat.PRIORITY_MAX else NotificationCompat.PRIORITY_DEFAULT)
            .setCategory(if (highPriority) NotificationCompat.CATEGORY_ALARM else NotificationCompat.CATEGORY_REMINDER)
            .setAutoCancel(true)
            .build()

        notificationManager.notify(if (highPriority) 2003 else 2001, notification)
    }
}
