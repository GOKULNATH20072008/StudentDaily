package com.example.studentdaily.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.room.withTransaction
import com.example.studentdaily.ClassReminderManager
import com.example.studentdaily.data.AppDatabase
import com.example.studentdaily.data.model.ExportData
import com.example.studentdaily.data.model.MenuEntity
import com.example.studentdaily.data.model.NotificationSettingsEntity
import com.example.studentdaily.ui.NavRoutes
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.util.Locale

class BackupViewModel(
    private val database: AppDatabase,
    private val context: Context
) : ViewModel() {

    private val reminderManager = ClassReminderManager(context)
    private val plannerReminderManager = com.example.studentdaily.PlannerReminderManager(context)
    private val json = Json {
        ignoreUnknownKeys = true
        prettyPrint = true
        encodeDefaults = true
    }

    suspend fun prepareExportJson(): String = withContext(Dispatchers.IO) {
        val classes = database.classDao().getAllClasses().first()
        val attendance = database.attendanceDao().getAllAttendance().first()
        val menu = database.menuDao().getAllMenu().first()
        val expenses = database.expenseDao().getAllExpenses().first()
        val settings = database.settingsDao().getSettingsSync()
        val alertStates = database.expenseAlertDao().getAllAlertStates()
        val tasks = database.taskDao().getAllTasks().first()
        val exams = database.examDao().getAllExams().first()
        val courseGrades = database.academicDao().getAllCourseGrades().first()
        val expenseCategories = database.expenseCategoryDao().getAllCategories().first()
        val accounts = database.accountDao().getAllAccounts().first()
        val transactions = database.transactionDao().getAllTransactions().first()
        val categoryBudgets = database.categoryBudgetDao().getAllBudgets().first()
        val recurringTransactions = database.recurringTransactionDao().getAllRules().first()
        val persons = database.personDao().getActivePersons().first()
        val personEntries = database.personEntryDao().getAllEntries().first()
        val savingsGoals = database.savingsGoalDao().getActiveGoals().first()

        val exportData = ExportData(
            schemaVersion = 6,
            classes = classes,
            attendance = attendance,
            menu = menu,
            expenses = expenses,
            settings = settings,
            expenseAlertStates = alertStates,
            tasks = tasks,
            exams = exams,
            courseGrades = courseGrades,
            expenseCategories = expenseCategories,
            accounts = accounts,
            transactions = transactions,
            categoryBudgets = categoryBudgets,
            recurringTransactions = recurringTransactions,
            persons = persons,
            personEntries = personEntries,
            savingsGoals = savingsGoals
        )

        json.encodeToString(exportData)
    }

    suspend fun importBackupJson(jsonString: String): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val backupData = json.decodeFromString<ExportData>(jsonString)
            if (backupData.schemaVersion < 1 || backupData.schemaVersion > 6) {
                return@withContext Result.failure(
                    IllegalArgumentException("Unsupported backup schema version: ${backupData.schemaVersion}")
                )
            }

            // Validate foreign key references before touching the database
            val classIds = backupData.classes.map { it.id }.toSet()
            val validAttendance = backupData.attendance
                .filter { it.classId in classIds }
                .distinctBy { it.classId to it.date }

            // Deduplicate mess menu dishes (case-insensitive trimmed)
            val seenMenuKeys = mutableSetOf<Triple<com.example.studentdaily.data.model.DayOfWeek, com.example.studentdaily.data.model.MealType, String>>()
            val deduplicatedMenu = mutableListOf<MenuEntity>()
            backupData.menu.forEach { item ->
                val trimmed = item.itemsText.trim()
                if (trimmed.isNotBlank()) {
                    val key = Triple(item.dayOfWeek, item.mealType, trimmed.lowercase(Locale.ROOT))
                    if (seenMenuKeys.add(key)) {
                        deduplicatedMenu.add(item.copy(itemsText = trimmed))
                    }
                }
            }

            // Deduplicate custom expense categories (case-insensitive trimmed)
            val seenCategoryNames = mutableSetOf<String>()
            val deduplicatedCategories = backupData.expenseCategories.mapNotNull { cat ->
                val trimmed = cat.name.trim()
                if (trimmed.isNotBlank() && seenCategoryNames.add(trimmed.lowercase(Locale.ROOT))) {
                    cat.copy(name = trimmed)
                } else null
            }

            // Sanitize settings startDestination
            val sanitizedSettings = (backupData.settings ?: NotificationSettingsEntity()).let { s ->
                if (s.startDestination in NavRoutes.validStartDestinations) s
                else s.copy(startDestination = NavRoutes.Home.route)
            }

            val accountIds = backupData.accounts.map { it.id }
            if (accountIds.any { it <= 0L } || accountIds.toSet().size != accountIds.size) {
                return@withContext Result.failure(
                    IllegalArgumentException("Backup contains duplicate or invalid account IDs.")
                )
            }
            val validAccountIds = accountIds.toSet()
            if (backupData.accounts.isEmpty() && backupData.transactions.isNotEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Backup transactions are missing their account definitions.")
                )
            }
            val invalidTransactions = backupData.transactions.filter { tx ->
                tx.amountPaise <= 0L ||
                    tx.accountId !in validAccountIds ||
                    (tx.type == com.example.studentdaily.data.model.TxType.TRANSFER &&
                        (tx.toAccountId == null ||
                            tx.toAccountId !in validAccountIds ||
                            tx.toAccountId == tx.accountId))
            }
            if (invalidTransactions.isNotEmpty()) {
                return@withContext Result.failure(
                    IllegalArgumentException("Backup contains invalid transaction amounts or account references.")
                )
            }

            // Capture existing classes before replacing data so we only cancel old alarms after commit
            val existingClasses = database.classDao().getAllClasses().first()
            val existingTasks = database.taskDao().getAllTasks().first()
            val existingExams = database.examDao().getAllExams().first()

            database.withTransaction {
                database.attendanceDao().deleteAll()
                database.classDao().deleteAll()
                database.menuDao().deleteAll()
                database.expenseDao().deleteAll()
                database.expenseAlertDao().clearAll()
                database.taskDao().deleteAll()
                database.examDao().deleteAll()
                database.academicDao().deleteAll()
                database.expenseCategoryDao().deleteAll()
                database.transactionDao().deleteAll()
                database.accountDao().deleteAll()
                database.categoryBudgetDao().deleteAll()
                database.recurringTransactionDao().deleteAll()
                database.personEntryDao().deleteAll()
                database.personDao().deleteAll()
                database.savingsGoalDao().deleteAll()

                backupData.classes.forEach { database.classDao().insert(it) }
                validAttendance.forEach { database.attendanceDao().insert(it) }
                if (deduplicatedMenu.isNotEmpty()) {
                    database.menuDao().upsertAll(deduplicatedMenu)
                }
                backupData.expenses.filter { it.amount.isFinite() && it.amount > 0.0 }
                    .forEach { database.expenseDao().insert(it) }
                backupData.expenseAlertStates.forEach { database.expenseAlertDao().insertAlertState(it) }
                backupData.tasks.filter { it.title.isNotBlank() }
                    .forEach { database.taskDao().insert(it) }
                backupData.exams.filter { it.subjectName.isNotBlank() }
                    .forEach { database.examDao().insert(it) }
                backupData.courseGrades.filter { it.credits.isFinite() && it.credits >= 0.0 }
                    .forEach { database.academicDao().insert(it) }
                deduplicatedCategories.forEach { database.expenseCategoryDao().insert(it) }
                backupData.categoryBudgets
                    .filter { it.category.isNotBlank() && it.limitPaise > 0L }
                    .forEach { database.categoryBudgetDao().insert(it) }
                backupData.recurringTransactions
                    .filter { it.amountPaise > 0L && it.accountId in validAccountIds }
                    .forEach { database.recurringTransactionDao().insert(it) }
                backupData.persons
                    .filter { it.name.isNotBlank() }
                    .forEach { database.personDao().insert(it) }
                val validPersonIds = backupData.persons.map { it.id }.toSet()
                backupData.personEntries
                    .filter { it.personId in validPersonIds && it.amountPaise > 0L }
                    .forEach { database.personEntryDao().insert(it) }
                backupData.savingsGoals
                    .filter { it.name.isNotBlank() && it.targetPaise > 0L }
                    .forEach { database.savingsGoalDao().insert(it) }

                if (backupData.accounts.isNotEmpty()) {
                    backupData.accounts.forEach { database.accountDao().insert(it) }
                    val validAccountIds = backupData.accounts.map { it.id }.toSet()
                    backupData.transactions
                        .filter { it.amountPaise > 0L && it.accountId in validAccountIds }
                        .forEach { database.transactionDao().insert(it) }
                } else {
                    database.accountDao().insert(
                        com.example.studentdaily.data.model.AccountEntity(
                            id = 1L,
                            name = "Cash",
                            type = com.example.studentdaily.data.model.AccountType.CASH,
                            openingBalancePaise = 0L
                        )
                    )
                    // Convert legacy expenses from v1/v2 backup into exact paise transactions
                    backupData.expenses
                        .filter { it.amount.isFinite() && it.amount > 0.0 }
                        .forEach { legacy ->
                            database.transactionDao().insert(
                                com.example.studentdaily.data.model.TransactionEntity(
                                    type = com.example.studentdaily.data.model.TxType.EXPENSE,
                                    amountPaise = com.example.studentdaily.data.Money.fromRupees(legacy.amount).paise,
                                    accountId = 1L,
                                    category = legacy.category,
                                    date = legacy.date,
                                    note = legacy.note
                                )
                            )
                        }
                }

                database.settingsDao().upsertSettings(sanitizedSettings)
            }

            // Replace scheduled reminders only after the imported records commit.
            existingClasses.forEach { reminderManager.cancelAllClassAlarms(it) }
            existingTasks.forEach { plannerReminderManager.cancelTask(it.id) }
            existingExams.forEach { plannerReminderManager.cancelExam(it.id) }
            database.taskDao().getAllTasks().first().forEach(plannerReminderManager::scheduleTask)
            database.examDao().getAllExams().first().forEach(plannerReminderManager::scheduleExam)
            val newClasses = database.classDao().getAllClasses().first()
            newClasses.forEach { reminderManager.scheduleClassAlarms(it, sanitizedSettings) }

            Result.success(Unit)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }
}
