package com.example.studentdaily.data.model

import kotlinx.serialization.Serializable

@Serializable
data class ExportData(
    val schemaVersion: Int = 6,
    val classes: List<ClassEntity>,
    val attendance: List<AttendanceEntity>,
    val menu: List<MenuEntity>,
    val expenses: List<ExpenseEntity>,
    val settings: NotificationSettingsEntity? = null,
    val expenseAlertStates: List<ExpenseAlertStateEntity> = emptyList(),
    val tasks: List<TaskEntity> = emptyList(),
    val exams: List<ExamEntity> = emptyList(),
    val courseGrades: List<CourseGradeEntity> = emptyList(),
    val expenseCategories: List<ExpenseCategoryEntity> = emptyList(),
    val accounts: List<AccountEntity> = emptyList(),
    val transactions: List<TransactionEntity> = emptyList(),
    val categoryBudgets: List<CategoryBudgetEntity> = emptyList(),
    val recurringTransactions: List<RecurringTransactionEntity> = emptyList(),
    val persons: List<PersonEntity> = emptyList(),
    val personEntries: List<PersonEntryEntity> = emptyList(),
    val savingsGoals: List<SavingsGoalEntity> = emptyList()
)
