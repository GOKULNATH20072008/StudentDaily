package com.example.studentdaily

import com.example.studentdaily.data.model.ClassEntity
import com.example.studentdaily.data.model.CourseGradeEntity
import com.example.studentdaily.data.model.DayOfWeek
import com.example.studentdaily.ui.viewmodel.LeaveCalculatorResult
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalTime
import kotlin.math.ceil
import kotlin.math.floor

class Phase2LogicTest {

    private fun calculateLeaveMargin(
        presentCount: Int,
        absentCount: Int,
        targetPercentage: Double = 75.0
    ): LeaveCalculatorResult {
        val total = presentCount + absentCount
        val currentPct = if (total == 0) 0f else (presentCount.toFloat() / total) * 100f
        val targetFraction = targetPercentage / 100.0
        if (total == 0) {
            return LeaveCalculatorResult(0f, targetPercentage, 0, 0, true)
        }
        return if (currentPct >= targetPercentage) {
            val maxBunk = floor((presentCount - (targetFraction * total)) / targetFraction).toInt()
            LeaveCalculatorResult(currentPct, targetPercentage, maxOf(0, maxBunk), 0, true)
        } else {
            val needed = ceil(((targetFraction * total) - presentCount) / (1.0 - targetFraction)).toInt()
            LeaveCalculatorResult(currentPct, targetPercentage, 0, maxOf(1, needed), false)
        }
    }

    private fun checkScheduleConflict(
        dayOfWeek: DayOfWeek,
        startTime: String,
        endTime: String,
        excludeId: Long = 0,
        classList: List<ClassEntity>
    ): ClassEntity? {
        val newStart = try { LocalTime.parse(startTime) } catch (_: Exception) { return null }
        val newEnd = try { LocalTime.parse(endTime) } catch (_: Exception) { return null }
        return classList.firstOrNull { existing ->
            if (existing.id == excludeId || existing.dayOfWeek != dayOfWeek) return@firstOrNull false
            val exStart = try { LocalTime.parse(existing.startTime) } catch (_: Exception) { return@firstOrNull false }
            val exEnd = try { LocalTime.parse(existing.endTime) } catch (_: Exception) { return@firstOrNull false }
            newStart.isBefore(exEnd) && newEnd.isAfter(exStart)
        }
    }

    private fun computeGpa(grades: List<CourseGradeEntity>): Double {
        if (grades.isEmpty()) return 0.0
        val totalCredits = grades.sumOf { it.credits }
        if (totalCredits == 0.0) return 0.0
        return grades.sumOf { it.credits * it.gradePoint } / totalCredits
    }

    @Test
    fun leaveCalculator_whenAboveTarget_returnsSafeAndBunkCount() {
        val result = calculateLeaveMargin(presentCount = 9, absentCount = 1, targetPercentage = 75.0)
        assertTrue(result.isSafe)
        assertEquals(2, result.classesCanBunk)
        assertEquals(0, result.classesToAttend)
    }

    @Test
    fun leaveCalculator_whenBelowTarget_returnsRequiredAttendance() {
        val result = calculateLeaveMargin(presentCount = 5, absentCount = 5, targetPercentage = 75.0)
        assertFalse(result.isSafe)
        assertEquals(0, result.classesCanBunk)
        assertEquals(10, result.classesToAttend)
    }

    @Test
    fun timetableConflict_detectsOverlapAndIgnoresAdjacent() {
        val existing = listOf(
            ClassEntity(id = 1, subjectName = "Math", dayOfWeek = DayOfWeek.MON, startTime = "09:00", endTime = "10:00"),
            ClassEntity(id = 2, subjectName = "Physics", dayOfWeek = DayOfWeek.TUE, startTime = "09:00", endTime = "10:00")
        )
        assertNotNull(checkScheduleConflict(DayOfWeek.MON, "09:30", "10:30", classList = existing))
        assertNull(checkScheduleConflict(DayOfWeek.MON, "10:00", "11:00", classList = existing))
        assertNull(checkScheduleConflict(DayOfWeek.MON, "09:30", "10:30", excludeId = 1, classList = existing))
        assertNull(checkScheduleConflict(DayOfWeek.WED, "09:00", "10:00", classList = existing))
    }

    @Test
    fun gpaCalculator_computesWeightedAverage() {
        val grades = listOf(
            CourseGradeEntity(semester = 1, courseCode = "CS101", courseName = "Intro", credits = 4.0, gradePoint = 9.0, gradeLetter = "A+"),
            CourseGradeEntity(semester = 1, courseCode = "MA101", courseName = "Calculus", credits = 2.0, gradePoint = 6.0, gradeLetter = "B")
        )
        assertEquals(8.0, computeGpa(grades), 0.001)
    }
}
