package com.example.studentdaily.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentdaily.NotificationHelper
import com.example.studentdaily.data.dao.ExpenseAlertDao
import com.example.studentdaily.data.dao.ExpenseDao
import com.example.studentdaily.data.dao.SettingsDao
import com.example.studentdaily.data.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.IsoFields
import java.time.temporal.TemporalAdjusters
import java.util.Locale

data class BudgetStats(
    val spentThisMonth: Double,
    val spentPerDay: Double,
    val daysRemaining: Int
)

class ExpenseViewModel(
    private val expenseDao: ExpenseDao,
    private val settingsDao: SettingsDao,
    private val expenseAlertDao: ExpenseAlertDao,
    application: Application
) : AndroidViewModel(application) {
    private val notificationHelper = NotificationHelper(application)

    private val _selectedMonth = MutableStateFlow(YearMonth.now())
    val selectedMonth: StateFlow<YearMonth> = _selectedMonth.asStateFlow()

    fun previousMonth() {
        _selectedMonth.value = _selectedMonth.value.minusMonths(1)
    }

    fun nextMonth() {
        _selectedMonth.value = _selectedMonth.value.plusMonths(1)
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val todayExpenses: StateFlow<List<ExpenseEntity>> = com.example.studentdaily.data.AppClock.currentDate
        .flatMapLatest { date -> expenseDao.getExpensesForDate(date.toString()) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allExpenses: StateFlow<List<ExpenseEntity>> = expenseDao.getAllExpenses().map { list ->
        list.sortedByDescending { it.date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val selectedMonthExpenses: StateFlow<List<ExpenseEntity>> = _selectedMonth.flatMapLatest { month ->
        expenseDao.getExpensesForMonth(month.toString())
    }.map { list ->
        list.sortedByDescending { it.date }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val selectedMonthTotal: StateFlow<Double> = selectedMonthExpenses.map { list ->
        list.sumOf { it.amount }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val selectedMonthByCategory: StateFlow<Map<String, Double>> = selectedMonthExpenses.map { list ->
        list.groupBy { it.category }.mapValues { (_, items) -> items.sumOf { it.amount } }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val monthlyLimit: StateFlow<Double> = settingsDao.getSettings().map { settings ->
        if (settings?.monthlyLimitEnabled == true) settings.monthlyLimit else 0.0
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val monthlyTotal: StateFlow<Double> = com.example.studentdaily.data.AppClock.currentDate
        .flatMapLatest { date -> expenseDao.getExpensesForMonth(YearMonth.from(date).toString()) }
        .map { expenses -> expenses.sumOf { it.amount } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val weeklyExpenses: StateFlow<List<ExpenseEntity>> = com.example.studentdaily.data.AppClock.currentDate
        .flatMapLatest { now ->
            val startOfWeek = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()
            val endOfWeek = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)).toString()
            expenseDao.getExpensesInRange(startOfWeek, endOfWeek)
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val weeklyTotalByCategory: StateFlow<Map<String, Double>> = com.example.studentdaily.data.AppClock.currentDate
        .flatMapLatest { now ->
            val startOfWeek = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY)).toString()
            val endOfWeek = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY)).toString()
            expenseDao.getCategoryTotalsInRange(startOfWeek, endOfWeek)
        }.map { list ->
            list.associate { it.category to it.totalAmount }
        }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val allCategories: StateFlow<List<String>> = allExpenses.map { list ->
        val defaults = ExpenseCategory.entries.map { it.name }
        (defaults + list.map { it.category }).distinct().sorted()
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ExpenseCategory.entries.map { it.name })

    val budgetStats: StateFlow<BudgetStats> = monthlyTotal.map { total ->
        val now = LocalDate.now()
        val daysElapsed = now.dayOfMonth
        val daysInMonth = YearMonth.now().lengthOfMonth()
        
        BudgetStats(
            spentThisMonth = total,
            spentPerDay = if (daysElapsed == 0) total else total / daysElapsed,
            daysRemaining = daysInMonth - daysElapsed
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), BudgetStats(0.0, 0.0, 0))

    private fun checkLimits() {
        viewModelScope.launch {
            val settings = settingsDao.getSettingsSync() ?: return@launch
            val now = LocalDate.now()
            
            if (settings.dailyLimitEnabled) {
                val dailyTotal = expenseDao.getExpensesForDate(now.toString()).first().sumOf { it.amount }
                checkThresholds(dailyTotal, settings.dailyLimit, "DAILY", now.toString(), settings)
            }

            if (settings.weeklyLimitEnabled) {
                val startOfWeek = now.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY))
                val endOfWeek = now.with(TemporalAdjusters.nextOrSame(DayOfWeek.SUNDAY))
                val weeklyTotal = expenseDao.getExpensesInRange(startOfWeek.toString(), endOfWeek.toString()).first().sumOf { it.amount }
                val weekYear = now.get(IsoFields.WEEK_BASED_YEAR)
                val weekNumber = now.get(IsoFields.WEEK_OF_WEEK_BASED_YEAR)
                val weekKey = String.format(Locale.ROOT, "%04d-W%02d", weekYear, weekNumber)
                checkThresholds(weeklyTotal, settings.weeklyLimit, "WEEKLY", weekKey, settings)
            }

            if (settings.monthlyLimitEnabled) {
                val monthlyTotal = expenseDao.getExpensesForMonth(YearMonth.now().toString()).first().sumOf { it.amount }
                checkThresholds(monthlyTotal, settings.monthlyLimit, "MONTHLY", YearMonth.now().toString(), settings)
            }
        }
    }

    private suspend fun checkThresholds(total: Double, limit: Double, type: String, periodKey: String, settings: NotificationSettingsEntity) {
        if (limit <= 0) return
        
        val percent = (total / limit) * 100.0
        val thresholds = listOf(
            Triple(percent >= 50.0, "50", settings.threshold50),
            Triple(percent >= 75.0, "75", settings.threshold75),
            Triple(percent >= 90.0, "90", settings.threshold90),
            Triple(percent >= 100.0, "100", settings.threshold100),
            Triple(total > limit, "OVER", settings.thresholdOver)
        )

        for ((isReached, label, isEnabled) in thresholds) {
            if (isEnabled && isReached) {
                val alreadyTriggered = expenseAlertDao.getAlertState(type, label, periodKey) != null
                if (!alreadyTriggered) {
                    val title = "$type Expense Alert"
                    val content = when (label) {
                        "OVER" -> "$type expense limit exceeded by ₹${String.format(Locale.getDefault(), "%.2f", total - limit)}."
                        "100" -> "$type expense limit reached."
                        else -> "You have used $label% of your ₹${String.format(Locale.getDefault(), "%.2f", limit)} $type limit."
                    }
                    notificationHelper.showNotification(
                        NotificationHelper.EXPENSE_ALERTS_CHANNEL_ID,
                        title,
                        content,
                        type.hashCode() + label.hashCode(),
                        soundEnabled = settings.soundEnabled,
                        vibrationEnabled = settings.vibrationEnabled
                    )
                    expenseAlertDao.insertAlertState(ExpenseAlertStateEntity(type = type, threshold = label, periodKey = periodKey))
                }
            }
        }
    }

    fun updateExpense(expense: ExpenseEntity) {
        if (!expense.amount.isFinite() || expense.amount <= 0.0) return
        viewModelScope.launch {
            expenseDao.update(expense)
            checkLimits()
        }
    }

    fun deleteExpense(expense: ExpenseEntity) {
        viewModelScope.launch {
            expenseDao.delete(expense)
            // We don't usually notify on delete, but we could recalculate if we wanted to allow crossing thresholds AGAIN.
            // Requirement says "do NOT repeatedly send notifications simply because the percentage changes".
        }
    }

    fun saveExpense(amount: Double, category: String, date: String, note: String?) {
        if (!amount.isFinite() || amount <= 0.0) return
        viewModelScope.launch {
            val entity = ExpenseEntity(
                amount = amount,
                category = category.trim().ifBlank { "OTHER" },
                date = date,
                note = note
            )
            expenseDao.insert(entity)
            checkLimits()
        }
    }
}
