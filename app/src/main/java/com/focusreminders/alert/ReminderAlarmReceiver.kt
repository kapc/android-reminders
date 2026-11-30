package com.focusreminders.alert

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class ReminderAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val id = intent.getLongExtra(ReminderScheduler.EXTRA_REMINDER_ID, -1L)
        val title = intent.getStringExtra(ReminderScheduler.EXTRA_REMINDER_TITLE).orEmpty()
        if (id < 0) return

        val soundUri = intent.getStringExtra(ReminderScheduler.EXTRA_ALERT_SOUND_URI)
        val serviceIntent = Intent(context, ReminderAlertService::class.java).apply {
            putExtra(ReminderScheduler.EXTRA_REMINDER_ID, id)
            putExtra(ReminderScheduler.EXTRA_REMINDER_TITLE, title)
            putExtra(ReminderScheduler.EXTRA_ALERT_SOUND_URI, soundUri)
        }
        ContextCompat.startForegroundService(context, serviceIntent)
    }
}