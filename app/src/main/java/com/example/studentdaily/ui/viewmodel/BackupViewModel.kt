package com.example.studentdaily.ui.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.room.withTransaction
import com.example.studentdaily.ClassReminderManager
import com.example.studentdaily.data.AppDatabase
import com.example.studentdaily.data.BackupImportPlanner
import com.example.studentdaily.data.UnmatchedLegacyRow
import com.example.studentdaily.data.model.ExportData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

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

    suspend fun inspectBackupJson(jsonString: String): Result<List<UnmatchedLegacyRow>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val decoded = BackupImportPlanner.decode(jsonString)
                requireBackupVersion(decoded.schemaVersion)
                BackupImportPlanner.prepare(decoded).unmatchedRows
            }
        }

    suspend fun importBackupJson(
        jsonString: String,
        selectedUnmatchedKeys: Set<String> = emptySet()
    ): Result<Unit> = withContext(Dispatchers.IO) {
        try {
            val decoded = BackupImportPlanner.decode(jsonString)
            requireBackupVersion(decoded.schemaVersion)
            val prepared = BackupImportPlanner.prepare(decoded, selectedUnmatchedKeys)
            val backupData = prepared.data
            val sanitizedSettings = prepared.settings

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
                backupData.attendance.forEach { database.attendanceDao().insert(it) }
                if (backupData.menu.isNotEmpty()) {
                    database.menuDao().upsertAll(backupData.menu)
                }
                backupData.expenses.forEach { database.expenseDao().insert(it) }
                backupData.expenseAlertStates.forEach { database.expenseAlertDao().insertAlertState(it) }
                backupData.tasks.forEach { database.taskDao().insert(it) }
                backupData.exams.forEach { database.examDao().insert(it) }
                backupData.courseGrades.forEach { database.academicDao().insert(it) }
                backupData.expenseCategories.forEach { database.expenseCategoryDao().insert(it) }
                backupData.categoryBudgets.forEach { database.categoryBudgetDao().insert(it) }
                backupData.recurringTransactions.forEach { database.recurringTransactionDao().insert(it) }
                backupData.persons.filter { it.name.isNotBlank() }
                    .forEach { database.personDao().insert(it) }
                backupData.personEntries.forEach { database.personEntryDao().insert(it) }
                backupData.savingsGoals.forEach { database.savingsGoalDao().insert(it) }

                if (backupData.accounts.isNotEmpty()) {
                    backupData.accounts.forEach { database.accountDao().insert(it) }
                    backupData.transactions.forEach { database.transactionDao().insert(it) }
                } else {
                    database.accountDao().insert(
                        com.example.studentdaily.data.model.AccountEntity(
                            id = 1L,
                            name = "Cash",
                            type = com.example.studentdaily.data.model.AccountType.CASH,
                            openingBalancePaise = 0L
                        )
                    )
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

    private fun requireBackupVersion(schemaVersion: Int) {
        if (schemaVersion < 1 || schemaVersion > 6) {
            throw IllegalArgumentException("Unsupported backup schema version: $schemaVersion")
        }
    }
}
