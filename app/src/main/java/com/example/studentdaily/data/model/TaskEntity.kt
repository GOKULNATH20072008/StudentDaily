package com.example.studentdaily.data.model

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

enum class TaskPriority {
    LOW, MEDIUM, HIGH
}

@Serializable
@Entity(tableName = "tasks")
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val classId: Long? = null,
    val dueDate: String, // "yyyy-MM-dd"
    val dueTime: String? = null, // "HH:mm"
    val priority: TaskPriority = TaskPriority.MEDIUM,
    val isCompleted: Boolean = false,
    val notes: String? = null,
    @ColumnInfo(defaultValue = "1") val reminderEnabled: Boolean = true
)
