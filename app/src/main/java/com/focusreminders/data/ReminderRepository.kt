package com.focusreminders.data

import kotlinx.coroutines.flow.Flow

class ReminderRepository(private val dao: ReminderDao) {
    fun observeActive(): Flow<List<Reminder>> = dao.observeActive()

    fun observeDone(): Flow<List<Reminder>> = dao.observeDone()

    suspend fun getById(id: Long): Reminder? = dao.getById(id)

    suspend fun getUpcoming(): List<Reminder> = dao.getUpcoming()

    suspend fun add(title: String, triggerAtMillis: Long, alertSoundUri: String? = null): Long {
        val trimmed = title.trim()
        require(trimmed.isNotEmpty()) { "Title required" }
        return dao.insert(
            Reminder(
                title = trimmed,
                triggerAtMillis = triggerAtMillis,
                alertSoundUri = alertSoundUri,
            ),
        )
    }

    suspend fun update(reminder: Reminder) = dao.update(reminder)

    suspend fun markDone(reminder: Reminder) =
        dao.update(
            reminder.copy(
                isDone = true,
                completedAtMillis = System.currentTimeMillis(),
            ),
        )

    suspend fun delete(reminder: Reminder) = dao.delete(reminder)
}