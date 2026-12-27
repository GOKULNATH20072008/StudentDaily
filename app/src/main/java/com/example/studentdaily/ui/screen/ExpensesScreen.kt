package com.example.studentdaily.ui.screen

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studentdaily.data.model.ExpenseEntity
import com.example.studentdaily.ui.components.EditExpenseDialog
import com.example.studentdaily.ui.components.ExpenseItem
import com.example.studentdaily.ui.viewmodel.ExpenseViewModel
import java.time.format.DateTimeFormatter
import java.util.*

private val ChartColors = listOf(
    Color(0xFF4F46E5),
    Color(0xFF0EA5E9),
    Color(0xFF10B981),
    Color(0xFFF59E0B),
    Color(0xFFEF4444),
    Color(0xFF8B5CF6),
    Color(0xFFEC4899),
    Color(0xFF14B8A6)
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpensesScreen(
    viewModel: ExpenseViewModel,
    onAddExpense: () -> Unit
) {
    val selectedMonth by viewModel.selectedMonth.collectAsStateWithLifecycle()
    val selectedMonthExpenses by viewModel.selectedMonthExpenses.collectAsStateWithLifecycle()
    val selectedMonthTotal by viewModel.selectedMonthTotal.collectAsStateWithLifecycle()
    val selectedMonthByCategory by viewModel.selectedMonthByCategory.collectAsStateWithLifecycle()
    val monthlyLimit by viewModel.monthlyLimit.collectAsStateWithLifecycle()
    val allCategories by viewModel.allCategories.collectAsStateWithLifecycle()
    
    var selectedCategory by remember { mutableStateOf<String?>(null) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Expenses") },
                actions = {
                    IconButton(onClick = onAddExpense) {
                        Icon(Icons.Default.Add, contentDescription = "Add Expense")
                    }
                },
                windowInsets = TopAppBarDefaults.windowInsets
            )
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Section 1: Monthly Report Selector & Summary
            item {
                Spacer(modifier = Modifier.height(8.dp))
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { viewModel.previousMonth() }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowLeft, contentDescription = "Previous Month")
                            }
                            Text(
                                text = selectedMonth.format(monthFormatter),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            IconButton(onClick = { viewModel.nextMonth() }) {
                                Icon(Icons.AutoMirrored.Filled.KeyboardArrowRight, contentDescription = "Next Month")
                            }
                        }

                        Text(
                            text = String.format(Locale.getDefault(), "₹%.2f", selectedMonthTotal),
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.Bold
                        )

                        if (monthlyLimit > 0.0) {
                            val ratio = (selectedMonthTotal / monthlyLimit).toFloat().coerceIn(0f, 1f)
                            val pct = (selectedMonthTotal / monthlyLimit) * 100.0
                            Text(
                                text = String.format(
                                    Locale.getDefault(),
                                    "Monthly limit: ₹%.0f (%.0f%% used)",
                                    monthlyLimit,
                                    pct
                                ),
                                style = MaterialTheme.typography.bodySmall
                            )
                            LinearProgressIndicator(
                                progress = { ratio },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp),
                                color = if (selectedMonthTotal > monthlyLimit) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                strokeCap = StrokeCap.Round
                            )
                        } else {
                            Text(
                                text = "${selectedMonthExpenses.size} transaction(s) this month",
                                style = MaterialTheme.typography.bodySmall
                            )
                        }
                    }
                }
            }

            // Section 2: Spending Chart (Donut Breakdown)
            item {
                Text("Spending Chart", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Spacer(modifier = Modifier.height(8.dp))
                
                if (selectedMonthByCategory.isEmpty()) {
                    Text(
                        "No expenses recorded for ${selectedMonth.format(monthFormatter)}.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.outline
                    )
                } else {
                    val entries = selectedMonthByCategory.entries.sortedByDescending { it.value }
                    val totalSpend = entries.sumOf { it.value }

                    Card(modifier = Modifier.fillMaxWidth()) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(16.dp)
                        ) {
                            Canvas(modifier = Modifier.size(110.dp)) {
                                var startAngle = -90f
                                val strokeWidth = 22.dp.toPx()
                                entries.forEachIndexed { idx, (_, amount) ->
                                    val sweep = if (totalSpend > 0) ((amount / totalSpend) * 360f).toFloat() else 0f
                                    drawArc(
                                        color = ChartColors[idx % ChartColors.size],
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
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                entries.forEachIndexed { idx, (category, amount) ->
                                    val share = if (totalSpend > 0) (amount / totalSpend) * 100.0 else 0.0
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Box(
                                                modifier = Modifier
                                                    .size(10.dp)
                                                    .clip(CircleShape)
                                                    .background(ChartColors[idx % ChartColors.size])
                                            )
                                            Text(
                                                text = category,
                                                style = MaterialTheme.typography.labelMedium,
                                                maxLines = 1
                                            )
                                        }
                                        Text(
                                            text = String.format(Locale.getDefault(), "₹%.0f (%.0f%%)", amount, share),
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Section 3: Expense History
            item {
                Spacer(modifier = Modifier.height(4.dp))
                Text("History", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                
                // Filter Chips
                Row(
                    modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = selectedCategory == null,
                        onClick = { selectedCategory = null },
                        label = { Text("All") }
                    )
                    allCategories.forEach { category ->
                        FilterChip(
                            selected = selectedCategory == category,
                            onClick = { selectedCategory = category },
                            label = { Text(category) }
                        )
                    }
                }
            }

            val filteredExpenses = if (selectedCategory == null) {
                selectedMonthExpenses
            } else {
                selectedMonthExpenses.filter { it.category == selectedCategory }
            }

            if (filteredExpenses.isEmpty()) {
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("No expenses found.", color = MaterialTheme.colorScheme.outline)
                        Button(onClick = onAddExpense) {
                            Text("Log your first expense")
                        }
                    }
                }
            } else {
                items(filteredExpenses, key = { "expense_${it.id}" }) { expense ->
                    ExpenseItem(
                        expense = expense,
                        onEdit = { editingExpense = expense }
                    )
                }
            }
            
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }

    editingExpense?.let { entity ->
        EditExpenseDialog(
            expenseEntity = entity,
            onDismiss = { editingExpense = null },
            onUpdate = { viewModel.updateExpense(it) },
            onDelete = { viewModel.deleteExpense(it) }
        )
    }
}
