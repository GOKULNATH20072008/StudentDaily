package com.example.studentdaily.data

import com.example.studentdaily.data.model.AttendanceEntity
import com.example.studentdaily.data.model.AttendanceStatus
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeParseException

data class MonthlyAttendanceSummary(
    val month: YearMonth,
    val presentCount: Int,
    val absentCount: Int
) {
    val percentage: Float
        get() = if (presentCount + absentCount == 0) 0f else presentCount * 100f / (presentCount + absentCount)
}

data class AttendanceStreakSummary(
    val longestPresentStreak: Int,
    val longestAbsentStreak: Int,
    val currentPresentStreak: Int
)

fun calculateAttendanceStreak(history: List<AttendanceEntity>): AttendanceStreakSummary {
    val ordered = history
        .mapNotNull { record ->
            runCatching { LocalDate.parse(record.date) to record }.getOrNull()
        }
        .sortedBy { it.first }

    var longestPresent = 0
    var longestAbsent = 0
    var presentRun = 0
    var absentRun = 0
    var currentPresent = 0

    for ((_, record) in ordered) {
        if (record.status == AttendanceStatus.PRESENT) {
            presentRun++
            absentRun = 0
            longestPresent = maxOf(longestPresent, presentRun)
        } else {
            absentRun++
            presentRun = 0
            longestAbsent = maxOf(longestAbsent, absentRun)
        }
    }

    currentPresent = presentRun
    return AttendanceStreakSummary(longestPresent, longestAbsent, currentPresent)
}

fun calculateMonthlyAttendance(history: List<AttendanceEntity>, limit: Int = 6): List<MonthlyAttendanceSummary> {
    require(limit > 0)
    return history.mapNotNull { record ->
        val month = try {
            YearMonth.from(LocalDate.parse(record.date))
        } catch (_: DateTimeParseException) {
            null
        }
        month?.let { it to record }
    }
        .groupBy({ it.first }, { it.second })
        .map { (month, records) ->
            MonthlyAttendanceSummary(
                month = month,
                presentCount = records.count { it.status == AttendanceStatus.PRESENT },
                absentCount = records.count { it.status == AttendanceStatus.ABSENT }
            )
        }
        .sortedByDescending { it.month }
        .take(limit)
}
