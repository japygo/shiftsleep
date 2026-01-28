package com.japygo.shiftsleep

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class ShiftSleepApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        com.japygo.shiftsleep.domain.util.NotificationHelper.createNotificationChannels(this)
    }
}
