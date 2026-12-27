package com.example.studentdaily.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
@Entity(tableName = "exams")
data class ExamEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subjectName: String,
    val examDate: String, // "yyyy-MM-dd"
    val examTime: String? = null, // "HH:mm"
    val location: String? = null,
    val totalMarks: Double? = null,
    val notes: String? = null,
    @ColumnInfo(defaultValue = "1") val reminderEnabled: Boolean = true
)
