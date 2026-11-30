package com.subman.app.data

import java.time.Instant
import java.time.LocalDateTime
import java.time.ZoneId

internal object ReminderSchedule {
    fun initialTrigger(
        dueDateEpochMillis: Long,
        daysBefore: Int,
        hourOfDay: Int,
        minute: Int,
        nowEpochMillis: Long,
        repeatDaily: Boolean,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long? {
        require(daysBefore >= 0)
        require(hourOfDay in 0..23)
        require(minute in 0..59)

        val dueDate = Instant.ofEpochMilli(dueDateEpochMillis).atZone(zone).toLocalDate()
        val reminderDateTime = dueDate.minusDays(daysBefore.toLong()).atTime(hourOfDay, minute)
        val reminderEpochMillis = reminderDateTime.atZone(zone).toInstant().toEpochMilli()
        if (reminderEpochMillis > nowEpochMillis) return reminderEpochMillis
        if (!repeatDaily) return null
        return nextDailyTrigger(nowEpochMillis, hourOfDay, minute, zone)
    }

    fun nextDailyTrigger(
        nowEpochMillis: Long,
        hourOfDay: Int,
        minute: Int,
        zone: ZoneId = ZoneId.systemDefault(),
    ): Long {
        require(hourOfDay in 0..23)
        require(minute in 0..59)

        val now = Instant.ofEpochMilli(nowEpochMillis).atZone(zone)
        var next = LocalDateTime.of(now.toLocalDate(), java.time.LocalTime.of(hourOfDay, minute))
        if (!next.isAfter(now.toLocalDateTime())) next = next.plusDays(1)
        return next.atZone(zone).toInstant().toEpochMilli()
    }

    fun snoozeTrigger(nowEpochMillis: Long, snoozeMillis: Long = 60 * 60 * 1000L): Long =
        nowEpochMillis + snoozeMillis
}
