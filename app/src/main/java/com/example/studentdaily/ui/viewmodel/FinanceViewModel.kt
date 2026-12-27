package com.example.studentdaily.ui.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentdaily.data.FinanceCalculator
import com.example.studentdaily.data.Money
import com.example.studentdaily.data.PeriodFinanceSummary
import com.example.studentdaily.data.dao.AccountDao
import com.example.studentdaily.data.dao.TransactionDao
import com.example.studentdaily.data.dao.CategoryBudgetDao
import com.example.studentdaily.data.dao.RecurringTransactionDao
import com.example.studentdaily.data.dao.PersonDao
import com.example.studentdaily.data.dao.PersonEntryDao
import com.example.studentdaily.data.dao.SavingsGoalDao
import com.example.studentdaily.data.model.AccountEntity
import com.example.studentdaily.data.model.AccountType
import com.example.studentdaily.data.model.ExpenseCategory
import com.example.studentdaily.data.model.TransactionEntity
import com.example.studentdaily.data.model.TxType
import com.example.studentdaily.data.model.CategoryBudgetEntity
import com.example.studentdaily.data.model.BudgetPeriod
import com.example.studentdaily.data.model.RecurringTransactionEntity
import com.example.studentdaily.data.model.RecurrenceFrequency
import com.example.studentdaily.data.model.PersonEntity
import com.example.studentdaily.data.model.PersonEntryEntity
import com.example.studentdaily.data.model.PersonDirection
import com.example.studentdaily.data.model.SavingsGoalEntity
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.YearMonth

