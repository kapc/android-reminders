package com.focusreminders.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {
    @Query("SELECT * FROM reminders WHERE isDone = 0 ORDER BY triggerAtMillis ASC")
    fun observeActive(): Flow<List<Reminder>>

    @Query(
        """
        SELECT * FROM reminders WHERE isDone = 1
        ORDER BY COALESCE(completedAtMillis, triggerAtMillis) DESC, id DESC
        """,
    )
    fun observeDone(): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getById(id: Long): Reminder?

    @Query("SELECT * FROM reminders WHERE isDone = 0 AND triggerAtMillis > :now ORDER BY triggerAtMillis ASC")
    suspend fun getUpcoming(now: Long = System.currentTimeMillis()): List<Reminder>

    @Insert
    suspend fun insert(reminder: Reminder): Long

    @Update
    suspend fun update(reminder: Reminder)

    @Delete
    suspend fun delete(reminder: Reminder)
}