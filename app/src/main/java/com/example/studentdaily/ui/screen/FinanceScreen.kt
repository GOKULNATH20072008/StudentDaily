package com.example.studentdaily.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.AccountBalanceWallet
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studentdaily.data.Money
import com.example.studentdaily.data.model.AccountEntity
import com.example.studentdaily.data.model.AccountType
import com.example.studentdaily.data.model.BudgetPeriod
import com.example.studentdaily.data.model.RecurrenceFrequency
import com.example.studentdaily.data.model.TransactionEntity
import com.example.studentdaily.data.model.TxType
import com.example.studentdaily.ui.components.EmptyStateView
import com.example.studentdaily.ui.components.SectionHeader
import com.example.studentdaily.ui.components.StudentCard
import com.example.studentdaily.ui.components.StudentMoneyText
import com.example.studentdaily.ui.theme.StudentTheme
import com.example.studentdaily.ui.viewmodel.FinanceViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

private val FinanceChartColors = listOf(
    Color(0xFF2563EB),
    Color(0xFF16A34A),
    Color(0xFFF59E0B),
    Color(0xFFDC2626),
    Color(0xFF8B5CF6),
    Color(0xFF0EA5E9),
    Color(0xFFEC4899),
    Color(0xFF14B8A6)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FinanceScreen(
    viewModel: FinanceViewModel
) {
    val activeAccounts by viewModel.activeAccounts.collectAsStateWithLifecycle()
    val allAccounts by viewModel.allAccounts.collectAsStateWithLifecycle()
    val balances by viewModel.accountBalancesPaise.collectAsStateWithLifecycle()
    val netWorthPaise by viewModel.netWorthPaise.collectAsStateWithLifecycle()
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val monthlySummary by viewModel.monthlySummary.collectAsStateWithLifecycle()
    val filteredTxs by viewModel.filteredTransactions.collectAsStateWithLifecycle()
    val searchQuery by viewModel.searchQuery.collectAsStateWithLifecycle()
    val typeFilter by viewModel.selectedTypeFilter.collectAsStateWithLifecycle()
    val categoryFilter by viewModel.selectedCategoryFilter.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    val categoryBudgets by viewModel.categoryBudgets.collectAsStateWithLifecycle()
    val recurringRules by viewModel.recurringRules.collectAsStateWithLifecycle()
    val persons by viewModel.persons.collectAsStateWithLifecycle()
    val personEntries by viewModel.personEntries.collectAsStateWithLifecycle()
    val savingsGoals by viewModel.savingsGoals.collectAsStateWithLifecycle()

    var showAddTxDialog by remember { mutableStateOf(false) }
    var showAddAccountDialog by remember { mutableStateOf(false) }
    var showAddBudgetDialog by remember { mutableStateOf(false) }
    var showAddRecurringDialog by remember { mutableStateOf(false) }
    var showAddPersonDialog by remember { mutableStateOf(false) }
    var showAddGoalDialog by remember { mutableStateOf(false) }
    var editingTransaction by remember { mutableStateOf<TransactionEntity?>(null) }

    val accountNames = remember(allAccounts) { allAccounts.associate { it.id to it.name } }
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val spacing = StudentTheme.spacing

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Finance") },
                actions = {
                    TextButton(onClick = { showAddAccountDialog = true }) {
                        Text("+ Account")
                    }
                },
                windowInsets = TopAppBarDefaults.windowInsets
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = { showAddTxDialog = true },
                containerColor = MaterialTheme.colorScheme.secondary,
                contentColor = MaterialTheme.colorScheme.onSecondary
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Transaction")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            // Net Worth Hero Card
            item(key = "net_worth") {
                Spacer(modifier = Modifier.height(spacing.xs))
                StudentCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.xs)
                    ) {
                        Text(
                            "Net Worth",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        StudentMoneyText(
                            text = Money(netWorthPaise).format(),
                            style = MaterialTheme.typography.displayLarge,
                            color = if (netWorthPaise < 0L) StudentTheme.colors.expense else MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            "${activeAccounts.size} active account(s) • Integer paise ledger",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            // Accounts Horizontal Strip
            item(key = "accounts_strip") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    activeAccounts.forEach { account ->
                        val bal = balances[account.id] ?: account.openingBalancePaise
                        StudentCard(modifier = Modifier.width(156.dp)) {
                            Column(
                                modifier = Modifier.padding(spacing.md),
                                verticalArrangement = Arrangement.spacedBy(spacing.xs)
                            ) {
                                Text(
                                    account.type.label,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    account.name,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1
                                )
                                StudentMoneyText(
                                    text = Money(bal).format(),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (bal < 0L) StudentTheme.colors.expense else MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }
            }

            // Monthly Summary Card
            item(key = "monthly_summary") {
                StudentCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.previousMonth() }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Month")
                            }
                            Text(
                                selectedMonth.format(monthFormatter),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { viewModel.nextMonth() }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Month")
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Income", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                StudentMoneyText(
                                    text = Money(monthlySummary.incomePaise).format(),
                                    color = StudentTheme.colors.income,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Expense", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                StudentMoneyText(
                                    text = Money(monthlySummary.expensePaise).format(),
                                    color = StudentTheme.colors.expense,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text("Net", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                StudentMoneyText(
                                    text = Money(monthlySummary.netPaise).format(),
                                    color = if (monthlySummary.netPaise >= 0L) StudentTheme.colors.income else StudentTheme.colors.expense,
                                    style = MaterialTheme.typography.titleMedium
                                )
                            }
                        }

                        // Donut Spending Breakdown (Expenses only; transfers excluded)
                        if (monthlySummary.expenseByCategoryPaise.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(spacing.xs))
                            val entries = monthlySummary.expenseByCategoryPaise.entries.sortedByDescending { it.value }
                            val totalExpense = monthlySummary.expensePaise
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(spacing.lg)
                            ) {
                                Canvas(modifier = Modifier.size(96.dp)) {
                                    var startAngle = -90f
                                    val strokeWidth = 18.dp.toPx()
                                    entries.forEachIndexed { idx, (_, amt) ->
                                        val sweep = if (totalExpense > 0L) ((amt.toDouble() / totalExpense) * 360.0).toFloat() else 0f
                                        drawArc(
                                            color = FinanceChartColors[idx % FinanceChartColors.size],
                                            startAngle = startAngle,
                                            sweepAngle = sweep,
                                            useCenter = false,
                                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                        )
                                        startAngle += sweep
                                    }
                                }
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    entries.take(5).forEachIndexed { idx, (cat, amt) ->
                                        val pct = if (totalExpense > 0L) (amt.toDouble() / totalExpense) * 100.0 else 0.0
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween,
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(8.dp)
                                                        .clip(CircleShape)
                                                        .background(FinanceChartColors[idx % FinanceChartColors.size])
                                                )
                                                Text(cat, style = MaterialTheme.typography.labelSmall)
                                            }
                                            Text(
                                                "${Money(amt).format()} (${String.format(Locale.getDefault(), "%.0f%%", pct)})",
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.SemiBold
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Search & Filters
            item(key = "phase5_finance_overview") {
                StudentCard {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg),
                        verticalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        SectionHeader(title = "Financial Tools")
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            FilledTonalButton(onClick = { showAddBudgetDialog = true }) { Text("Budget") }
                            FilledTonalButton(onClick = { showAddRecurringDialog = true }) { Text("Recurring") }
                            FilledTonalButton(onClick = { showAddPersonDialog = true }) { Text("Person") }
                            FilledTonalButton(onClick = { showAddGoalDialog = true }) { Text("Goal") }
                        }

                        if (categoryBudgets.isNotEmpty()) {
                            Text("Category budgets", style = MaterialTheme.typography.labelLarge)
                            categoryBudgets.take(4).forEach { budget ->
                                val spent = monthlySummary.expenseByCategoryPaise[budget.category] ?: 0L
                                val progress = if (budget.limitPaise > 0L) {
                                    (spent.toFloat() / budget.limitPaise.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(budget.category, style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "${Money(spent).format()} / ${Money(budget.limitPaise).format()}",
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                    }
                                    LinearProgressIndicator(
                                        progress = { progress },
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        } else {
                            Text(
                                "No category budgets configured.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                        ) {
                            StudentCard(modifier = Modifier.weight(1f), containerColor = MaterialTheme.colorScheme.surface) {
                                Column(modifier = Modifier.padding(spacing.sm)) {
                                    Text("Recurring", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        recurringRules.count { it.isEnabled }.toString(),
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text("active rules", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            val receivable = personEntries
                                .filter { !it.isSettled && it.direction == com.example.studentdaily.data.model.PersonDirection.THEY_OWE }
                                .sumOf { it.amountPaise }
                            val payable = personEntries
                                .filter { !it.isSettled && it.direction == com.example.studentdaily.data.model.PersonDirection.I_OWE }
                                .sumOf { it.amountPaise }
                            StudentCard(modifier = Modifier.weight(1f), containerColor = MaterialTheme.colorScheme.surface) {
                                Column(modifier = Modifier.padding(spacing.sm)) {
                                    Text("Dues", style = MaterialTheme.typography.labelSmall)
                                    Text(
                                        "${persons.size} people",
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold
                                    )
                                    Text(
                                        "+${Money(receivable).format()} / -${Money(payable).format()}",
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                }
                            }
                        }

                        if (savingsGoals.isNotEmpty()) {
                            Text("Savings goals", style = MaterialTheme.typography.labelLarge)
                            savingsGoals.take(3).forEach { goal ->
                                val progress = if (goal.targetPaise > 0L) {
                                    (goal.currentPaise.toFloat() / goal.targetPaise.toFloat()).coerceIn(0f, 1f)
                                } else 0f
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text(goal.name, style = MaterialTheme.typography.bodySmall)
                                    Text(
                                        "${Money(goal.currentPaise).format()} / ${Money(goal.targetPaise).format()}",
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                }
                                LinearProgressIndicator(progress = { progress }, modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
            }

            item(key = "search_and_filters") {
                SectionHeader(title = "Transactions")
                Spacer(modifier = Modifier.height(spacing.xs))
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { viewModel.setSearchQuery(it) },
                    placeholder = { Text("Search category or note") },
                    leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Spacer(modifier = Modifier.height(spacing.xs))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                ) {
                    FilterChip(selected = typeFilter == null, onClick = { viewModel.setTypeFilter(null) }, label = { Text("All") })
                    TxType.entries.forEach { t ->
                        FilterChip(
                            selected = typeFilter == t,
                            onClick = { viewModel.setTypeFilter(if (typeFilter == t) null else t) },
                            label = { Text(t.label) }
                        )
                    }
                }
                if (allCategories.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        FilterChip(
                            selected = categoryFilter == null,
                            onClick = { viewModel.setCategoryFilter(null) },
                            label = { Text("All Categories") }
                        )
                        allCategories.forEach { cat ->
                            FilterChip(
                                selected = categoryFilter == cat,
                                onClick = { viewModel.setCategoryFilter(if (categoryFilter == cat) null else cat) },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
            }

            if (filteredTxs.isEmpty()) {
                item(key = "empty_txs") {
                    EmptyStateView(
                        icon = Icons.Default.AccountBalanceWallet,
                        title = "No transactions found",
                        message = "Record an income, expense, or account transfer to start tracking.",
                        actionLabel = "Add Transaction",
                        onAction = { showAddTxDialog = true }
                    )
                }
            } else {
                items(filteredTxs, key = { "tx_${it.id}" }) { tx ->
                    TransactionRowCard(
                        tx = tx,
                        accountNames = accountNames,
                        onEdit = { editingTransaction = tx },
                        onDelete = { viewModel.deleteTransaction(tx) }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(72.dp))
            }
        }
    }

    if (showAddTxDialog) {
        AddTransactionDialog(
            accounts = activeAccounts,
            categories = allCategories,
            onDismiss = { showAddTxDialog = false },
            onSave = { type, amountPaise, accountId, toAccountId, category, date, note ->
                if (viewModel.addTransaction(type, amountPaise, accountId, toAccountId, category, date, note)) {
                    showAddTxDialog = false
                }
            }
        )
    }

    editingTransaction?.let { transaction ->
        EditTransactionDialog(
            transaction = transaction,
            accounts = activeAccounts,
            categories = allCategories,
            onDismiss = { editingTransaction = null },
            onSave = { amountPaise, accountId, toAccountId, category, date, note ->
                if (viewModel.updateTransaction(transaction, amountPaise, accountId, toAccountId, category, date, note)) {
                    editingTransaction = null
                }
            }
        )
    }

    if (showAddAccountDialog) {
        AddAccountDialog(
            onDismiss = { showAddAccountDialog = false },
            onSave = { name, type, opening ->
                viewModel.addAccount(name, type, opening)
                showAddAccountDialog = false
            }
        )
    }

    if (showAddBudgetDialog) {
        AddBudgetDialog(
            categories = allCategories,
            onDismiss = { showAddBudgetDialog = false },
            onSave = { category, limitPaise, period ->
                viewModel.addCategoryBudget(category, limitPaise, period)
                showAddBudgetDialog = false
            }
        )
    }

    if (showAddRecurringDialog) {
        AddRecurringDialog(
            accounts = activeAccounts,
            categories = allCategories,
            onDismiss = { showAddRecurringDialog = false },
            onSave = { type, amountPaise, accountId, toAccountId, category, nextDueDate, frequency, note ->
                viewModel.addRecurringTransaction(type, amountPaise, accountId, toAccountId, category, nextDueDate, frequency, note)
                showAddRecurringDialog = false
            }
        )
    }

    if (showAddPersonDialog) {
        AddPersonDialog(
            onDismiss = { showAddPersonDialog = false },
            onSave = { name, note ->
                viewModel.addPerson(name, note)
                showAddPersonDialog = false
            }
        )
    }

    if (showAddGoalDialog) {
        AddSavingsGoalDialog(
            onDismiss = { showAddGoalDialog = false },
            onSave = { name, targetPaise, deadline ->
                viewModel.addSavingsGoal(name, targetPaise, deadline)
                showAddGoalDialog = false
            }
        )
    }
}

@Composable
private fun TransactionRowCard(
    tx: TransactionEntity,
    accountNames: Map<Long, String>,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val color = when (tx.type) {
        TxType.INCOME -> StudentTheme.colors.income
        TxType.EXPENSE -> StudentTheme.colors.expense
        TxType.TRANSFER -> StudentTheme.colors.transfer
    }
    val prefix = when (tx.type) {
        TxType.INCOME -> "+"
        TxType.EXPENSE -> "-"
        TxType.TRANSFER -> ""
    }
    val subtitle = if (tx.type == TxType.TRANSFER) {
        "${accountNames[tx.accountId] ?: "Account"} → ${accountNames[tx.toAccountId] ?: "Account"} • ${tx.date}"
    } else {
        "${accountNames[tx.accountId] ?: "Account"} • ${tx.date}"
    }

    StudentCard {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(StudentTheme.spacing.md),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(tx.category, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                if (!tx.note.isNullOrBlank()) {
                    Text(tx.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                StudentMoneyText(
                    text = "$prefix${Money(tx.amountPaise).format()}",
                    color = color,
                    style = MaterialTheme.typography.titleMedium
                )
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Transaction")
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete Transaction", tint = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}

@Composable
private fun EditTransactionDialog(
    transaction: TransactionEntity,
    accounts: List<AccountEntity>,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (Long, Long, Long?, String, String, String?) -> Unit
) {
    var amountText by remember(transaction.id) { mutableStateOf((transaction.amountPaise / 100.0).toString()) }
    var accountId by remember(transaction.id) { mutableStateOf(transaction.accountId) }
    var toAccountId by remember(transaction.id) { mutableStateOf(transaction.toAccountId) }
    var category by remember(transaction.id) { mutableStateOf(transaction.category) }
    var date by remember(transaction.id) { mutableStateOf(transaction.date) }
    var note by remember(transaction.id) { mutableStateOf(transaction.note.orEmpty()) }
    val parsed = remember(amountText) { Money.tryParse(amountText) }
    val valid = parsed != null && parsed.isPositive &&
        (transaction.type != TxType.TRANSFER || (toAccountId != null && toAccountId != accountId))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Edit Transaction") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(if (transaction.type == TxType.TRANSFER) "From Account" else "Account", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    accounts.forEach { account ->
                        FilterChip(
                            selected = accountId == account.id,
                            onClick = { accountId = account.id },
                            label = { Text(account.name) }
                        )
                    }
                }
                if (transaction.type == TxType.TRANSFER) {
                    Text("To Account", style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accounts.forEach { account ->
                            FilterChip(
                                selected = toAccountId == account.id,
                                onClick = { toAccountId = account.id },
                                label = { Text(account.name) }
                            )
                        }
                    }
                } else {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    parsed?.paise?.let {
                        onSave(it, accountId, toAccountId, category, date, note)
                    }
                },
                enabled = valid
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddBudgetDialog(
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (String, Long, BudgetPeriod) -> Unit
) {
    var category by remember { mutableStateOf(categories.firstOrNull { it != "TRANSFER" } ?: "FOOD") }
    var limitText by remember { mutableStateOf("") }
    var period by remember { mutableStateOf(BudgetPeriod.MONTHLY) }
    val parsed = remember(limitText) { Money.tryParse(limitText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Category Budget") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = limitText,
                    onValueChange = { limitText = it },
                    label = { Text("Limit (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    BudgetPeriod.entries.forEach { item ->
                        FilterChip(
                            selected = period == item,
                            onClick = { period = item },
                            label = { Text(item.label) }
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { parsed?.paise?.let { onSave(category.trim(), it, period) } },
                enabled = category.isNotBlank() && parsed != null && parsed.isPositive
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddRecurringDialog(
    accounts: List<AccountEntity>,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (TxType, Long, Long, Long?, String, String, RecurrenceFrequency, String?) -> Unit
) {
    var type by remember { mutableStateOf(TxType.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var accountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id ?: 1L) }
    var toAccountId by remember(accounts) { mutableStateOf(accounts.getOrNull(1)?.id) }
    var category by remember { mutableStateOf(categories.firstOrNull { it != "TRANSFER" } ?: "FOOD") }
    var date by remember { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    var frequency by remember { mutableStateOf(RecurrenceFrequency.MONTHLY) }
    var note by remember { mutableStateOf("") }
    val parsed = remember(amountText) { Money.tryParse(amountText) }
    val valid = parsed != null && parsed.isPositive &&
        accounts.isNotEmpty() &&
        (type != TxType.TRANSFER || (toAccountId != null && toAccountId != accountId))

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Recurring Transaction") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    TxType.entries.forEach { item ->
                        FilterChip(
                            selected = type == item,
                            onClick = { type = item },
                            label = { Text(item.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("From / Account", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    accounts.forEach { account ->
                        FilterChip(
                            selected = accountId == account.id,
                            onClick = { accountId = account.id },
                            label = { Text(account.name) }
                        )
                    }
                }
                if (type == TxType.TRANSFER) {
                    Text("To Account", style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accounts.forEach { account ->
                            FilterChip(
                                selected = toAccountId == account.id,
                                onClick = { toAccountId = account.id },
                                label = { Text(account.name) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = category,
                    onValueChange = { category = it },
                    label = { Text("Category") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Next Due Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RecurrenceFrequency.entries.forEach { item ->
                        FilterChip(
                            selected = frequency == item,
                            onClick = { frequency = item },
                            label = { Text(item.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    parsed?.paise?.let {
                        onSave(type, it, accountId, if (type == TxType.TRANSFER) toAccountId else null, category, date, frequency, note)
                    }
                },
                enabled = valid
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddPersonDialog(
    onDismiss: () -> Unit,
    onSave: (String, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var note by remember { mutableStateOf("") }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Person") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(name, note) },
                enabled = name.isNotBlank()
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddSavingsGoalDialog(
    onDismiss: () -> Unit,
    onSave: (String, Long, String?) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var targetText by remember { mutableStateOf("") }
    var deadline by remember { mutableStateOf("") }
    val parsed = remember(targetText) { Money.tryParse(targetText) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Savings Goal") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Goal Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = { Text("Target (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = deadline,
                    onValueChange = { deadline = it },
                    label = { Text("Deadline (Optional, YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    parsed?.paise?.let {
                        onSave(name, it, deadline.trim().ifBlank { null })
                    }
                },
                enabled = name.isNotBlank() && parsed != null && parsed.isPositive
            ) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun AddAccountDialog(
    onDismiss: () -> Unit,
    onSave: (String, AccountType, String) -> Unit
) {
    var name by remember { mutableStateOf("") }
    var type by remember { mutableStateOf(AccountType.BANK) }
    var opening by remember { mutableStateOf("0") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Account") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Account Name (e.g. SBI, UPI Wallet)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AccountType.entries.forEach { accType ->
                        FilterChip(
                            selected = type == accType,
                            onClick = { type = accType },
                            label = { Text(accType.label) }
                        )
                    }
                }
                OutlinedTextField(
                    value = opening,
                    onValueChange = { opening = it },
                    label = { Text("Opening Balance (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(onClick = { onSave(name, type, opening) }, enabled = name.isNotBlank()) {
                Text("Create")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
private fun AddTransactionDialog(
    accounts: List<AccountEntity>,
    categories: List<String>,
    onDismiss: () -> Unit,
    onSave: (TxType, Long, Long, Long?, String, String, String?) -> Unit
) {
    var type by remember { mutableStateOf(TxType.EXPENSE) }
    var amountText by remember { mutableStateOf("") }
    var fromAccountId by remember(accounts) { mutableStateOf(accounts.firstOrNull()?.id ?: 1L) }
    var toAccountId by remember(accounts) {
        mutableStateOf(accounts.getOrNull(1)?.id ?: accounts.firstOrNull()?.id)
    }
    var category by remember { mutableStateOf("FOOD") }
    var date by remember { mutableStateOf(LocalDate.now().toString()) }
    var note by remember { mutableStateOf("") }

    val parsedMoney = remember(amountText) { Money.tryParse(amountText) }
    val validTransfer = type != TxType.TRANSFER || (toAccountId != null && toAccountId != fromAccountId)
    val canSave = parsedMoney != null && parsedMoney.isPositive && accounts.isNotEmpty() && validTransfer

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Transaction") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    TxType.entries.forEachIndexed { idx, txType ->
                        SegmentedButton(
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = TxType.entries.size),
                            selected = type == txType,
                            onClick = {
                                type = txType
                                if (txType == TxType.INCOME && category == "FOOD") category = "ALLOWANCE"
                                if (txType == TxType.EXPENSE && category == "ALLOWANCE") category = "FOOD"
                            }
                        ) {
                            Text(txType.label, maxLines = 1)
                        }
                    }
                }
                OutlinedTextField(
                    value = amountText,
                    onValueChange = { amountText = it },
                    label = { Text("Amount (₹)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(if (type == TxType.TRANSFER) "From Account" else "Account", style = MaterialTheme.typography.labelSmall)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    accounts.forEach { acc ->
                        FilterChip(
                            selected = fromAccountId == acc.id,
                            onClick = { fromAccountId = acc.id },
                            label = { Text(acc.name) }
                        )
                    }
                }
                if (type == TxType.TRANSFER) {
                    Text("To Account", style = MaterialTheme.typography.labelSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        accounts.forEach { acc ->
                            FilterChip(
                                selected = toAccountId == acc.id,
                                onClick = { toAccountId = acc.id },
                                label = { Text(acc.name) }
                            )
                        }
                    }
                    if (!validTransfer) {
                        Text(
                            "Pick a different destination account.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                    }
                } else {
                    OutlinedTextField(
                        value = category,
                        onValueChange = { category = it },
                        label = { Text("Category (type custom or pick below)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        categories.take(8).forEach { cat ->
                            FilterChip(
                                selected = category == cat,
                                onClick = { category = cat },
                                label = { Text(cat) }
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = note,
                    onValueChange = { note = it },
                    label = { Text("Note (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val paise = parsedMoney?.paise ?: return@TextButton
                    onSave(type, paise, fromAccountId, toAccountId, category, date.trim(), note)
                },
                enabled = canSave
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