class FinanceViewModel(
    private val accountDao: AccountDao,
    private val transactionDao: TransactionDao,
    private val categoryBudgetDao: CategoryBudgetDao,
    private val recurringTransactionDao: RecurringTransactionDao,
    private val personDao: PersonDao,
    private val personEntryDao: PersonEntryDao,
    private val savingsGoalDao: SavingsGoalDao
) : ViewModel() {

    val allAccounts: StateFlow<List<AccountEntity>> = accountDao.getAllAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeAccounts: StateFlow<List<AccountEntity>> = accountDao.getActiveAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allTransactions: StateFlow<List<TransactionEntity>> = transactionDao.getAllTransactions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val categoryBudgets: StateFlow<List<CategoryBudgetEntity>> = categoryBudgetDao.getAllBudgets()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val recurringRules: StateFlow<List<RecurringTransactionEntity>> = recurringTransactionDao.getAllRules()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val persons: StateFlow<List<PersonEntity>> = personDao.getActivePersons()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val personEntries: StateFlow<List<PersonEntryEntity>> = personEntryDao.getAllEntries()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val savingsGoals: StateFlow<List<SavingsGoalEntity>> = savingsGoalDao.getActiveGoals()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val accountBalancesPaise: StateFlow<Map<Long, Long>> = combine(allAccounts, allTransactions) { accounts, txs ->
        FinanceCalculator.computeAllBalancesPaise(accounts, txs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val netWorthPaise: StateFlow<Long> = combine(allAccounts, allTransactions) { accounts, txs ->
        FinanceCalculator.computeNetWorthPaise(accounts, txs)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0L)

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _selectedTypeFilter = MutableStateFlow<TxType?>(null)
    val selectedTypeFilter: StateFlow<TxType?> = _selectedTypeFilter.asStateFlow()

    private val _selectedCategoryFilter = MutableStateFlow<String?>(null)
    val selectedCategoryFilter: StateFlow<String?> = _selectedCategoryFilter.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val monthlyTransactions: StateFlow<List<TransactionEntity>> = _selectedMonth
        .flatMapLatest { month -> transactionDao.getTransactionsForMonth(month.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val monthlySummary: StateFlow<PeriodFinanceSummary> = monthlyTransactions
        .map { FinanceCalculator.computePeriodSummary(it) }
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000),
            PeriodFinanceSummary(0L, 0L, 0L, emptyMap())
        )

    val allCategories: StateFlow<List<String>> = allTransactions.map { list ->
        val defaults = ExpenseCategory.entries.map { it.name } + listOf("ALLOWANCE", "SALARY", "SCHOLARSHIP", "GIFT", "REFUND", "TRANSFER")
        (defaults + list.map { it.category }).distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ExpenseCategory.entries.map { it.name })

    val filteredTransactions: StateFlow<List<TransactionEntity>> = combine(
        monthlyTransactions,
        _searchQuery,
        _selectedTypeFilter,
        _selectedCategoryFilter
    ) { txs, query, typeFilter, categoryFilter ->
        val trimmed = query.trim()
        txs.filter { tx ->
            (typeFilter == null || tx.type == typeFilter) &&
                (categoryFilter == null || tx.category == categoryFilter) &&
                (trimmed.isEmpty() ||
                    tx.category.contains(trimmed, ignoreCase = true) ||
                    (tx.note?.contains(trimmed, ignoreCase = true) == true))
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            if (accountDao.countAccounts() == 0) {
                accountDao.insert(AccountEntity(id = 1L, name = "Cash", type = AccountType.CASH, openingBalancePaise = 0L))
            }
        }
    }

    fun previousMonth() { _selectedMonth.value = _selectedMonth.value.minusMonths(1) }
    fun nextMonth() { _selectedMonth.value = _selectedMonth.value.plusMonths(1) }
    fun setSearchQuery(query: String) { _searchQuery.value = query }
    fun setTypeFilter(type: TxType?) { _selectedTypeFilter.value = type }
    fun setCategoryFilter(category: String?) { _selectedCategoryFilter.value = category }

    fun addAccount(name: String, type: AccountType, openingBalanceInput: String) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        val opening = Money.tryParse(openingBalanceInput)?.paise ?: 0L
        viewModelScope.launch {
            accountDao.insert(
                AccountEntity(
                    name = trimmed,
                    type = type,
                    openingBalancePaise = opening
                )
            )
        }
    }

    fun toggleArchiveAccount(account: AccountEntity) {
        viewModelScope.launch {
            accountDao.update(account.copy(isArchived = !account.isArchived))
        }
    }

    fun addTransaction(
        type: TxType,
        amountPaise: Long,
        accountId: Long,
        toAccountId: Long?,
        category: String,
        date: String,
        note: String?
    ): Boolean {
        if (amountPaise <= 0L) return false
        if (type == TxType.TRANSFER && (toAccountId == null || toAccountId == accountId)) return false
        viewModelScope.launch {
            transactionDao.insert(
                TransactionEntity(
                    type = type,
                    amountPaise = amountPaise,
                    accountId = accountId,
                    toAccountId = if (type == TxType.TRANSFER) toAccountId else null,
                    category = if (type == TxType.TRANSFER) "TRANSFER" else category.trim().ifBlank { "OTHER" },
                    date = date,
                    note = note?.trim()?.ifBlank { null }
                )
            )
        }
        return true
    }

    fun deleteTransaction(tx: TransactionEntity) {
        viewModelScope.launch {
            transactionDao.delete(tx)
        }
    }

    fun updateTransaction(
        tx: TransactionEntity,
        amountPaise: Long,
        accountId: Long,
        toAccountId: Long?,
        category: String,
        date: String,
        note: String?
    ): Boolean {
        if (amountPaise <= 0L || accountId <= 0L) return false
        if (tx.type == TxType.TRANSFER && (toAccountId == null || toAccountId == accountId)) return false
        viewModelScope.launch {
            transactionDao.update(
                tx.copy(
                    amountPaise = amountPaise,
                    accountId = accountId,
                    toAccountId = if (tx.type == TxType.TRANSFER) toAccountId else null,
                    category = if (tx.type == TxType.TRANSFER) "TRANSFER" else category.trim().ifBlank { "OTHER" },
                    date = date,
                    note = note?.trim()?.ifBlank { null }
                )
            )
        }
        return true
    }

    fun addCategoryBudget(category: String, limitPaise: Long, period: BudgetPeriod = BudgetPeriod.MONTHLY) {
        val trimmed = category.trim()
        if (trimmed.isEmpty() || limitPaise <= 0L) return
        viewModelScope.launch {
            categoryBudgetDao.insert(CategoryBudgetEntity(category = trimmed, limitPaise = limitPaise, period = period))
        }
    }

    fun addRecurringTransaction(
        type: TxType,
        amountPaise: Long,
        accountId: Long,
        toAccountId: Long?,
        category: String,
        nextDueDate: String,
        frequency: RecurrenceFrequency,
        note: String?
    ) {
        if (amountPaise <= 0L || accountId <= 0L) return
        if (type == TxType.TRANSFER && (toAccountId == null || toAccountId == accountId)) return
        viewModelScope.launch {
            recurringTransactionDao.insert(
                RecurringTransactionEntity(
                    type = type,
                    amountPaise = amountPaise,
                    accountId = accountId,
                    toAccountId = toAccountId,
                    category = category.trim().ifBlank { "OTHER" },
                    nextDueDate = nextDueDate,
                    frequency = frequency,
                    note = note?.trim()?.ifBlank { null }
                )
            )
        }
    }

    fun addPerson(name: String, note: String?) {
        val trimmed = name.trim()
        if (trimmed.isEmpty()) return
        viewModelScope.launch {
            personDao.insert(PersonEntity(name = trimmed, note = note?.trim()?.ifBlank { null }))
        }
    }

    fun addPersonEntry(personId: Long, direction: PersonDirection, amountPaise: Long, date: String, note: String?) {
        if (personId <= 0L || amountPaise <= 0L) return
        viewModelScope.launch {
            personEntryDao.insert(
                PersonEntryEntity(
                    personId = personId,
                    direction = direction,
                    amountPaise = amountPaise,
                    date = date,
                    note = note?.trim()?.ifBlank { null }
                )
            )
        }
    }

    fun settlePersonEntry(entry: PersonEntryEntity) {
        viewModelScope.launch {
            personEntryDao.update(entry.copy(isSettled = true))
        }
    }

    fun addSavingsGoal(name: String, targetPaise: Long, deadline: String?) {
        val trimmed = name.trim()
        if (trimmed.isEmpty() || targetPaise <= 0L) return
        viewModelScope.launch {
            savingsGoalDao.insert(
                SavingsGoalEntity(
                    name = trimmed,
                    targetPaise = targetPaise,
                    deadline = deadline
                )
            )
        }
    }

    fun contributeToSavingsGoal(goal: SavingsGoalEntity, amountPaise: Long) {
        if (amountPaise <= 0L) return
        viewModelScope.launch {
            savingsGoalDao.update(
                goal.copy(currentPaise = (goal.currentPaise + amountPaise).coerceAtMost(goal.targetPaise))
            )
        }
    }
}
