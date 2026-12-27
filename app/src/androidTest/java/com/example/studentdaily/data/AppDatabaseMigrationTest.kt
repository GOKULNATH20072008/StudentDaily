package com.example.studentdaily.data

import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.filters.LargeTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import java.io.IOException

@LargeTest
@RunWith(AndroidJUnit4::class)
class AppDatabaseMigrationTest {
    private val testDbName = "migration-test"

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AppDatabase::class.java,
        emptyList(),
        FrameworkSQLiteOpenHelperFactory()
    )

    @Test
    @Throws(IOException::class)
    fun migrate11To12CreatesFinanceTablesAndLegacyAccount() {
        helper.createDatabase(testDbName, 11).use { db ->
            db.execSQL(
                "INSERT INTO `expenses` (`amount`,`category`,`date`,`note`) VALUES (12.50,'FOOD','2026-12-26','Lunch')"
            )
        }

        val db = helper.runMigrationsAndValidate(
            testDbName,
            12,
            true,
            AppDatabase.MIGRATION_11_12
        )

        assertEquals(1, tableRowCount(db, "accounts"))
        assertEquals(1, tableRowCount(db, "transactions"))
    }

    @Test
    @Throws(IOException::class)
    fun migrate12To13AddsReminderColumns() {
        helper.createDatabase(testDbName, 12).close()

        val db = helper.runMigrationsAndValidate(
            testDbName,
            13,
            true,
            AppDatabase.MIGRATION_12_13
        )

        assertNotNull(db.query("SELECT reminderEnabled FROM tasks LIMIT 1"))
        assertNotNull(db.query("SELECT reminderEnabled FROM exams LIMIT 1"))
    }

    @Test
    @Throws(IOException::class)
    fun migrate13To14CreatesPhaseFiveFinanceTables() {
        helper.createDatabase(testDbName, 13).close()

        val db = helper.runMigrationsAndValidate(
            testDbName,
            14,
            true,
            AppDatabase.MIGRATION_13_14
        )

        assertEquals(0, tableRowCount(db, "category_budgets"))
        assertEquals(0, tableRowCount(db, "recurring_transactions"))
        assertEquals(0, tableRowCount(db, "persons"))
        assertEquals(0, tableRowCount(db, "person_entries"))
        assertEquals(0, tableRowCount(db, "savings_goals"))
    }

    @Test
    @Throws(IOException::class)
    fun migrate14To15AddsAcademicMarkColumns() {
        helper.createDatabase(testDbName, 14).close()

        val db = helper.runMigrationsAndValidate(
            testDbName,
            15,
            true,
            AppDatabase.MIGRATION_14_15
        )

        assertNotNull(db.query("SELECT internalMarks FROM course_grades LIMIT 1"))
        assertNotNull(db.query("SELECT examMarks FROM course_grades LIMIT 1"))
        assertNotNull(db.query("SELECT totalMarks FROM course_grades LIMIT 1"))
    }

    private fun tableRowCount(db: SupportSQLiteDatabase, tableName: String): Int {
        db.query("SELECT COUNT(*) FROM `$tableName`").use { cursor ->
            return if (cursor.moveToFirst()) cursor.getInt(0) else 0
        }
    }
}
