package com.example.studentdaily

import java.time.LocalDateTime
import java.time.LocalTime

internal fun nextMealReminderDateTime(now: LocalDateTime, reminderTime: LocalTime): LocalDateTime {
    val todayAtReminder = now.toLocalDate().atTime(reminderTime)
    return if (todayAtReminder.isAfter(now)) todayAtReminder else todayAtReminder.plusDays(1)
}
