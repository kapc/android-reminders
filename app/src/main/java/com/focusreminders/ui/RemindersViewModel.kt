package com.focusreminders.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.focusreminders.alert.ReminderScheduler
import com.focusreminders.data.AppDatabase
import com.focusreminders.data.Reminder
import com.focusreminders.data.ReminderRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.ZoneId

class RemindersViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = ReminderRepository(AppDatabase.get(application).reminderDao())

    val upcomingReminders: StateFlow<List<Reminder>> = repository.observeActive()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val doneReminders: StateFlow<List<Reminder>> = repository.observeDone()
        .flowOn(Dispatchers.IO)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    fun addReminder(
        title: String,
        triggerAtMillis: Long,
        alertSoundUri: String? = null,
        onSuccess: () -> Unit = {},
        onScheduleWarning: () -> Unit = {},
        onError: (String) -> Unit = {},
    ) {
        viewModelScope.launch {
            runCatching {
                val reminder = withContext(Dispatchers.IO) {
                    val id = repository.add(title, triggerAtMillis, alertSoundUri)
                    repository.getById(id)
                        ?: Reminder(
                            id = id,
                            title = title.trim(),
                            triggerAtMillis = triggerAtMillis,
                            alertSoundUri = alertSoundUri,
                        )
                }
                onSuccess()
                if (!scheduleAlarm(reminder)) onScheduleWarning()
            }.onFailure { onError(it.message ?: "Could not save") }
        }
    }

    fun reschedule(reminder: Reminder, newTriggerMillis: Long) {
        viewModelScope.launch {
            ReminderScheduler.cancel(getApplication(), reminder.id)
            val updated = reminder.copy(triggerAtMillis = newTriggerMillis)
            withContext(Dispatchers.IO) { repository.update(updated) }
            ReminderScheduler.schedule(getApplication(), updated)
        }
    }

    fun saveChanges(
        reminder: Reminder,
        onScheduleWarning: () -> Unit = {},
    ) {
        viewModelScope.launch {
            ReminderScheduler.cancel(getApplication(), reminder.id)
            withContext(Dispatchers.IO) { repository.update(reminder) }
            if (!scheduleAlarm(reminder)) onScheduleWarning()
        }
    }

    fun updateTitle(reminder: Reminder, title: String) {
        viewModelScope.launch {
            withContext(Dispatchers.IO) {
                repository.update(reminder.copy(title = title.trim()))
            }
        }
    }

    fun markDone(reminder: Reminder) {
        viewModelScope.launch {
            ReminderScheduler.cancel(getApplication(), reminder.id)
            withContext(Dispatchers.IO) { repository.markDone(reminder) }
        }
    }

    fun delete(reminder: Reminder) {
        viewModelScope.launch {
            ReminderScheduler.cancel(getApplication(), reminder.id)
            withContext(Dispatchers.IO) { repository.delete(reminder) }
        }
    }

    private fun scheduleAlarm(reminder: Reminder): Boolean =
        runCatching { ReminderScheduler.schedule(getApplication(), reminder) }.isSuccess

    companion object {
        fun defaultTrigger(): Long =
            LocalDateTime.now()
                .plusMinutes(30)
                .atZone(ZoneId.systemDefault())
                .toInstant()
                .toEpochMilli()
    }
}