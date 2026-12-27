package com.example.studentdaily

import com.example.studentdaily.data.calculateAttendanceStreak
import com.example.studentdaily.data.model.AttendanceEntity
import com.example.studentdaily.data.model.AttendanceStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class AttendanceStreakTest {
    @Test
    fun streakCalculator_handlesPresentAbsentAndZeroHistory() {
        val history = listOf(
            AttendanceEntity(classId = 1, date = "2026-12-21", status = AttendanceStatus.PRESENT),
            AttendanceEntity(classId = 1, date = "2026-12-22", status = AttendanceStatus.PRESENT),
            AttendanceEntity(classId = 1, date = "2026-12-23", status = AttendanceStatus.ABSENT),
            AttendanceEntity(classId = 1, date = "2026-12-24", status = AttendanceStatus.PRESENT),
            AttendanceEntity(classId = 1, date = "2026-12-25", status = AttendanceStatus.PRESENT),
            AttendanceEntity(classId = 1, date = "2026-12-26", status = AttendanceStatus.PRESENT)
        )

        val result = calculateAttendanceStreak(history)

        assertEquals(3, result.longestPresentStreak)
        assertEquals(1, result.longestAbsentStreak)
        assertEquals(3, result.currentPresentStreak)
        assertEquals(0, calculateAttendanceStreak(emptyList()).longestPresentStreak)
    }
}
