package com.example.studentdaily

import com.example.studentdaily.data.model.CourseGradeEntity
import com.example.studentdaily.data.model.ExamEntity
import com.example.studentdaily.data.model.ExpenseCategoryEntity
import com.example.studentdaily.data.model.ExportData
import com.example.studentdaily.data.model.TaskEntity
import com.example.studentdaily.data.model.TaskPriority
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class ExportDataCompatibilityTest {

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    @Test
    fun legacyV1Backup_decodesWithEmptyPhase2Lists() {
        val v1Json = """
            {
                "schemaVersion": 1,
                "classes": [],
                "attendance": [],
                "menu": [],
                "expenses": []
            }
        """.trimIndent()

        val decoded = json.decodeFromString<ExportData>(v1Json)
        assertEquals(1, decoded.schemaVersion)
        assertTrue(decoded.tasks.isEmpty())
        assertTrue(decoded.exams.isEmpty())
        assertTrue(decoded.courseGrades.isEmpty())
        assertTrue(decoded.expenseCategories.isEmpty())
    }

    @Test
    fun legacyTaskAndExamWithoutReminderFields_decodeWithRemindersEnabled() {
        val jsonV3 = """
            {
                "schemaVersion": 3,
                "classes": [], "attendance": [], "menu": [], "expenses": [],
                "tasks": [{"id": 1, "title": "Essay", "dueDate": "2026-12-31"}],
                "exams": [{"id": 2, "subjectName": "Math", "examDate": "2027-01-05"}]
            }
        """.trimIndent()

        val decoded = json.decodeFromString<ExportData>(jsonV3)
        assertTrue(decoded.tasks.single().reminderEnabled)
        assertTrue(decoded.exams.single().reminderEnabled)
    }

    @Test
    fun v2Backup_roundTripsAllPhase2Entities() {
        val data = ExportData(
            schemaVersion = 2,
            classes = emptyList(),
            attendance = emptyList(),
            menu = emptyList(),
            expenses = emptyList(),
            tasks = listOf(TaskEntity(id = 1, title = "Lab Report", dueDate = "2026-12-30", priority = TaskPriority.HIGH)),
            exams = listOf(ExamEntity(id = 2, subjectName = "Algorithms", examDate = "2027-01-10")),
            courseGrades = listOf(CourseGradeEntity(id = 3, semester = 1, courseCode = "CS101", courseName = "Intro", credits = 4.0, gradePoint = 9.0, gradeLetter = "A+")),
            expenseCategories = listOf(ExpenseCategoryEntity(id = 4, name = "Books", isCustom = true))
        )

        val encoded = json.encodeToString(data)
        val decoded = json.decodeFromString<ExportData>(encoded)

        assertEquals(2, decoded.schemaVersion)
        assertEquals(1, decoded.tasks.size)
        assertEquals("Lab Report", decoded.tasks.first().title)
        assertEquals("Algorithms", decoded.exams.first().subjectName)
        assertEquals("CS101", decoded.courseGrades.first().courseCode)
        assertEquals("Books", decoded.expenseCategories.first().name)
    }

    @Test
    fun sanitizedV6UpgradeFixture_decodesWithExpectedRecordCounts() {
        val fixture = File("../fixtures/v2.0/sanitized_backup_v6.json")
        assertTrue("sanitized v6 fixture must exist", fixture.exists())

        val decoded = json.decodeFromString<ExportData>(fixture.readText())
        assertEquals(6, decoded.schemaVersion)
        assertEquals(3, decoded.classes.size)
        assertEquals(4, decoded.attendance.size)
        assertEquals(3, decoded.expenses.size)
        assertEquals(4, decoded.transactions.size)
        assertEquals(3, decoded.accounts.size)
        assertTrue(decoded.settings?.classRemindersEnabled == true)
    }
}
