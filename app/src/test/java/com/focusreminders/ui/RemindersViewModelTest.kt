package com.focusreminders.ui

import android.app.Application
import android.os.Looper
import androidx.arch.core.executor.testing.InstantTaskExecutorRule
import androidx.test.core.app.ApplicationProvider
import com.focusreminders.data.AppDatabase
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.util.concurrent.CountDownLatch

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class RemindersViewModelTest {
    @get:Rule
    val instantTaskExecutorRule = InstantTaskExecutorRule()

    private fun drainMainLooperUntil(done: CountDownLatch) {
        val deadline = System.currentTimeMillis() + 5_000
        while (done.count > 0 && System.currentTimeMillis() < deadline) {
            shadowOf(Looper.getMainLooper()).idle()
            Thread.sleep(20)
        }
    }

    @Test
    fun addReminder_persistsToRoomAndInvokesSuccess() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = RemindersViewModel(app)
        val trigger = System.currentTimeMillis() + 120_000
        val done = CountDownLatch(1)
        var succeeded = false

        val title = "Walk the dog ${System.nanoTime()}"
        viewModel.addReminder(
            title = title,
            triggerAtMillis = trigger,
            onSuccess = {
                succeeded = true
                done.countDown()
            },
            onError = { done.countDown() },
        )

        drainMainLooperUntil(done)
        assertTrue(succeeded)

        val stored = runBlocking {
            withContext(Dispatchers.IO) {
                AppDatabase.get(app).reminderDao().getUpcoming()
                    .single { it.title == title }
            }
        }
        assertNotNull(stored)
        assertEquals(trigger, stored!!.triggerAtMillis)
    }

    @Test
    fun addReminder_usesExactTriggerFromPicker() {
        val app = ApplicationProvider.getApplicationContext<Application>()
        val viewModel = RemindersViewModel(app)
        val zone = java.time.ZoneId.systemDefault()
        val base = java.time.LocalDate.now().plusDays(1)
            .atTime(12, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        val customTrigger = TriggerDateTime.applyPickedTime(base, 16, 20, zone)
        val done = CountDownLatch(1)

        val title = "Custom time ${System.nanoTime()}"
        viewModel.addReminder(
            title,
            customTrigger,
            onSuccess = { done.countDown() },
            onError = { done.countDown() },
        )

        drainMainLooperUntil(done)

        val stored = runBlocking {
            withContext(Dispatchers.IO) {
                AppDatabase.get(app).reminderDao().getUpcoming().single { it.title == title }
            }
        }
        assertEquals(customTrigger, stored.triggerAtMillis)
    }
}