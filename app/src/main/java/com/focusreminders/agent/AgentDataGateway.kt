package com.focusreminders.agent

import android.content.Context
import com.focusreminders.alert.ReminderScheduler
import com.focusreminders.data.AppDatabase
import com.focusreminders.data.NoteRepository
import com.focusreminders.data.Reminder
import com.focusreminders.data.ReminderRepository
import com.focusreminders.ui.RemindersViewModel
import com.focusreminders.ui.TriggerDateTime
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.time.ZoneId

/**
 * Shared write path for the UI and on-device agents (Gemini AppFunctions).
 */
class AgentDataGateway(context: Context) {
    private val appContext = context.applicationContext
    private val reminderRepository = ReminderRepository(AppDatabase.get(appContext).reminderDao())
    private val noteRepository = NoteRepository(AppDatabase.get(appContext).noteDao())

    suspend fun addReminder(title: String, triggerAtEpochMillis: Long?): CreatedReminder =
        withContext(Dispatchers.IO) {
            val trimmed = title.trim()
            require(trimmed.isNotEmpty()) { "Reminder title is required." }
            val trigger = resolveTrigger(triggerAtEpochMillis)
            val id = reminderRepository.add(trimmed, trigger, alertSoundUri = null)
            val reminder = reminderRepository.getById(id)
                ?: Reminder(id = id, title = trimmed, triggerAtMillis = trigger)
            ReminderScheduler.schedule(appContext, reminder)
            CreatedReminder(id = id, title = trimmed, triggerAtEpochMillis = trigger)
        }

    suspend fun addNote(title: String?, details: String?): CreatedNote =
        withContext(Dispatchers.IO) {
            val trimmedTitle = title?.trim().orEmpty()
            val trimmedDetails = details?.trim().orEmpty()
            require(trimmedTitle.isNotEmpty() || trimmedDetails.isNotEmpty()) {
                "Provide a note title, details, or both."
            }
            val id = noteRepository.add(trimmedTitle, trimmedDetails)
            CreatedNote(id = id, title = trimmedTitle, details = trimmedDetails)
        }

    private fun resolveTrigger(triggerAtEpochMillis: Long?): Long {
        val zone = ZoneId.systemDefault()
        if (triggerAtEpochMillis == null || triggerAtEpochMillis == 0L) {
            return RemindersViewModel.defaultTrigger()
        }
        return TriggerDateTime.ensureFuture(triggerAtEpochMillis, zone)
    }
}