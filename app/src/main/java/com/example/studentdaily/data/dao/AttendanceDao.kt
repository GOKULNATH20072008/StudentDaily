package com.example.studentdaily.data.dao

import androidx.room.*
import com.example.studentdaily.data.model.AttendanceEntity
import com.example.studentdaily.data.model.AttendanceStatsEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface AttendanceDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(attendance: AttendanceEntity): Long

    @Update
    suspend fun update(attendance: AttendanceEntity)

    @Delete
    suspend fun delete(attendance: AttendanceEntity)

    @Query("SELECT * FROM attendance")
    fun getAllAttendance(): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE classId = :classId")
    fun getAttendanceForClass(classId: Long): Flow<List<AttendanceEntity>>

    @Query("SELECT * FROM attendance WHERE classId = :classId AND date = :date LIMIT 1")
    suspend fun getAttendanceForClassOnDate(classId: Long, date: String): AttendanceEntity?

    @Query("DELETE FROM attendance WHERE classId = :classId AND date = :date")
    suspend fun deleteAttendanceForClassOnDate(classId: Long, date: String)

    @Query("SELECT * FROM attendance WHERE date = :date")
    fun getAttendanceForDate(date: String): Flow<List<AttendanceEntity>>

    @Query("""
        SELECT 
            classId, 
            SUM(CASE WHEN status = 'PRESENT' THEN 1 ELSE 0 END) as presentCount,
            SUM(CASE WHEN status = 'ABSENT' THEN 1 ELSE 0 END) as absentCount
        FROM attendance
        GROUP BY classId
    """)
    fun getAllAttendanceStats(): Flow<List<AttendanceStatsEntity>>

    @Query("DELETE FROM attendance")
    suspend fun deleteAll()
}
