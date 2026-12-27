package com.example.studentdaily.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.studentdaily.data.dao.*
import com.example.studentdaily.data.model.*

@Database(
    entities = [
        ClassEntity::class,
        AttendanceEntity::class,
        MenuEntity::class,
        ExpenseEntity::class,
        NotificationSettingsEntity::class,
        ExpenseAlertStateEntity::class,
        TaskEntity::class,
        ExamEntity::class,
        CourseGradeEntity::class,
        ExpenseCategoryEntity::class,
        AccountEntity::class,
        TransactionEntity::class,
        CategoryBudgetEntity::class,
        RecurringTransactionEntity::class,
        PersonEntity::class,
        PersonEntryEntity::class,
        SavingsGoalEntity::class
    ],
    version = 15,
    exportSchema = true
)
@TypeConverters(AppTypeConverters::class)
abstract class AppDatabase : RoomDatabase() {

    abstract fun classDao(): ClassDao
    abstract fun attendanceDao(): AttendanceDao
    abstract fun menuDao(): MenuDao
    abstract fun expenseDao(): ExpenseDao
    abstract fun settingsDao(): SettingsDao
    abstract fun expenseAlertDao(): ExpenseAlertDao
    abstract fun taskDao(): TaskDao
    abstract fun examDao(): ExamDao
    abstract fun academicDao(): AcademicDao
    abstract fun expenseCategoryDao(): ExpenseCategoryDao
    abstract fun accountDao(): AccountDao
    abstract fun transactionDao(): TransactionDao
    abstract fun categoryBudgetDao(): CategoryBudgetDao
    abstract fun recurringTransactionDao(): RecurringTransactionDao
    abstract fun personDao(): PersonDao
    abstract fun personEntryDao(): PersonEntryDao
    abstract fun savingsGoalDao(): SavingsGoalDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `classes` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `subjectName` TEXT NOT NULL, `dayOfWeek` TEXT NOT NULL, `startTime` TEXT NOT NULL, `endTime` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `attendance` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `classId` INTEGER NOT NULL, `date` TEXT NOT NULL, `status` TEXT NOT NULL, FOREIGN KEY(`classId`) REFERENCES `classes`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_attendance_classId` ON `attendance` (`classId`)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `menu` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `dayOfWeek` TEXT NOT NULL, `mealType` TEXT NOT NULL, `itemsText` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `expenses` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `amount` REAL NOT NULL, `category` TEXT NOT NULL, `date` TEXT NOT NULL, `note` TEXT)")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `notification_settings` (`id` INTEGER NOT NULL, `classRemindersEnabled` INTEGER NOT NULL, `reminderMinutesBefore` INTEGER NOT NULL, `notifyClassStart` INTEGER NOT NULL, `notifyClassEnd` INTEGER NOT NULL, `dailyLimitEnabled` INTEGER NOT NULL, `dailyLimit` REAL NOT NULL, `weeklyLimitEnabled` INTEGER NOT NULL, `weeklyLimit` REAL NOT NULL, `monthlyLimitEnabled` INTEGER NOT NULL, `monthlyLimit` REAL NOT NULL, `threshold50` INTEGER NOT NULL, `threshold75` INTEGER NOT NULL, `threshold90` INTEGER NOT NULL, `threshold100` INTEGER NOT NULL, `thresholdOver` INTEGER NOT NULL, PRIMARY KEY(`id`))")
                db.execSQL("CREATE TABLE IF NOT EXISTS `expense_alert_state` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `type` TEXT NOT NULL, `threshold` TEXT NOT NULL, `periodKey` TEXT NOT NULL)")
                // Initialize settings with default values
                db.execSQL("INSERT OR IGNORE INTO `notification_settings` (`id`, `classRemindersEnabled`, `reminderMinutesBefore`, `notifyClassStart`, `notifyClassEnd`, `dailyLimitEnabled`, `dailyLimit`, `weeklyLimitEnabled`, `weeklyLimit`, `monthlyLimitEnabled`, `monthlyLimit`, `threshold50`, `threshold75`, `threshold90`, `threshold100`, `thresholdOver`) VALUES (1, 1, 30, 0, 0, 0, 0.0, 0, 0.0, 0, 0.0, 1, 1, 1, 1, 1)")
            }
        }

        val MIGRATION_3_4 = object : Migration(3, 4) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notification_settings` ADD COLUMN `soundEnabled` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `notification_settings` ADD COLUMN `vibrationEnabled` INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_4_5 = object : Migration(4, 5) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("DROP INDEX IF EXISTS `index_menu_dayOfWeek_mealType`")
            }
        }

        val MIGRATION_5_6 = object : Migration(5, 6) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `classes` ADD COLUMN `colorInt` INTEGER DEFAULT NULL")
            }
        }

        val MIGRATION_6_7 = object : Migration(6, 7) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `classes` ADD COLUMN `classCode` TEXT DEFAULT NULL")
                db.execSQL("ALTER TABLE `classes` ADD COLUMN `subjectCode` TEXT DEFAULT NULL")
            }
        }

        val MIGRATION_7_8 = object : Migration(7, 8) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // No-op migration since category column is already TEXT
            }
        }

        val MIGRATION_8_9 = object : Migration(8, 9) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `notification_settings` ADD COLUMN `startDestination` TEXT NOT NULL DEFAULT 'home'")
            }
        }

        val MIGRATION_9_10 = object : Migration(9, 10) {
            override fun migrate(db: SupportSQLiteDatabase) {
                // Remove duplicate attendance rows for the same (classId, date), keeping the latest row
                db.execSQL(
                    """
                    DELETE FROM `attendance`
                    WHERE `id` NOT IN (
                        SELECT MAX(`id`) FROM `attendance` GROUP BY `classId`, `date`
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    "CREATE UNIQUE INDEX IF NOT EXISTS `index_attendance_classId_date` ON `attendance` (`classId`, `date`)"
                )

                // Remove duplicate mess menu dishes (case-insensitive trimmed), keeping the earliest row
                db.execSQL(
                    """
                    DELETE FROM `menu`
                    WHERE `id` NOT IN (
                        SELECT MIN(`id`) FROM `menu` GROUP BY `dayOfWeek`, `mealType`, LOWER(TRIM(`itemsText`))
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_10_11 = object : Migration(10, 11) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS `tasks` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `classId` INTEGER, `dueDate` TEXT NOT NULL, `dueTime` TEXT, `priority` TEXT NOT NULL, `isCompleted` INTEGER NOT NULL, `notes` TEXT)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `exams` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `subjectName` TEXT NOT NULL, `examDate` TEXT NOT NULL, `examTime` TEXT, `location` TEXT, `totalMarks` REAL, `notes` TEXT)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `course_grades` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `semester` INTEGER NOT NULL, `courseCode` TEXT NOT NULL, `courseName` TEXT NOT NULL, `credits` REAL NOT NULL, `gradePoint` REAL NOT NULL, `gradeLetter` TEXT NOT NULL)")
                db.execSQL("CREATE TABLE IF NOT EXISTS `expense_categories` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `isCustom` INTEGER NOT NULL)")
            }
        }

        val MIGRATION_11_12 = object : Migration(11, 12) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `accounts` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `type` TEXT NOT NULL,
                        `openingBalancePaise` INTEGER NOT NULL,
                        `isArchived` INTEGER NOT NULL,
                        `sortOrder` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `type` TEXT NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `toAccountId` INTEGER,
                        `category` TEXT NOT NULL,
                        `date` TEXT NOT NULL,
                        `note` TEXT,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_accountId` ON `transactions` (`accountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_toAccountId` ON `transactions` (`toAccountId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_transactions_date` ON `transactions` (`date`)")

                // Seed default Cash account if none exist
                db.execSQL(
                    """
                    INSERT OR IGNORE INTO `accounts` (`id`, `name`, `type`, `openingBalancePaise`, `isArchived`, `sortOrder`, `createdAt`)
                    VALUES (1, 'Cash', 'CASH', 0, 0, 0, 0)
                    """.trimIndent()
                )

                // Convert legacy positive expenses into exact integer paise transactions (non-destructive)
                db.execSQL(
                    """
                    INSERT INTO `transactions` (`type`, `amountPaise`, `accountId`, `toAccountId`, `category`, `date`, `note`, `createdAt`)
                    SELECT 'EXPENSE', CAST(ROUND(`amount` * 100.0) AS INTEGER), 1, NULL, `category`, `date`, `note`, 0
                    FROM `expenses`
                    WHERE `amount` > 0
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_12_13 = object : Migration(12, 13) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `tasks` ADD COLUMN `reminderEnabled` INTEGER NOT NULL DEFAULT 1")
                db.execSQL("ALTER TABLE `exams` ADD COLUMN `reminderEnabled` INTEGER NOT NULL DEFAULT 1")
            }
        }

        val MIGRATION_13_14 = object : Migration(13, 14) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `category_budgets` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `category` TEXT NOT NULL,
                        `limitPaise` INTEGER NOT NULL,
                        `period` TEXT NOT NULL,
                        `alertPercent` INTEGER NOT NULL,
                        `isEnabled` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `recurring_transactions` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `type` TEXT NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `accountId` INTEGER NOT NULL,
                        `toAccountId` INTEGER,
                        `category` TEXT NOT NULL,
                        `nextDueDate` TEXT NOT NULL,
                        `frequency` TEXT NOT NULL,
                        `note` TEXT,
                        `isEnabled` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_transactions_nextDueDate` ON `recurring_transactions` (`nextDueDate`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_recurring_transactions_accountId` ON `recurring_transactions` (`accountId`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `persons` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `note` TEXT,
                        `isArchived` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `person_entries` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `personId` INTEGER NOT NULL,
                        `direction` TEXT NOT NULL,
                        `amountPaise` INTEGER NOT NULL,
                        `date` TEXT NOT NULL,
                        `note` TEXT,
                        `isSettled` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_person_entries_personId` ON `person_entries` (`personId`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_person_entries_date` ON `person_entries` (`date`)")
                db.execSQL("CREATE INDEX IF NOT EXISTS `index_person_entries_isSettled` ON `person_entries` (`isSettled`)")
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS `savings_goals` (
                        `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                        `name` TEXT NOT NULL,
                        `targetPaise` INTEGER NOT NULL,
                        `currentPaise` INTEGER NOT NULL,
                        `deadline` TEXT,
                        `isArchived` INTEGER NOT NULL,
                        `createdAt` INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        val MIGRATION_14_15 = object : Migration(14, 15) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE `course_grades` ADD COLUMN `internalMarks` REAL DEFAULT NULL")
                db.execSQL("ALTER TABLE `course_grades` ADD COLUMN `examMarks` REAL DEFAULT NULL")
                db.execSQL("ALTER TABLE `course_grades` ADD COLUMN `totalMarks` REAL DEFAULT NULL")
            }
        }

        private val CALLBACK = object : Callback() {
            override fun onCreate(db: SupportSQLiteDatabase) {
                super.onCreate(db)
                db.execSQL("INSERT OR IGNORE INTO `notification_settings` (`id`, `classRemindersEnabled`, `reminderMinutesBefore`, `notifyClassStart`, `notifyClassEnd`, `dailyLimitEnabled`, `dailyLimit`, `weeklyLimitEnabled`, `weeklyLimit`, `monthlyLimitEnabled`, `monthlyLimit`, `threshold50`, `threshold75`, `threshold90`, `threshold100`, `thresholdOver`, `soundEnabled`, `vibrationEnabled`, `startDestination`) VALUES (1, 1, 30, 0, 0, 0, 0.0, 0, 0.0, 0, 0.0, 1, 1, 1, 1, 1, 1, 1, 'home')")
                db.execSQL("INSERT OR IGNORE INTO `accounts` (`id`, `name`, `type`, `openingBalancePaise`, `isArchived`, `sortOrder`, `createdAt`) VALUES (1, 'Cash', 'CASH', 0, 0, 0, 0)")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "student_daily_db"
                )
                .addMigrations(
                    MIGRATION_1_2,
                    MIGRATION_2_3,
                    MIGRATION_3_4,
                    MIGRATION_4_5,
                    MIGRATION_5_6,
                    MIGRATION_6_7,
                    MIGRATION_7_8,
                    MIGRATION_8_9,
                    MIGRATION_9_10,
                    MIGRATION_10_11,
                    MIGRATION_11_12,
                    MIGRATION_12_13,
                    MIGRATION_13_14,
                    MIGRATION_14_15
                )
                .addCallback(CALLBACK)
                .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
