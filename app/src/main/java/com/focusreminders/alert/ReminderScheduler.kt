package com.focusreminders.alert

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.focusreminders.data.Reminder

object ReminderScheduler {
  const val EXTRA_REMINDER_ID = "reminder_id"
  const val EXTRA_REMINDER_TITLE = "reminder_title"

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
      alarmManager.cancel(pendingIntent(context, reminderId, ""))
  }

  fun rescheduleAll(context: Context, reminders: List<Reminder>) {
      reminders.filter { !it.isDone && it.triggerAtMillis > System.currentTimeMillis() }
          .forEach { schedule(context, it) }
  }

  private fun pendingIntent(context: Context, reminder: Reminder): PendingIntent =
      pendingIntent(context, reminder.id, reminder.title)

  private fun pendingIntent(context: Context, id: Long, title: String): PendingIntent {
      val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
          putExtra(EXTRA_REMINDER_ID, id)
          putExtra(EXTRA_REMINDER_TITLE, title)
      }
      return PendingIntent.getBroadcast(
          context,
          id.toInt(),
          intent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
  }
}