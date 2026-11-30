package com.focusreminders.ui

import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.ZoneOffset

object TriggerDateTime {
    /**
     * Material3 [androidx.compose.material3.DatePicker] stores selected days as UTC midnight.
     */
    fun datePickerUtcMillis(localDate: LocalDate): Long =
        localDate.atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()

    fun datePickerUtcToLocalDate(utcMillis: Long): LocalDate =
        Instant.ofEpochMilli(utcMillis).atZone(ZoneOffset.UTC).toLocalDate()

    /** Apply a date-picker day to existing trigger, keeping its local time-of-day. */
    fun applyPickedDate(existingTriggerMillis: Long, pickedUtcDateMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        val time = Instant.ofEpochMilli(existingTriggerMillis).atZone(zone).toLocalTime()
        val updated = LocalDateTime.of(datePickerUtcToLocalDate(pickedUtcDateMillis), time)
        return updated.atZone(zone).toInstant().toEpochMilli()
    }

    /** Apply a time picker's hour/minute to existing trigger, keeping its local date. */
    fun applyPickedTime(existingTriggerMillis: Long, hour: Int, minute: Int, zone: ZoneId = ZoneId.systemDefault()): Long {
        val date = Instant.ofEpochMilli(existingTriggerMillis).atZone(zone).toLocalDate()
        val updated = LocalDateTime.of(date, LocalTime.of(hour, minute))
        return ensureFuture(updated.atZone(zone).toInstant().toEpochMilli(), zone)
    }

    /** If the picked local time already passed today, use the same clock time tomorrow. */
    fun ensureFuture(triggerMillis: Long, zone: ZoneId = ZoneId.systemDefault()): Long {
        if (triggerMillis > System.currentTimeMillis()) return triggerMillis
        return Instant.ofEpochMilli(triggerMillis).atZone(zone).plusDays(1).toInstant().toEpochMilli()
    }
}