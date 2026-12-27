package com.example.studentdaily.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class BudgetPeriod(val label: String) {
    MONTHLY("Monthly"),
    WEEKLY("Weekly"),
    YEARLY("Yearly")
}

@Serializable
enum class RecurrenceFrequency(val label: String) {
    DAILY("Daily"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    YEARLY("Yearly")
}

@Serializable
enum class PersonDirection(val label: String) {
    THEY_OWE("They owe me"),
    I_OWE("I owe")
}

@Serializable
@Entity(tableName = "category_budgets")
data class CategoryBudgetEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val category: String,
    val limitPaise: Long,
    val period: BudgetPeriod = BudgetPeriod.MONTHLY,
    val alertPercent: Int = 80,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "recurring_transactions",
    indices = [Index("nextDueDate"), Index("accountId")]
)
data class RecurringTransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TxType,
    val amountPaise: Long,
    val accountId: Long,
    val toAccountId: Long? = null,
    val category: String,
    val nextDueDate: String,
    val frequency: RecurrenceFrequency,
    val note: String? = null,
    val isEnabled: Boolean = true,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "persons")
data class PersonEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val note: String? = null,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "person_entries",
    indices = [Index("personId"), Index("date"), Index("isSettled")]
)
data class PersonEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val personId: Long,
    val direction: PersonDirection,
    val amountPaise: Long,
    val date: String,
    val note: String? = null,
    val isSettled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(tableName = "savings_goals")
data class SavingsGoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val targetPaise: Long,
    val currentPaise: Long = 0,
    val deadline: String? = null,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)
