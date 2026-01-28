package com.japygo.shiftsleep.receiver

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.japygo.shiftsleep.domain.util.NotificationHelper
import android.app.NotificationManager
import androidx.core.app.NotificationCompat
import com.japygo.shiftsleep.R

class AlarmReceiver : BroadcastReceiver() {
    companion object {
        const val ACTION_SLEEP_REMINDER = "com.japygo.shiftsleep.action.SLEEP_REMINDER"
        const val ACTION_CAFFEINE_REMINDER = "com.japygo.shiftsleep.action.CAFFEINE_REMINDER"
        const val ACTION_NAP_ALARM = "com.japygo.shiftsleep.action.NAP_ALARM"
        const val ACTION_LIGHT_THERAPY = "com.japygo.shiftsleep.action.LIGHT_THERAPY"
    }

    override fun onReceive(context: Context, intent: Intent) {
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
                // High priority notification for Nap Wake Up
                showNotification(
                    context,
                    context.getString(R.string.notification_nap_title),
                    context.getString(R.string.notification_nap_msg),
                    highPriority = true
                )
            }
            ACTION_LIGHT_THERAPY -> {
                val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
                val notification = NotificationHelper.buildLightTherapyNotification(context)
                notificationManager.notify(2004, notification)
            }
        }
    }
    private fun showNotification(context: Context, title: String, message: String, highPriority: Boolean = false) {
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        // Channel ID logic (simplified, assuming channels created in App)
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
