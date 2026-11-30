package com.subman.app.data

import java.time.LocalDate
import java.time.ZoneId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ReminderScheduleTest {
    private val zone = ZoneId.of("UTC")

    @Test
    fun schedulesReminderAtConfiguredLeadTimeAndTime() {
        val dueDate = LocalDate.of(2026, 12, 2)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()
        val expected = LocalDate.of(2026, 11, 29)
            .atTime(9, 30)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        assertEquals(
            expected,
            ReminderSchedule.initialTrigger(
                dueDateEpochMillis = dueDate,
                daysBefore = 3,
                hourOfDay = 9,
                minute = 30,
                nowEpochMillis = expected - 60_000,
                repeatDaily = false,
                zone = zone,
            ),
        )
    }

    @Test
    fun missedOneShotIsDroppedAndRepeatingRuleMovesToNextDailyTime() {
        val now = LocalDate.of(2026, 11, 30)
            .atTime(10, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()
        val dueDate = LocalDate.of(2026, 12, 2)
            .atStartOfDay(zone)
            .toInstant()
            .toEpochMilli()
        val nextMorning = LocalDate.of(2026, 12, 1)
            .atTime(9, 0)
            .atZone(zone)
            .toInstant()
            .toEpochMilli()

        assertNull(
            ReminderSchedule.initialTrigger(
                dueDateEpochMillis = dueDate,
                daysBefore = 3,
                hourOfDay = 9,
                minute = 0,
                nowEpochMillis = now,
                repeatDaily = false,
                zone = zone,
            ),
        )
        assertEquals(
            nextMorning,
            ReminderSchedule.initialTrigger(
                dueDateEpochMillis = dueDate,
                daysBefore = 3,
                hourOfDay = 9,
                minute = 0,
                nowEpochMillis = now,
                repeatDaily = true,
                zone = zone,
            ),
        )
    }

    @Test
    fun snoozeUsesOneHourDelay() {
        val now = 1_000_000L
        assertEquals(now + 60 * 60 * 1000L, ReminderSchedule.snoozeTrigger(now))
    }
}
