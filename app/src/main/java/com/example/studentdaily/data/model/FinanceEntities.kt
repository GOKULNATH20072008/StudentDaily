package com.example.studentdaily.data.model

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import kotlinx.serialization.Serializable

@Serializable
enum class AccountType(val label: String) {
    CASH("Cash"),
    BANK("Bank"),
    WALLET("Wallet"),
    CREDIT_CARD("Credit Card")
}

@Serializable
enum class TxType(val label: String) {
    INCOME("Income"),
    EXPENSE("Expense"),
    TRANSFER("Transfer")
}

@Serializable
@Entity(tableName = "accounts")
data class AccountEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val type: AccountType = AccountType.CASH,
    val openingBalancePaise: Long = 0L,
    val isArchived: Boolean = false,
    val sortOrder: Int = 0,
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
@Entity(
    tableName = "transactions",
    indices = [
        Index("accountId"),
        Index("toAccountId"),
        Index("date")
    ]
)
data class TransactionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val type: TxType,
    val amountPaise: Long,
    val accountId: Long,
    val toAccountId: Long? = null,
    val category: String,
    val date: String, // "yyyy-MM-dd"
    val note: String? = null,
    val createdAt: Long = System.currentTimeMillis()
)
