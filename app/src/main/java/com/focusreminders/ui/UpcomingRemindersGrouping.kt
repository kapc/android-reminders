package com.focusreminders.ui

import com.focusreminders.data.Reminder
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class UpcomingDayGroup(
    val dayStartEpochMillis: Long,
    val localDate: LocalDate,
    val reminders: List<Reminder>,
)

fun groupUpcomingByDay(
    reminders: List<Reminder>,
    zone: ZoneId = ZoneId.systemDefault(),
): List<UpcomingDayGroup> =
    reminders
        .groupBy { Instant.ofEpochMilli(it.triggerAtMillis).atZone(zone).toLocalDate() }
        .map { (date, dayReminders) ->
            UpcomingDayGroup(
                dayStartEpochMillis = date.atStartOfDay(zone).toInstant().toEpochMilli(),
                localDate = date,
                reminders = dayReminders.sortedBy { it.triggerAtMillis },
            )
        }
        .sortedBy { it.dayStartEpochMillis }

fun remindersOnDay(
    reminders: List<Reminder>,
    dayStartEpochMillis: Long,
    zone: ZoneId = ZoneId.systemDefault(),
): List<Reminder> {
    val target = Instant.ofEpochMilli(dayStartEpochMillis).atZone(zone).toLocalDate()
    return reminders
        .filter {
            Instant.ofEpochMilli(it.triggerAtMillis).atZone(zone).toLocalDate() == target
        }
        .sortedBy { it.triggerAtMillis }
}

fun UpcomingDayGroup.dayLabel(today: LocalDate, zone: ZoneId): String {
    val date = localDate
    return when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        else ->
            date.atStartOfDay(zone).format(
                java.time.format.DateTimeFormatter.ofPattern("EEE, MMM d"),
            )
    }
}