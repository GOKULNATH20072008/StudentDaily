package com.example.studentdaily.data

import com.example.studentdaily.data.model.AccountEntity
import com.example.studentdaily.data.model.AccountType
import com.example.studentdaily.data.model.AttendanceEntity
import com.example.studentdaily.data.model.ClassEntity
import com.example.studentdaily.data.model.DayOfWeek
import com.example.studentdaily.data.model.ExportData
import com.example.studentdaily.data.model.MealType
import com.example.studentdaily.data.model.MenuEntity
import com.example.studentdaily.data.model.NotificationSettingsEntity
import com.example.studentdaily.data.model.PersonEntity
import com.example.studentdaily.data.model.PersonEntryEntity
import com.example.studentdaily.data.model.RecurringTransactionEntity
import com.example.studentdaily.data.model.TransactionEntity
import com.example.studentdaily.data.model.TxType
import com.example.studentdaily.ui.NavRoutes
import java.util.Locale

enum class UnmatchedRowKind(val label: String) {
    LEGACY_EXPENSE("Old expense"),
    ATTENDANCE("Attendance"),
    TRANSACTION("Transaction"),
    RECURRING_TRANSACTION("Recurring rule"),
    PERSON_ENTRY("Person entry")
}

data class UnmatchedLegacyRow(
    val key: String,
    val kind: UnmatchedRowKind,
    val title: String,
    val detail: String,
    val reason: String
)

data class PreparedBackupImport(
    val data: ExportData,
    val unmatchedRows: List<UnmatchedLegacyRow>,
    val settings: NotificationSettingsEntity
)

internal object BackupImportPlanner {
    private val backupJson = kotlinx.serialization.json.Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    fun decode(jsonString: String): ExportData = backupJson.decodeFromString<ExportData>(jsonString)

