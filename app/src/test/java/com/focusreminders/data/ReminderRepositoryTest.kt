package com.focusreminders.data

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class ReminderRepositoryTest {
    private lateinit var repository: ReminderRepository

    @Before
    fun setUp() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val db = Room.inMemoryDatabaseBuilder(context, AppDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        repository = ReminderRepository(db.reminderDao())
    }

    @Test
    fun add_persistsReminderWithTriggerMillis() = runBlocking {
        val trigger = System.currentTimeMillis() + 90_000
        val id = repository.add("Water plants", trigger)
        val stored = repository.getById(id)

        assertNotNull(stored)
        assertEquals("Water plants", stored!!.title)
        assertEquals(trigger, stored.triggerAtMillis)
    }

    @Test
    fun activeReminders_sortedSoonestFirst() = runBlocking {
        val now = System.currentTimeMillis()
        repository.add("Later", now + 120_000)
        repository.add("Soon", now + 30_000)
        repository.add("Middle", now + 60_000)

        val active = repository.observeActive().first()
        assertEquals(listOf("Soon", "Middle", "Later"), active.map { it.title })
    }

    @Test
    fun markDone_setsCompletedAt_andDoneSortedRecentFirst() = runBlocking {
        val now = System.currentTimeMillis()
        val idA = repository.add("A", now + 60_000)
        val idB = repository.add("B", now + 120_000)
        val a = repository.getById(idA)!!
        val b = repository.getById(idB)!!

        repository.markDone(a)
        Thread.sleep(5)
        repository.markDone(b)

        val done = repository.observeDone().first()
        assertEquals(2, done.size)
        assertEquals("B", done[0].title)
        assertEquals("A", done[1].title)
        assertNotNull(done[0].completedAtMillis)
        assertTrue(done[0].completedAtMillis!! >= done[1].completedAtMillis!!)
    }
}