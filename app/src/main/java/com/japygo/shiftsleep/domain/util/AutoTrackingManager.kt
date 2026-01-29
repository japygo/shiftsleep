package com.japygo.shiftsleep.domain.util

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.japygo.shiftsleep.receiver.AlarmReceiver
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject

class AutoTrackingManager @Inject constructor(
    @dagger.hilt.android.qualifiers.ApplicationContext private val context: Context
) {
    private val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleAutoStart(bedTime: LocalDateTime) {
         if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.S) {
             if (!alarmManager.canScheduleExactAlarms()) {
                 // Logging or robust handling would be better
                 return
             }
         }
         
         val intent = Intent(context, AlarmReceiver::class.java).apply {
             action = AlarmReceiver.ACTION_AUTO_START_TRIGGER
         }
         
         val pendingIntent = PendingIntent.getBroadcast(
             context,
             REQUEST_CODE_AUTO_START,
             intent,
             PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
         )
         
         val triggerTime = bedTime.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
         
         try {
             alarmManager.setExactAndAllowWhileIdle(
                 AlarmManager.RTC_WAKEUP,
                 triggerTime,
                 pendingIntent
             )
         } catch (e: SecurityException) {
             e.printStackTrace()
         }
    }
    
    fun cancelAutoStart() {
        val intent = Intent(context, AlarmReceiver::class.java).apply {
             action = AlarmReceiver.ACTION_AUTO_START_TRIGGER
         }
         val pendingIntent = PendingIntent.getBroadcast(
             context,
             REQUEST_CODE_AUTO_START,
             intent,
             PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
         )
         alarmManager.cancel(pendingIntent)
    }
    
    companion object {
        const val REQUEST_CODE_AUTO_START = 8888
    }
}
