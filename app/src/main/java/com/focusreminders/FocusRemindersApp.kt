package com.focusreminders

import android.app.Application
import com.focusreminders.alert.ReminderNotifications

class FocusRemindersApp : Application() {
    override fun onCreate() {
        super.onCreate()
        ReminderNotifications.ensureChannel(this)
    }
}