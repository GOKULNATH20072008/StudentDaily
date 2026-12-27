package com.example.studentdaily

import com.example.studentdaily.data.calculateMonthlyAttendance
import com.example.studentdaily.data.model.AttendanceEntity
import com.example.studentdaily.data.model.AttendanceStatus
import org.junit.Assert.assertEquals
import org.junit.Test

class AttendanceAnalyticsTest {
    @Test
    fun monthlySummaryGroupsRecordsAndReturnsNewestMonthsFirst() {
        val history = listOf(
            AttendanceEntity(classId = 1, date = "2026-10-02", status = AttendanceStatus.PRESENT),
            AttendanceEntity(classId = 1, date = "2026-10-09", status = AttendanceStatus.ABSENT),
            AttendanceEntity(classId = 1, date = "2026-11-03", status = AttendanceStatus.PRESENT),
            AttendanceEntity(classId = 1, date = "invalid", status = AttendanceStatus.ABSENT)
        )

        val result = calculateMonthlyAttendance(history)

        assertEquals(2, result.size)
        assertEquals("2026-11", result[0].month.toString())
        assertEquals(100f, result[0].percentage)
        assertEquals("2026-10", result[1].month.toString())
        assertEquals(50f, result[1].percentage)
    }

    @Test
    fun monthlySummaryHonorsRequestedLimit() {
        val history = (1..8).map { month ->
            AttendanceEntity(
                classId = 1,
                date = "2026-${month.toString().padStart(2, '0')}-01",
                status = AttendanceStatus.PRESENT
            )
        }

        assertEquals(3, calculateMonthlyAttendance(history, limit = 3).size)
    }
}
