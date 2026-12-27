package com.example.studentdaily.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentdaily.data.AppClock
import com.example.studentdaily.data.dao.ExamDao
import com.example.studentdaily.data.dao.TaskDao
import com.example.studentdaily.data.model.ExamEntity
import com.example.studentdaily.data.model.TaskEntity
import com.example.studentdaily.data.model.TaskPriority
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlannerViewModel(
    private val taskDao: TaskDao,
    private val examDao: ExamDao,
    context: Context
) : ViewModel() {
    private val reminderManager = com.example.studentdaily.PlannerReminderManager(context)

    val allTasks: StateFlow<List<TaskEntity>> = taskDao.getAllTasks()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val upcomingTasks: StateFlow<List<TaskEntity>> = AppClock.currentDate
        .flatMapLatest { date -> taskDao.getUpcomingTasks(date.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allExams: StateFlow<List<ExamEntity>> = examDao.getAllExams()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(ExperimentalCoroutinesApi::class)
    val upcomingExams: StateFlow<List<ExamEntity>> = AppClock.currentDate
        .flatMapLatest { date -> examDao.getUpcomingExams(date.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun addTask(
        title: String,
        dueDate: String,
        dueTime: String? = null,
        priority: TaskPriority = TaskPriority.MEDIUM,
        classId: Long? = null,
        notes: String? = null,
        reminderEnabled: Boolean = true
    ) {
        viewModelScope.launch {
            val task = TaskEntity(
                title = title,
                dueDate = dueDate,
                dueTime = dueTime,
                priority = priority,
                classId = classId,
                notes = notes,
                reminderEnabled = reminderEnabled
            )
            val id = taskDao.insert(task)
            reminderManager.scheduleTask(task.copy(id = id))
        }
    }

    fun toggleTaskCompletion(task: TaskEntity) {
        viewModelScope.launch {
            val updatedTask = task.copy(isCompleted = !task.isCompleted)
            taskDao.update(updatedTask)
            if (updatedTask.isCompleted) reminderManager.cancelTask(updatedTask.id)
            else reminderManager.scheduleTask(updatedTask)
        }
    }

    fun deleteTask(task: TaskEntity) {
        viewModelScope.launch {
            taskDao.delete(task)
            reminderManager.cancelTask(task.id)
        }
    }

    fun addExam(
        subjectName: String,
        examDate: String,
        examTime: String? = null,
        location: String? = null,
        totalMarks: Double? = null,
        notes: String? = null,
        reminderEnabled: Boolean = true
    ) {
        viewModelScope.launch {
            val exam = ExamEntity(
                subjectName = subjectName,
                examDate = examDate,
                examTime = examTime,
                location = location,
                totalMarks = totalMarks,
                notes = notes,
                reminderEnabled = reminderEnabled
            )
            val id = examDao.insert(exam)
            reminderManager.scheduleExam(exam.copy(id = id))
        }
    }

    fun deleteExam(exam: ExamEntity) {
        viewModelScope.launch {
            examDao.delete(exam)
            reminderManager.cancelExam(exam.id)
        }
    }
}
