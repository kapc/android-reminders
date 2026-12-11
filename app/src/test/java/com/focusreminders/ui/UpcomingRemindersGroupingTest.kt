package com.focusreminders.ui

import com.focusreminders.data.Reminder
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class UpcomingRemindersGroupingTest {
    private val zone = ZoneId.of("America/Los_Angeles")

    private fun at(date: LocalDate, time: LocalTime): Long =
        date.atTime(time).atZone(zone).toInstant().toEpochMilli()

    @Test
  fun groupsByLocalDayAndSortsSoonestDayFirst() {
        val dec12 = LocalDate.of(2026, 12, 12)
        val dec13 = dec12.plusDays(1)
        val reminders = listOf(
            Reminder(id = 2, title = "B", triggerAtMillis = at(dec13, LocalTime.of(9, 0))),
            Reminder(id = 1, title = "A", triggerAtMillis = at(dec12, LocalTime.of(18, 0))),
            Reminder(id = 3, title = "C", triggerAtMillis = at(dec12, LocalTime.of(8, 0))),
        )

        val groups = groupUpcomingByDay(reminders, zone)

        assertEquals(2, groups.size)
        assertEquals(dec12, groups[0].localDate)
        assertEquals(listOf(3L, 1L), groups[0].reminders.map { it.id })
        assertEquals(dec13, groups[1].localDate)
    }

    @Test
  fun remindersOnDayFiltersMatchingDay() {
        val day = LocalDate.of(2026, 12, 12)
        val dayStart = day.atStartOfDay(zone).toInstant().toEpochMilli()
        val reminders = listOf(
            Reminder(id = 1, title = "A", triggerAtMillis = at(day, LocalTime.NOON)),
            Reminder(id = 2, title = "B", triggerAtMillis = at(day.plusDays(1), LocalTime.NOON)),
        )

        val onDay = remindersOnDay(reminders, dayStart, zone)

        assertEquals(1, onDay.size)
        assertEquals(1L, onDay.single().id)
    }
}