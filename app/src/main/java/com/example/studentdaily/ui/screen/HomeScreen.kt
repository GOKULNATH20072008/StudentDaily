package com.example.studentdaily.ui.screen

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.automirrored.filled.List
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.ShoppingCart
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studentdaily.data.model.ClassEntity
import com.example.studentdaily.data.model.DayOfWeek
import com.example.studentdaily.data.model.ExpenseEntity
import com.example.studentdaily.data.model.MealType
import com.example.studentdaily.data.model.MenuEntity
import com.example.studentdaily.data.AppClock
import com.example.studentdaily.ui.NavRoutes
import com.example.studentdaily.ui.components.*
import com.example.studentdaily.ui.theme.StudentTheme
import com.example.studentdaily.ui.viewmodel.AttendanceViewModel
import com.example.studentdaily.ui.viewmodel.ExpenseViewModel
import com.example.studentdaily.ui.viewmodel.MessViewModel
import com.example.studentdaily.ui.viewmodel.PlannerViewModel
import com.example.studentdaily.ui.viewmodel.SettingsViewModel
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    attendanceViewModel: AttendanceViewModel,
    messViewModel: MessViewModel,
    expenseViewModel: ExpenseViewModel,
    settingsViewModel: SettingsViewModel,
    plannerViewModel: PlannerViewModel,
    onNavigate: (String) -> Unit
) {
    val today by AppClock.currentDate.collectAsStateWithLifecycle()
    val dateString = today.format(DateTimeFormatter.ofPattern("MMMM d, yyyy"))
    val dayString = today.dayOfWeek.getDisplayName(TextStyle.FULL, Locale.getDefault())

    val classes by attendanceViewModel.todayClasses.collectAsStateWithLifecycle()
    val menuItems by messViewModel.todayMenu.collectAsStateWithLifecycle()
    val todayExpenses by expenseViewModel.todayExpenses.collectAsStateWithLifecycle()
    val budgetStats by expenseViewModel.budgetStats.collectAsStateWithLifecycle()
    val upcomingTasks by plannerViewModel.upcomingTasks.collectAsStateWithLifecycle()
    val upcomingExams by plannerViewModel.upcomingExams.collectAsStateWithLifecycle()
    val targetAttendance by attendanceViewModel.targetAttendancePercent.collectAsStateWithLifecycle()

    val nextClass by attendanceViewModel.nextClass.collectAsStateWithLifecycle()
    val settings by settingsViewModel.settings.collectAsStateWithLifecycle()
    val showUpcomingCard by settingsViewModel.showUpcomingCard.collectAsStateWithLifecycle()
    val showMessCard by settingsViewModel.showMessCard.collectAsStateWithLifecycle()
    val showExpensesCard by settingsViewModel.showExpensesCard.collectAsStateWithLifecycle()
    val showTodayClassesCard by settingsViewModel.showTodayClassesCard.collectAsStateWithLifecycle()
    val showQuickActionsCard by settingsViewModel.showQuickActionsCard.collectAsStateWithLifecycle()

    val allStats by attendanceViewModel.allAttendanceStats.collectAsStateWithLifecycle()
    val todayAttendance by attendanceViewModel.todayAttendance.collectAsStateWithLifecycle()

    var showAddMenu by remember { mutableStateOf(false) }
    var editingClass by remember { mutableStateOf<ClassEntity?>(null) }
    var editingMenuData by remember { mutableStateOf<Pair<List<MenuEntity>, Pair<DayOfWeek, MealType>>?>(null) }
    var editingExpense by remember { mutableStateOf<ExpenseEntity?>(null) }

    val totalPresent = remember(allStats) { allStats.values.sumOf { it.presentCount } }
    val totalConducted = remember(allStats) { allStats.values.sumOf { it.totalCount } }
    val overallAttendancePct = remember(totalPresent, totalConducted) {
        if (totalConducted == 0) null else (totalPresent.toDouble() / totalConducted) * 100.0
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(dayString, style = MaterialTheme.typography.titleLarge)
                        Text(
                            dateString,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                },
                actions = {
                    IconButton(onClick = { onNavigate(NavRoutes.Settings.route) }) {
                        Icon(Icons.Default.Settings, contentDescription = "Settings")
                    }
                },
                windowInsets = TopAppBarDefaults.windowInsets
            )
        },
        floatingActionButton = {
            Box {
                FloatingActionButton(
                    onClick = { showAddMenu = true },
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary
                ) {
                    Icon(Icons.Filled.Add, "Quick Add")
                }
                DropdownMenu(
                    expanded = showAddMenu,
                    onDismissRequest = { showAddMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Add Class") },
                        onClick = {
                            showAddMenu = false
                            onNavigate(NavRoutes.AddClass.route)
                        },
                        leadingIcon = { Icon(Icons.Default.DateRange, null) }
                    )
                    DropdownMenuItem(
                        text = { Text("Add Menu") },
                        onClick = {
                            showAddMenu = false
                            onNavigate(NavRoutes.AddMenu.route)
                        },
                        leadingIcon = { Icon(Icons.AutoMirrored.Filled.List, null) }
                    )
                    DropdownMenuItem(
                        text = { Text("Add Expense") },
                        onClick = {
                            showAddMenu = false
                            onNavigate(NavRoutes.AddExpense.route)
                        },
                        leadingIcon = { Icon(Icons.Default.ShoppingCart, null) }
                    )
                }
            }
        }
    ) { padding ->
        val spacing = StudentTheme.spacing
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = spacing.lg),
            verticalArrangement = Arrangement.spacedBy(spacing.md)
        ) {
            // Smart Daily Dashboard & Quick Actions
            item(key = "summary_section") {
                Spacer(modifier = Modifier.height(spacing.xs))

                val pendingTaskCount = upcomingTasks.count { !it.isCompleted }
                val spentToday = todayExpenses.sumOf { it.amount }
                StudentCard {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(spacing.lg),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${classes.size}", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Classes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            val attColor = when {
                                overallAttendancePct == null -> MaterialTheme.colorScheme.onSurface
                                overallAttendancePct >= targetAttendance -> StudentTheme.colors.safeAttendance
                                else -> StudentTheme.colors.dangerAttendance
                            }
                            Text(
                                text = overallAttendancePct?.let { String.format(Locale.getDefault(), "%.0f%%", it) } ?: "—",
                                style = MaterialTheme.typography.titleLarge,
                                fontWeight = FontWeight.Bold,
                                color = attColor
                            )
                            Text("Attendance", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$pendingTaskCount", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                            Text("Tasks", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            StudentMoneyText(
                                text = "₹${String.format(Locale.getDefault(), "%.0f", spentToday)}",
                                style = MaterialTheme.typography.titleLarge,
                                color = if (spentToday > 0) StudentTheme.colors.expense else MaterialTheme.colorScheme.onSurface
                            )
                            Text("Today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                if (nextClass != null || (settings != null && settings!!.dailyLimitEnabled)) {
                    Spacer(modifier = Modifier.height(spacing.md))
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(spacing.sm)) {
                        if (nextClass != null) {
                            StudentCard(modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(spacing.md)) {
                                    Text("Next Class", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(nextClass!!.subjectName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, maxLines = 1)
                                    Text(nextClass!!.startTime, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.secondary)
                                }
                            }
                        }

                        if (settings != null && settings!!.dailyLimitEnabled) {
                            val percent = if (settings!!.dailyLimit > 0) (spentToday / settings!!.dailyLimit) * 100 else 0.0
                            StudentCard(modifier = Modifier.weight(1f)) {
                                Column(modifier = Modifier.padding(spacing.md)) {
                                    Text("Daily Budget", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    StudentMoneyText(
                                        text = "₹${String.format(Locale.getDefault(), "%.0f", spentToday)} / ₹${String.format(Locale.getDefault(), "%.0f", settings!!.dailyLimit)}",
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    Text(
                                        "${String.format(Locale.getDefault(), "%.0f", percent)}% used",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (percent >= 100) StudentTheme.colors.expense else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }
                }

                // Upcoming Tasks & Exams Snapshot
                val topTasks = upcomingTasks.filter { !it.isCompleted }.take(3)
                val nextExam = upcomingExams.firstOrNull()
                if (showUpcomingCard && (topTasks.isNotEmpty() || nextExam != null)) {
                    Spacer(modifier = Modifier.height(spacing.md))
                    StudentCard {
                        Column(modifier = Modifier.padding(spacing.md), verticalArrangement = Arrangement.spacedBy(spacing.xs)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text("Upcoming", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                TextButton(onClick = { onNavigate(NavRoutes.Planner.createRoute("tasks")) }) {
                                    Text("View All")
                                }
                            }
                            if (nextExam != null) {
                                val daysLeft = try {
                                    ChronoUnit.DAYS.between(today, LocalDate.parse(nextExam.examDate))
                                } catch (_: Exception) { null }
                                val countdownText = when {
                                    daysLeft == null -> nextExam.examDate
                                    daysLeft == 0L -> "Today"
                                    daysLeft == 1L -> "Tomorrow"
                                    else -> "In $daysLeft days"
                                }
                                Text(
                                    text = "Next Exam: ${nextExam.subjectName} ($countdownText)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                            topTasks.forEach { task ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("• ${task.title}", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1)
                                    Text(task.dueDate, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }

                // Quick Actions Bar
                if (showQuickActionsCard) {
                    Spacer(modifier = Modifier.height(spacing.md))
                    SectionHeader(title = "Quick Actions")
                    Spacer(modifier = Modifier.height(spacing.xs))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(spacing.sm)
                    ) {
                        FilledTonalButton(
                            onClick = { onNavigate(NavRoutes.Planner.createRoute("daily")) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = spacing.xs, vertical = spacing.sm)
                        ) {
                            Text("Attendance", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { onNavigate(NavRoutes.Planner.createRoute("tasks")) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.sm)
                        ) {
                            Text("Tasks", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { onNavigate(NavRoutes.AddExpense.route) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.sm)
                        ) {
                            Text("Expense", maxLines = 1)
                        }
                        FilledTonalButton(
                            onClick = { onNavigate(NavRoutes.Academic.route) },
                            modifier = Modifier.weight(1f),
                            contentPadding = PaddingValues(horizontal = spacing.sm, vertical = spacing.sm)
                        ) {
                            Text("GPA", maxLines = 1)
                        }
                    }
                }
            }

            // Section 1: Today's Classes
            if (showTodayClassesCard) {
                item(key = "classes_header") {
                    Spacer(modifier = Modifier.height(spacing.xs))
                    SectionHeader(
                        title = "Today's Classes",
                        actionLabel = if (classes.isEmpty()) "Add Class" else "Planner",
                        onActionClick = {
                            if (classes.isEmpty()) onNavigate(NavRoutes.AddClass.route)
                            else onNavigate(NavRoutes.Planner.createRoute("daily"))
                        }
                    )
                    if (classes.isEmpty()) {
                        EmptyStateView(
                            icon = Icons.Default.DateRange,
                            title = "No classes today",
                            message = "Enjoy your free day or add a class to your timetable."
                        )
                    }
                }

                items(classes, key = { "class_${it.id}" }) { classEntity ->
                    ClassAttendanceItem(
                        classEntity = classEntity,
                        stats = allStats[classEntity.id],
                        currentStatus = todayAttendance[classEntity.id],
                        onMarkAttendance = { attendanceViewModel.markAttendance(classEntity.id, it) },
                        onEdit = { editingClass = classEntity }
                    )
                }
            }

            // Section 2: Mess Menu
            if (showMessCard) {
                item(key = "mess_header") {
                    Spacer(modifier = Modifier.height(spacing.xs))
                    SectionHeader(
                        title = "Mess Menu",
                        actionLabel = if (menuItems.isEmpty()) "Set Up" else "Full Week",
                        onActionClick = {
                            if (menuItems.isEmpty()) onNavigate(NavRoutes.WeekMenuForm.route)
                            else onNavigate(NavRoutes.Mess.route)
                        }
                    )
                }

                items(MealType.entries, key = { "meal_${it.name}" }) { mealType ->
                    val menus = menuItems.filter { it.mealType == mealType }
                    MealCard(
                        mealType = mealType,
                        menus = menus,
                        onEdit = { editingMenuData = it to (DayOfWeek.valueOf(today.dayOfWeek.name.substring(0, 3).uppercase()) to mealType) }
                    )
                }
            }

            // Section 3: Expenses
            if (showExpensesCard) {
                item(key = "expenses_header") {
                    Spacer(modifier = Modifier.height(spacing.xs))
                    SectionHeader(
                        title = "Expenses",
                        actionLabel = "Reports",
                        onActionClick = { onNavigate(NavRoutes.Expenses.route) }
                    )
                    Spacer(modifier = Modifier.height(spacing.sm))

                    val stats = budgetStats
                    StudentCard {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(spacing.lg),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Monthly Spent", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                StudentMoneyText(
                                    text = "₹${String.format(Locale.getDefault(), "%.2f", stats.spentThisMonth)}",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = if (stats.spentThisMonth > 0) StudentTheme.colors.expense else MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    "Avg ₹${String.format(Locale.getDefault(), "%.0f", stats.spentPerDay)}/day",
                                    style = MaterialTheme.typography.bodySmall,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    "${stats.daysRemaining} days left",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    if (todayExpenses.isEmpty()) {
                        TextButton(onClick = { onNavigate(NavRoutes.AddExpense.route) }) {
                            Text("+ Log an expense")
                        }
                    }
                }

                items(todayExpenses, key = { "expense_${it.id}" }) { expense ->
                    ExpenseItem(
                        expense = expense,
                        onEdit = { editingExpense = expense }
                    )
                }
            }

            item(key = "bottom_spacer") {
                Spacer(modifier = Modifier.height(spacing.lg))
            }
        }
    }

    // Edit Dialogs
    editingClass?.let { entity ->
        EditClassDialog(
            classEntity = entity,
            onDismiss = { editingClass = null },
            onUpdate = { attendanceViewModel.updateClass(it) },
            onDelete = { attendanceViewModel.deleteClass(it) }
        )
    }

    editingMenuData?.let { data ->
        val entities = data.first
        val fallback = data.second
        MultiDishEditDialog(
            dishes = entities,
            initialDay = fallback.first,
            initialMeal = fallback.second,
            onDismiss = { editingMenuData = null },
            onSaveNewDish = { day, type, text -> messViewModel.saveMenu(day, type, text) },
            onUpdateDish = { messViewModel.updateMenu(it) },
            onDeleteDish = { messViewModel.deleteMenu(it) }
        )
    }

    editingExpense?.let { entity ->
        EditExpenseDialog(
            expenseEntity = entity,
            onDismiss = { editingExpense = null },
            onUpdate = { expenseViewModel.updateExpense(it) },
            onDelete = { expenseViewModel.deleteExpense(it) }
        )
    }
}