    fun prepare(decoded: ExportData, selectedKeys: Set<String> = emptySet()): PreparedBackupImport {
        val classes = decoded.classes.toMutableList()
        val accounts = decoded.accounts.toMutableList()
        val persons = decoded.persons.toMutableList()
        val classIds = classes.map { it.id }.toMutableSet()
        val accountIds = accounts.map { it.id }.toMutableSet()
        val personIds = persons.map { it.id }.toMutableSet()

        val unmatchedRows = mutableListOf<UnmatchedLegacyRow>()
        val validAttendance = mutableListOf<AttendanceEntity>()
        val validTransactions = mutableListOf<TransactionEntity>()
        val validRecurring = mutableListOf<RecurringTransactionEntity>()
        val validPersonEntries = mutableListOf<PersonEntryEntity>()

        decoded.expenses.forEachIndexed { index, expense ->
            if (decoded.accounts.isNotEmpty() || !expense.amount.isFinite() || expense.amount <= 0.0) return@forEachIndexed
            val key = "legacy-expense:$index"
            unmatchedRows.add(
                UnmatchedLegacyRow(
                    key = key,
                    kind = UnmatchedRowKind.LEGACY_EXPENSE,
                    title = "${expense.category} ${formatRupees(expense.amount)}",
                    detail = listOfNotNull(expense.date, expense.note?.takeIf { it.isNotBlank() }).joinToString(" · "),
                    reason = "Old backup expense has no account; importing adds it to Cash"
                )
            )
            if (key in selectedKeys) {
                val cashId = ensureCashAccount(accounts, accountIds)
                validTransactions.add(
                    TransactionEntity(
                        type = TxType.EXPENSE,
                        amountPaise = Money.fromRupees(expense.amount).paise,
                        accountId = cashId,
                        category = expense.category,
                        date = expense.date,
                        note = expense.note
                    )
                )
            }
        }

        decoded.attendance.forEachIndexed { index, attendance ->
            if (attendance.classId in classIds) {
                validAttendance.add(attendance)
                return@forEachIndexed
            }
            val key = "attendance:$index"
            unmatchedRows.add(
                UnmatchedLegacyRow(
                    key = key,
                    kind = UnmatchedRowKind.ATTENDANCE,
                    title = "Attendance ${attendance.date} (${attendance.status.name.lowercase(Locale.ROOT)})",
                    detail = "Class #${attendance.classId}",
                    reason = "Class #${attendance.classId} is missing from this backup"
                )
            )
            if (key in selectedKeys) {
                val placeholderId = ensurePlaceholderClass(attendance.classId, classes, classIds)
                validAttendance.add(attendance.copy(classId = placeholderId))
            }
        }

        decoded.transactions.forEachIndexed { index, transaction ->
            if (transaction.amountPaise <= 0L) return@forEachIndexed
            val missingAccount = transaction.accountId !in accountIds
            val missingDestination = transaction.type == TxType.TRANSFER &&
                (transaction.toAccountId == null || transaction.toAccountId !in accountIds)
            if (!missingAccount && !missingDestination) {
                validTransactions.add(transaction)
                return@forEachIndexed
            }
            val key = "transaction:$index"
            val reason = when {
                missingAccount && missingDestination -> "Accounts #${transaction.accountId} and #${transaction.toAccountId} are missing from this backup"
                missingAccount -> "Account #${transaction.accountId} is missing from this backup"
                else -> "Transfer destination account is missing from this backup"
            }
            unmatchedRows.add(
                UnmatchedLegacyRow(
                    key = key,
                    kind = UnmatchedRowKind.TRANSACTION,
                    title = "${transaction.type.label} ${formatPaise(transaction.amountPaise)} · ${transaction.category}",
                    detail = listOfNotNull(transaction.date, transaction.note?.takeIf { it.isNotBlank() }).joinToString(" · "),
                    reason = reason
                )
            )
            if (key in selectedKeys) {
                val accountId = ensurePlaceholderAccount(transaction.accountId, accounts, accountIds)
                val toAccountId = if (transaction.type == TxType.TRANSFER) {
                    ensurePlaceholderAccount(transaction.toAccountId ?: transaction.accountId, accounts, accountIds)
                } else transaction.toAccountId
                validTransactions.add(transaction.copy(accountId = accountId, toAccountId = toAccountId))
            }
        }

        decoded.recurringTransactions.forEachIndexed { index, rule ->
            if (rule.amountPaise <= 0L) return@forEachIndexed
            val missingAccount = rule.accountId !in accountIds
            val missingDestination = rule.type == TxType.TRANSFER &&
                (rule.toAccountId == null || rule.toAccountId !in accountIds)
            if (!missingAccount && !missingDestination) {
                validRecurring.add(rule)
                return@forEachIndexed
            }
            val key = "recurring:$index"
            val reason = when {
                missingAccount && missingDestination -> "Accounts #${rule.accountId} and #${rule.toAccountId} are missing from this backup"
                missingAccount -> "Account #${rule.accountId} is missing from this backup"
                else -> "Transfer destination account is missing from this backup"
            }
            unmatchedRows.add(
                UnmatchedLegacyRow(
                    key = key,
                    kind = UnmatchedRowKind.RECURRING_TRANSACTION,
                    title = "${rule.type.label} ${formatPaise(rule.amountPaise)} · ${rule.category}",
                    detail = "Next due ${rule.nextDueDate} · ${rule.frequency.label}",
                    reason = reason
                )
            )
            if (key in selectedKeys) {
                val accountId = ensurePlaceholderAccount(rule.accountId, accounts, accountIds)
                val toAccountId = if (rule.type == TxType.TRANSFER) {
                    ensurePlaceholderAccount(rule.toAccountId ?: rule.accountId, accounts, accountIds)
                } else rule.toAccountId
                validRecurring.add(rule.copy(accountId = accountId, toAccountId = toAccountId))
            }
        }

        decoded.personEntries.forEachIndexed { index, entry ->
            if (entry.amountPaise <= 0L) return@forEachIndexed
            if (entry.personId in personIds) {
                validPersonEntries.add(entry)
                return@forEachIndexed
            }
            val key = "person-entry:$index"
            unmatchedRows.add(
                UnmatchedLegacyRow(
                    key = key,
                    kind = UnmatchedRowKind.PERSON_ENTRY,
                    title = "${entry.direction.label} ${formatPaise(entry.amountPaise)}",
                    detail = listOfNotNull(entry.date, entry.note?.takeIf { it.isNotBlank() }).joinToString(" · "),
                    reason = "Person #${entry.personId} is missing from this backup"
                )
            )
            if (key in selectedKeys) {
                val placeholderId = ensurePlaceholderPerson(entry.personId, persons, personIds)
                validPersonEntries.add(entry.copy(personId = placeholderId))
            }
        }

        val deduplicatedAttendance = validAttendance.distinctBy { it.classId to it.date }
        val seenMenuKeys = mutableSetOf<Triple<DayOfWeek, MealType, String>>()
        val deduplicatedMenu = mutableListOf<MenuEntity>()
        decoded.menu.forEach { item ->
            val trimmed = item.itemsText.trim()
            if (trimmed.isNotBlank()) {
                val key = Triple(item.dayOfWeek, item.mealType, trimmed.lowercase(Locale.ROOT))
                if (seenMenuKeys.add(key)) {
                    deduplicatedMenu.add(item.copy(itemsText = trimmed))
                }
            }
        }
        val seenCategoryNames = mutableSetOf<String>()
        val deduplicatedCategories = decoded.expenseCategories.mapNotNull { cat ->
            val trimmed = cat.name.trim()
            if (trimmed.isNotBlank() && seenCategoryNames.add(trimmed.lowercase(Locale.ROOT))) {
                cat.copy(name = trimmed)
            } else null
        }
        val sanitizedSettings = (decoded.settings ?: NotificationSettingsEntity()).let { s ->
            if (s.startDestination in NavRoutes.validStartDestinations) s
            else s.copy(startDestination = NavRoutes.Home.route)
        }

        val prepared = ExportData(
            schemaVersion = decoded.schemaVersion,
            classes = classes,
            attendance = deduplicatedAttendance,
            menu = deduplicatedMenu,
            expenses = decoded.expenses.filter { it.amount.isFinite() && it.amount > 0.0 },
            settings = sanitizedSettings,
            expenseAlertStates = decoded.expenseAlertStates,
            tasks = decoded.tasks.filter { it.title.isNotBlank() },
            exams = decoded.exams.filter { it.subjectName.isNotBlank() },
            courseGrades = decoded.courseGrades.filter { it.credits.isFinite() && it.credits >= 0.0 },
            expenseCategories = deduplicatedCategories,
            accounts = accounts,
            transactions = validTransactions,
            categoryBudgets = decoded.categoryBudgets.filter { it.category.isNotBlank() && it.limitPaise > 0L },
            recurringTransactions = validRecurring,
            persons = persons,
            personEntries = validPersonEntries,
            savingsGoals = decoded.savingsGoals.filter { it.name.isNotBlank() && it.targetPaise > 0L }
        )

        return PreparedBackupImport(prepared, unmatchedRows, sanitizedSettings)
    }

