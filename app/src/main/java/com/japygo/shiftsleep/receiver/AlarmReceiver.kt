package com.japygo.shiftsleep.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.japygo.shiftsleep.domain.util.NotificationHelper
import android.app.NotificationManager

class AlarmReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_CAFFEINE_REMINDER = "ACTION_CAFFEINE_REMINDER"
        const val ACTION_SLEEP_REMINDER = "ACTION_SLEEP_REMINDER"
    }

    override fun onReceive(context: Context, intent: Intent) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        
        when (intent.action) {
            ACTION_CAFFEINE_REMINDER -> {
                val notification = NotificationHelper.buildCaffeineNotification(context)
                notificationManager.notify(2001, notification)
            }
            ACTION_SLEEP_REMINDER -> {
                val notification = NotificationHelper.buildSleepReminderNotification(context)
                notificationManager.notify(2002, notification)
            }
        }
    }
}
