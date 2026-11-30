package com.focusreminders.alert

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.focusreminders.data.Reminder

object ReminderScheduler {
  const val EXTRA_REMINDER_ID = "reminder_id"
  const val EXTRA_REMINDER_TITLE = "reminder_title"
  const val EXTRA_ALERT_SOUND_URI = "alert_sound_uri"

  fun schedule(context: Context, reminder: Reminder) {
      if (reminder.isDone) return
      val alarmManager = context.getSystemService(AlarmManager::class.java)
      alarmManager.setExactAndAllowWhileIdle(
          AlarmManager.RTC_WAKEUP,
          reminder.triggerAtMillis,
          pendingIntent(context, reminder),
      )
  }

  fun cancel(context: Context, reminderId: Long) {
      val alarmManager = context.getSystemService(AlarmManager::class.java)
      alarmManager.cancel(pendingIntent(context, reminderId, "", null))
  }

  fun rescheduleAll(context: Context, reminders: List<Reminder>) {
      reminders.filter { !it.isDone && it.triggerAtMillis > System.currentTimeMillis() }
          .forEach { schedule(context, it) }
  }

  private fun pendingIntent(context: Context, reminder: Reminder): PendingIntent =
      pendingIntent(context, reminder.id, reminder.title, reminder.alertSoundUri)

  private fun pendingIntent(context: Context, id: Long, title: String, alertSoundUri: String? = null): PendingIntent {
      val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
          putExtra(EXTRA_REMINDER_ID, id)
          putExtra(EXTRA_REMINDER_TITLE, title)
          if (!alertSoundUri.isNullOrBlank()) {
              putExtra(EXTRA_ALERT_SOUND_URI, alertSoundUri)
          }
      }
      return PendingIntent.getBroadcast(
          context,
          id.toInt(),
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
  }
}