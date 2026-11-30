package com.focusreminders.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val triggerAtMillis: Long,
    val createdAtMillis: Long = System.currentTimeMillis(),
    val isDone: Boolean = false,
    val completedAtMillis: Long? = null,
    /** null = Auto (system default alarm sound). */
    val alertSoundUri: String? = null,
)