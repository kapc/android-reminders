package com.focusreminders.ui

import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Mirrors [RemindersScreen.save] validation so regressions are obvious without Compose UI tests.
 */
class RemindersViewModelValidationTest {
  @Test
    fun defaultTrigger_isInTheFuture() {
        assertTrue(RemindersViewModel.defaultTrigger() > System.currentTimeMillis())
    }

    @Test
    fun inMinutes_returnsFutureMillis() {
        val millis = RemindersViewModel.inMinutes(15)
        assertTrue(millis > System.currentTimeMillis())
    }
}