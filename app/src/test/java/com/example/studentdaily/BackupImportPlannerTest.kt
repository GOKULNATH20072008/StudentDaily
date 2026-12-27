package com.example.studentdaily

import com.example.studentdaily.data.BackupImportPlanner
import com.example.studentdaily.data.UnmatchedRowKind
import com.example.studentdaily.data.model.AccountEntity
import com.example.studentdaily.data.model.AccountType
import com.example.studentdaily.data.model.AttendanceEntity
import com.example.studentdaily.data.model.AttendanceStatus
import com.example.studentdaily.data.model.ClassEntity
import com.example.studentdaily.data.model.DayOfWeek
import com.example.studentdaily.data.model.ExportData
import com.example.studentdaily.data.model.ExpenseEntity
import com.example.studentdaily.data.model.PersonDirection
import com.example.studentdaily.data.model.PersonEntity
import com.example.studentdaily.data.model.PersonEntryEntity
import com.example.studentdaily.data.model.RecurrenceFrequency
import com.example.studentdaily.data.model.RecurringTransactionEntity
import com.example.studentdaily.data.model.TransactionEntity
import com.example.studentdaily.data.model.TxType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BackupImportPlannerTest {

    @Test
    fun sanitizedV6Fixture_hasNoUnmatchedRows() {
        val fixture = File("../fixtures/v2.0/sanitized_backup_v6.json")
        val decoded = BackupImportPlanner.decode(fixture.readText())

        val inspection = BackupImportPlanner.prepare(decoded)
        assertTrue(inspection.unmatchedRows.isEmpty())
        assertEquals(3, inspection.data.classes.size)
        assertEquals(4, inspection.data.attendance.size)
        assertEquals(4, inspection.data.transactions.size)
        assertEquals(3, inspection.data.accounts.size)
    }

    @Test
    fun oldV1Backup_expensesRequireSelectionAndConvertToExactPaise() {
        val legacyJson = """
            {
                "schemaVersion": 1,
                "classes": [], "attendance": [], "menu": [],
                "expenses": [
                    {"id": 1, "amount": 120.50, "category": "Food", "date": "2026-01-01", "note": "Lunch"},
                    {"id": 2, "amount": 49.99, "category": "Books", "date": "2026-01-02", "note": "Notes"}
                ]
            }
        """.trimIndent()

        val decoded = BackupImportPlanner.decode(legacyJson)
        val inspection = BackupImportPlanner.prepare(decoded)
        assertEquals(2, inspection.unmatchedRows.size)
        assertTrue(inspection.unmatchedRows.all { it.kind == UnmatchedRowKind.LEGACY_EXPENSE })
        assertTrue(inspection.data.transactions.isEmpty())

        val selectedKey = inspection.unmatchedRows.first().key
        val imported = BackupImportPlanner.prepare(decoded, setOf(selectedKey))
        assertEquals(1, imported.data.transactions.size)
        val transaction = imported.data.transactions.single()
        assertEquals(12_050L, transaction.amountPaise)
        assertEquals(1L, transaction.accountId)
        assertEquals("Food", transaction.category)
        assertEquals("Lunch", transaction.note)
    }

    @Test
    fun v6Backup_onlySelectedUnmatchedRowsAreImportedWithPlaceholders() {
        val data = ExportData(
            schemaVersion = 6,
            classes = listOf(
                ClassEntity(id = 1L, subjectName = "Math", dayOfWeek = DayOfWeek.MON, startTime = "08:00", endTime = "09:00")
            ),
            attendance = listOf(
                AttendanceEntity(id = 10L, classId = 1L, date = "2026-12-01", status = AttendanceStatus.PRESENT),
                AttendanceEntity(id = 11L, classId = 77L, date = "2026-12-02", status = AttendanceStatus.ABSENT)
            ),
            menu = emptyList(),
            expenses = emptyList(),
            accounts = listOf(AccountEntity(id = 1L, name = "Cash", type = AccountType.CASH)),
            transactions = listOf(
                TransactionEntity(
                    id = 20L,
                    type = TxType.EXPENSE,
                    amountPaise = 5_000L,
                    accountId = 99L,
                    category = "Food",
                    date = "2026-12-03"
                )
            ),
            recurringTransactions = listOf(
                RecurringTransactionEntity(
                    id = 30L,
                    type = TxType.EXPENSE,
                    amountPaise = 2_000L,
                    accountId = 99L,
                    category = "Mess",
                    nextDueDate = "2026-12-10",
                    frequency = RecurrenceFrequency.MONTHLY
                )
            ),
            persons = emptyList(),
            personEntries = listOf(
                PersonEntryEntity(
                    id = 40L,
                    personId = 55L,
                    direction = PersonDirection.THEY_OWE,
                    amountPaise = 3_000L,
                    date = "2026-12-04"
                )
            )
        )

        val inspection = BackupImportPlanner.prepare(data)
        assertEquals(listOf(UnmatchedRowKind.ATTENDANCE), inspection.unmatchedRows.map { it.kind }.take(1))
        assertEquals(
            setOf(
                UnmatchedRowKind.ATTENDANCE,
                UnmatchedRowKind.TRANSACTION,
                UnmatchedRowKind.RECURRING_TRANSACTION,
                UnmatchedRowKind.PERSON_ENTRY
            ),
            inspection.unmatchedRows.map { it.kind }.toSet()
        )

        val selected = inspection.unmatchedRows
            .filter { it.kind == UnmatchedRowKind.ATTENDANCE || it.kind == UnmatchedRowKind.PERSON_ENTRY }
            .map { it.key }
            .toSet()
        val imported = BackupImportPlanner.prepare(data, selected)

        assertEquals(2, imported.data.classes.size)
        assertEquals("Imported Class #77", imported.data.classes.last().subjectName)
        assertEquals(2, imported.data.attendance.size)
        assertEquals(77L, imported.data.attendance.last().classId)
        assertEquals(1, imported.data.persons.size)
        assertEquals("Imported Person #55", imported.data.persons.single().name)
        assertEquals(55L, imported.data.personEntries.single().personId)
        assertTrue(imported.data.transactions.isEmpty())
        assertTrue(imported.data.recurringTransactions.isEmpty())
        assertFalse(imported.data.accounts.any { it.id == 99L })
    }

    @Test
    fun selectedOrphanRowsShareOnePlaceholderParent() {
        val data = ExportData(
            schemaVersion = 6,
            classes = emptyList(),
            attendance = listOf(
                AttendanceEntity(id = 1L, classId = 42L, date = "2026-12-01", status = AttendanceStatus.PRESENT),
                AttendanceEntity(id = 2L, classId = 42L, date = "2026-12-02", status = AttendanceStatus.ABSENT)
            ),
            menu = emptyList(),
            expenses = emptyList()
        )

        val inspection = BackupImportPlanner.prepare(data)
        assertEquals(2, inspection.unmatchedRows.size)
        val imported = BackupImportPlanner.prepare(data, inspection.unmatchedRows.map { it.key }.toSet())
        assertEquals(1, imported.data.classes.size)
        assertEquals(42L, imported.data.classes.single().id)
        assertEquals(2, imported.data.attendance.size)
        assertTrue(imported.data.attendance.all { it.classId == 42L })
    }
}
