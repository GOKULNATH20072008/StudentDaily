package com.example.studentdaily

import com.example.studentdaily.data.FinanceCalculator
import com.example.studentdaily.data.Money
import com.example.studentdaily.data.model.AccountEntity
import com.example.studentdaily.data.model.AccountType
import com.example.studentdaily.data.model.TransactionEntity
import com.example.studentdaily.data.model.TxType
import com.example.studentdaily.data.model.PersonEntryEntity
import com.example.studentdaily.data.model.PersonDirection
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class FinanceIntegrityTest {
    @Test
    fun personDueSummary_excludesSettledEntriesAndKeepsDirectionsSeparate() {
        val entries = listOf(
            PersonEntryEntity(personId = 1L, direction = PersonDirection.THEY_OWE, amountPaise = 5000L, date = "2026-12-26"),
            PersonEntryEntity(personId = 2L, direction = PersonDirection.I_OWE, amountPaise = 2500L, date = "2026-12-26"),
            PersonEntryEntity(personId = 1L, direction = PersonDirection.THEY_OWE, amountPaise = 9000L, date = "2026-12-25", isSettled = true)
        )

        val summary = FinanceCalculator.computePersonDueSummary(entries)
        assertEquals(5000L, summary.receivablePaise)
        assertEquals(2500L, summary.payablePaise)
    }

    @Test
    fun moneyTryParse_avoidsFloatingPointDrift() {
        assertEquals(1250L, Money.tryParse("12.50")?.paise)
        assertEquals(1999L, Money.tryParse("₹19.99")?.paise)
        assertEquals(100050L, Money.tryParse("1,000.50")?.paise)
        assertEquals(0L, Money.tryParse("0")?.paise)
        assertNull(Money.tryParse("abc"))
        assertNull(Money.tryParse(""))
    }

    @Test
    fun moneyArithmetic_andFormatting_areExact() {
        val total = Money(10L) + Money(20L) // 0.10 + 0.20 == 0.30 exact
        assertEquals(30L, total.paise)
        assertEquals("₹0.30", total.format())
        assertEquals("₹1,250", Money(125000L).format())
        assertEquals("-₹50.25", Money(-5025L).format())
    }

    @Test
    fun transfer_leavesNetWorthUnchanged_andExcludedFromIncomeExpense() {
        val cash = AccountEntity(id = 1L, name = "Cash", type = AccountType.CASH, openingBalancePaise = 100000L) // ₹1000
        val bank = AccountEntity(id = 2L, name = "Bank", type = AccountType.BANK, openingBalancePaise = 500000L) // ₹5000
        val accounts = listOf(cash, bank)

        val txs = listOf(
            TransactionEntity(id = 1, type = TxType.INCOME, amountPaise = 200000L, accountId = 2L, category = "ALLOWANCE", date = "2026-12-01"),
            TransactionEntity(id = 2, type = TxType.EXPENSE, amountPaise = 25000L, accountId = 1L, category = "FOOD", date = "2026-12-02"),
            TransactionEntity(id = 3, type = TxType.TRANSFER, amountPaise = 100000L, accountId = 2L, toAccountId = 1L, category = "TRANSFER", date = "2026-12-03")
        )

        val balances = FinanceCalculator.computeAllBalancesPaise(accounts, txs)
        assertEquals(175000L, balances[1L]) // 1000 - 250 + 1000 = 1750
        assertEquals(600000L, balances[2L]) // 5000 + 2000 - 1000 = 6000
        assertEquals(775000L, FinanceCalculator.computeNetWorthPaise(accounts, txs))

        val summary = FinanceCalculator.computePeriodSummary(txs)
        assertEquals(200000L, summary.incomePaise)
        assertEquals(25000L, summary.expensePaise)
        assertEquals(175000L, summary.netPaise)
        assertEquals(25000L, summary.expenseByCategoryPaise["FOOD"])
        assertNull(summary.expenseByCategoryPaise["TRANSFER"])
    }
}
