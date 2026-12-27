package com.example.studentdaily

import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime
import java.time.LocalTime

class MealReminderScheduleTest {
    @Test
    fun schedulesTodayWhenReminderTimeIsStillAhead() {
        val now = LocalDateTime.parse("2026-12-26T07:30:00")
        assertEquals(
            LocalDateTime.parse("2026-12-26T08:00:00"),
            nextMealReminderDateTime(now, LocalTime.parse("08:00"))
        )
    }

    @Test
    fun schedulesNextDayWhenReminderTimeHasPassedOrIsNow() {
        val now = LocalDateTime.parse("2026-12-26T08:00:00")
        assertEquals(
            LocalDateTime.parse("2026-12-27T08:00:00"),
            nextMealReminderDateTime(now, LocalTime.parse("08:00"))
        )
    }
}
