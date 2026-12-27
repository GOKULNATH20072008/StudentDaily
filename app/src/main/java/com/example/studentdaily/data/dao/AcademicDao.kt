package com.example.studentdaily.data.dao

import androidx.room.*
import com.example.studentdaily.data.model.CourseGradeEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AcademicDao {
    @Insert
    suspend fun insert(courseGrade: CourseGradeEntity): Long

    @Update
    suspend fun update(courseGrade: CourseGradeEntity)

    @Delete
    suspend fun delete(courseGrade: CourseGradeEntity)

    @Query("SELECT * FROM course_grades ORDER BY semester ASC, courseCode ASC")
    fun getAllCourseGrades(): Flow<List<CourseGradeEntity>>

    @Query("SELECT * FROM course_grades WHERE semester = :semester ORDER BY courseCode ASC")
    fun getCourseGradesForSemester(semester: Int): Flow<List<CourseGradeEntity>>

    @Query("DELETE FROM course_grades")
    suspend fun deleteAll()
}
