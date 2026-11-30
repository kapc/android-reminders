package com.focusreminders.ui

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

class TriggerDateTimeTest {
    private val pacific = ZoneId.of("America/Los_Angeles")

    @Test
    fun datePickerUtc_preservesCalendarDayInPacific() {
        val localDate = LocalDate.of(2026, 3, 15)
        val utcMillis = TriggerDateTime.datePickerUtcMillis(localDate)
        assertEquals(localDate, TriggerDateTime.datePickerUtcToLocalDate(utcMillis))
    }

    @Test
    fun applyPickedDate_keepsLocalTimeAndUsesPickedDay() {
        val existing = LocalDateTime.of(2026, 3, 10, 14, 30)
            .atZone(pacific)
            .toInstant()
            .toEpochMilli()
        val pickedUtc = TriggerDateTime.datePickerUtcMillis(LocalDate.of(2026, 6, 20))

        val merged = TriggerDateTime.applyPickedDate(existing, pickedUtc, pacific)

        val zoned = java.time.Instant.ofEpochMilli(merged).atZone(pacific)
        assertEquals(LocalDate.of(2026, 6, 20), zoned.toLocalDate())
        assertEquals(14, zoned.hour)
        assertEquals(30, zoned.minute)
    }

    @Test
    fun applyPickedDate_doesNotShiftDayWhenUsingUtcCalendarSemantics() {
        // Regression: treating picker millis as local zone shifted the day west of UTC.
        val zone = ZoneOffset.ofHours(-8)
        val existing = LocalDateTime.of(2026, 1, 15, 9, 0).atZone(zone).toInstant().toEpochMilli()
        val pickedUtc = TriggerDateTime.datePickerUtcMillis(LocalDate.of(2026, 12, 25))

        val merged = TriggerDateTime.applyPickedDate(existing, pickedUtc, zone)
        val resultDate = java.time.Instant.ofEpochMilli(merged).atZone(zone).toLocalDate()

        assertEquals(LocalDate.of(2026, 12, 25), resultDate)
    }

    @Test
    fun applyPickedTime_updatesHourAndMinuteOnly() {
        val zone = ZoneId.systemDefault()
        val futureDay = LocalDate.now(zone).plusDays(2)
        val existing = LocalDateTime.of(futureDay, LocalTime.of(8, 15))
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        val merged = TriggerDateTime.applyPickedTime(existing, 21, 45, zone)
        val zoned = java.time.Instant.ofEpochMilli(merged).atZone(zone)

        assertEquals(futureDay, zoned.toLocalDate())
        assertEquals(21, zoned.hour)
        assertEquals(45, zoned.minute)
    }
}