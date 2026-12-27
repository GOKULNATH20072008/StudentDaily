package com.example.studentdaily

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.ZoneId

class PlannerReminderScheduleTest {
    @Test
    fun schedulesOneDayAndOneHourBeforeDueTime() {
        val zone = ZoneId.of("UTC")
        val now = LocalDateTime.parse("2026-12-26T08:00:00").atZone(zone).toInstant().toEpochMilli()

        val triggers = calculatePlannerReminderTriggers("TASK", "2026-12-27", "09:00", now, zone)

        assertEquals(listOf("TASK_24H", "TASK_1H"), triggers.map { it.type })
        assertEquals(
            listOf("2026-12-26T09:00:00Z", "2026-12-27T08:00:00Z"),
            triggers.map { java.time.Instant.ofEpochMilli(it.triggerAtMillis).toString() }
        )
    }

    @Test
    fun skipsReminderWindowsThatHaveAlreadyPassed() {
        val zone = ZoneId.of("UTC")
        val now = LocalDateTime.parse("2026-12-27T08:30:00").atZone(zone).toInstant().toEpochMilli()

        val triggers = calculatePlannerReminderTriggers("EXAM", "2026-12-27", "09:00", now, zone)

        assertEquals(emptyList<PlannerReminderTrigger>(), triggers)
    }
}
