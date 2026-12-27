package com.example.studentdaily.data.dao

import androidx.room.*
import com.example.studentdaily.data.model.ExamEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ExamDao {
    @Insert
    suspend fun insert(exam: ExamEntity): Long

    @Update
    suspend fun update(exam: ExamEntity)

    @Delete
    suspend fun delete(exam: ExamEntity)

    @Query("SELECT * FROM exams ORDER BY examDate ASC")
    fun getAllExams(): Flow<List<ExamEntity>>

    @Query("SELECT * FROM exams WHERE id = :id LIMIT 1")
    suspend fun getExamById(id: Long): ExamEntity?

    @Query("SELECT * FROM exams WHERE examDate >= :todayDate ORDER BY examDate ASC")
    fun getUpcomingExams(todayDate: String): Flow<List<ExamEntity>>

    @Query("DELETE FROM exams")
    suspend fun deleteAll()
}
