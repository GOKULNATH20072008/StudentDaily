package com.example.studentdaily.data.dao

import androidx.room.*
import com.example.studentdaily.data.model.TaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TaskDao {
    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("SELECT * FROM tasks ORDER BY isCompleted ASC, dueDate ASC")
    fun getAllTasks(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE id = :id LIMIT 1")
    suspend fun getTaskById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE isCompleted = 0 AND dueDate >= :todayDate ORDER BY dueDate ASC")
    fun getUpcomingTasks(todayDate: String): Flow<List<TaskEntity>>

    @Query("UPDATE tasks SET isCompleted = :completed WHERE id = :taskId")
    suspend fun updateCompletionStatus(taskId: Long, completed: Boolean)

    @Query("DELETE FROM tasks")
    suspend fun deleteAll()
}
