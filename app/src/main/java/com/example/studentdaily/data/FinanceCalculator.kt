package com.example.studentdaily.data

import com.example.studentdaily.data.model.AccountEntity
import com.example.studentdaily.data.model.TransactionEntity
import com.example.studentdaily.data.model.TxType
import com.example.studentdaily.data.model.PersonEntryEntity
import com.example.studentdaily.data.model.PersonDirection

data class PeriodFinanceSummary(
    val incomePaise: Long,
    val expensePaise: Long,
    val netPaise: Long,
    val expenseByCategoryPaise: Map<String, Long>
)

data class PersonDueSummary(
    val receivablePaise: Long,
    val payablePaise: Long
)

/**
 * Pure financial calculation engine enforcing honest ledger invariants:
 * - Net worth = sum of all account balances.
 * - Transfers move money between two accounts and leave net worth unchanged.
 * - Transfers are never counted as income or expense.
 */
object FinanceCalculator {

    fun computeAccountBalancePaise(
        account: AccountEntity,
        transactions: List<TransactionEntity>
    ): Long {
        var balance = account.openingBalancePaise
        for (tx in transactions) {
            when (tx.type) {
                TxType.INCOME -> if (tx.accountId == account.id) balance += tx.amountPaise
                TxType.EXPENSE -> if (tx.accountId == account.id) balance -= tx.amountPaise
                TxType.TRANSFER -> {
                    if (tx.accountId == account.id) balance -= tx.amountPaise
                    if (tx.toAccountId == account.id) balance += tx.amountPaise
                }
            }
        }
        return balance
    }

    fun computeAllBalancesPaise(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): Map<Long, Long> {
        val balances = mutableMapOf<Long, Long>()
        accounts.forEach { balances[it.id] = it.openingBalancePaise }
        for (tx in transactions) {
            when (tx.type) {
                TxType.INCOME -> {
                    if (balances.containsKey(tx.accountId)) {
                        balances[tx.accountId] = balances.getValue(tx.accountId) + tx.amountPaise
                    }
                }
                TxType.EXPENSE -> {
                    if (balances.containsKey(tx.accountId)) {
                        balances[tx.accountId] = balances.getValue(tx.accountId) - tx.amountPaise
                    }
                }
                TxType.TRANSFER -> {
                    if (balances.containsKey(tx.accountId)) {
                        balances[tx.accountId] = balances.getValue(tx.accountId) - tx.amountPaise
                    }
                    val destId = tx.toAccountId
                    if (destId != null && balances.containsKey(destId)) {
                        balances[destId] = balances.getValue(destId) + tx.amountPaise
                    }
                }
            }
        }
        return balances
    }

    fun computeNetWorthPaise(
        accounts: List<AccountEntity>,
        transactions: List<TransactionEntity>
    ): Long = computeAllBalancesPaise(accounts, transactions).values.sum()

    fun computePeriodSummary(transactions: List<TransactionEntity>): PeriodFinanceSummary {
        var income = 0L
        var expense = 0L
        val byCategory = mutableMapOf<String, Long>()
        for (tx in transactions) {
            when (tx.type) {
                TxType.INCOME -> income += tx.amountPaise
                TxType.EXPENSE -> {
                    expense += tx.amountPaise
                    byCategory[tx.category] = (byCategory[tx.category] ?: 0L) + tx.amountPaise
                }
                TxType.TRANSFER -> Unit // Excluded from income/expense reports
            }
        }
        return PeriodFinanceSummary(
            incomePaise = income,
            expensePaise = expense,
            netPaise = income - expense,
            expenseByCategoryPaise = byCategory
        )
    }

    fun computePersonDueSummary(entries: List<PersonEntryEntity>): PersonDueSummary {
        var receivable = 0L
        var payable = 0L
        for (entry in entries) {
            if (entry.isSettled) continue
            when (entry.direction) {
                PersonDirection.THEY_OWE -> receivable += entry.amountPaise
                PersonDirection.I_OWE -> payable += entry.amountPaise
            }
        }
        return PersonDueSummary(receivable, payable)
    }
}
