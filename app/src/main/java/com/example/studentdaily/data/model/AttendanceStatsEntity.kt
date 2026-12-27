package com.example.studentdaily.data.model

data class AttendanceStatsEntity(
    val classId: Long,
    val presentCount: Int,
    val absentCount: Int
)