    private fun ensureCashAccount(accounts: MutableList<AccountEntity>, accountIds: MutableSet<Long>): Long {
        if (1L in accountIds) return 1L
        accounts.add(AccountEntity(id = 1L, name = "Cash", type = AccountType.CASH, openingBalancePaise = 0L))
        accountIds.add(1L)
        return 1L
    }

    private fun nextId(existing: Set<Long>): Long = (existing.maxOrNull() ?: 0L) + 1L

    private fun resolveId(requested: Long, existing: MutableSet<Long>): Long {
        val candidate = if (requested > 0L && requested !in existing) requested else nextId(existing)
        existing.add(candidate)
        return candidate
    }

    private fun ensurePlaceholderClass(
        missingId: Long,
        classes: MutableList<ClassEntity>,
        classIds: MutableSet<Long>
    ): Long {
        val id = resolveId(missingId, classIds)
        classes.add(
            ClassEntity(
                id = id,
                subjectName = "Imported Class #$missingId",
                dayOfWeek = DayOfWeek.MON,
                startTime = "08:00",
                endTime = "09:00"
            )
        )
        return id
    }

    private fun ensurePlaceholderAccount(
        missingId: Long,
        accounts: MutableList<AccountEntity>,
        accountIds: MutableSet<Long>
    ): Long {
        if (missingId in accountIds) return missingId
        val id = resolveId(missingId, accountIds)
        accounts.add(
            AccountEntity(
                id = id,
                name = "Imported Account #$missingId",
                type = AccountType.CASH,
                openingBalancePaise = 0L
            )
        )
        return id
    }

    private fun ensurePlaceholderPerson(
        missingId: Long,
        persons: MutableList<PersonEntity>,
        personIds: MutableSet<Long>
    ): Long {
        val id = resolveId(missingId, personIds)
        persons.add(PersonEntity(id = id, name = "Imported Person #$missingId"))
        return id
    }

    private fun formatRupees(amount: Double): String =
        String.format(Locale.ROOT, "₹%.2f", amount)

    private fun formatPaise(paise: Long): String =
        String.format(Locale.ROOT, "₹%.2f", paise / 100.0)
}
