package com.example.studentdaily.ui.viewmodel

import android.app.Application
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import com.example.studentdaily.data.AppDatabase

class ViewModelFactory(
    private val database: AppDatabase,
    private val application: Application
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        return when {
            modelClass.isAssignableFrom(AttendanceViewModel::class.java) -> {
                AttendanceViewModel(database.classDao(), database.attendanceDao(), database.settingsDao(), application) as T
            }
            modelClass.isAssignableFrom(MessViewModel::class.java) -> {
                MessViewModel(database.menuDao(), application) as T
            }
            modelClass.isAssignableFrom(ExpenseViewModel::class.java) -> {
                ExpenseViewModel(database.expenseDao(), database.settingsDao(), database.expenseAlertDao(), application) as T
            }
            modelClass.isAssignableFrom(BackupViewModel::class.java) -> {
                BackupViewModel(database, application) as T
            }
            modelClass.isAssignableFrom(SettingsViewModel::class.java) -> {
                SettingsViewModel(database, database.settingsDao(), database.classDao(), application) as T
            }
            modelClass.isAssignableFrom(AcademicViewModel::class.java) -> {
                val prefs = application.getSharedPreferences("student_daily_prefs", android.content.Context.MODE_PRIVATE)
                AcademicViewModel(database.academicDao(), prefs) as T
            }
            modelClass.isAssignableFrom(PlannerViewModel::class.java) -> {
                PlannerViewModel(database.taskDao(), database.examDao(), application) as T
            }
            modelClass.isAssignableFrom(FinanceViewModel::class.java) -> {
                FinanceViewModel(
                    database.accountDao(),
                    database.transactionDao(),
                    database.categoryBudgetDao(),
                    database.recurringTransactionDao(),
                    database.personDao(),
                    database.personEntryDao(),
                    database.savingsGoalDao()
                ) as T
            }
            else -> throw IllegalArgumentException("Unknown ViewModel class: ${modelClass.name}")
        }
    }
}
