package com.example.studentdaily.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "course_grades")
data class CourseGradeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val semester: Int,
    val courseCode: String,
    val courseName: String,
    val credits: Double,
    val gradePoint: Double, // e.g., 4.0, 3.5, 3.0, 2.0
    val gradeLetter: String, // "A+", "A", "B", etc.
    val internalMarks: Double? = null,
    val examMarks: Double? = null,
    val totalMarks: Double? = null
)
