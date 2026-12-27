package com.example.studentdaily.ui.screen

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.studentdaily.data.calculateMonthlyAttendance
import com.example.studentdaily.data.calculateAttendanceStreak
import com.example.studentdaily.data.model.AttendanceStatus
import com.example.studentdaily.data.model.ClassEntity
import com.example.studentdaily.data.model.DayOfWeek
import com.example.studentdaily.data.model.ExamEntity
import com.example.studentdaily.data.model.TaskEntity
import com.example.studentdaily.data.model.TaskPriority
import com.example.studentdaily.ui.components.ClassAttendanceItem
import com.example.studentdaily.ui.components.EditClassDialog
import com.example.studentdaily.ui.components.isColorDark
import com.example.studentdaily.ui.components.EmptyStateView
import com.example.studentdaily.ui.viewmodel.AttendanceStats
import com.example.studentdaily.ui.viewmodel.AttendanceViewModel
import com.example.studentdaily.ui.viewmodel.PlannerViewModel
import com.example.studentdaily.ui.theme.StudentTheme
import java.time.LocalDate
import java.time.LocalTime
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs

enum class PlannerMode {
    Timetable, Weekly, Daily, Calendar, Tasks, Exams
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlannerScreen(
    viewModel: AttendanceViewModel,
    plannerViewModel: PlannerViewModel,
    initialMode: String? = null,
    onAddClass: () -> Unit
) {
    val classes by viewModel.allClasses.collectAsStateWithLifecycle()
    val allStats by viewModel.allAttendanceStats.collectAsStateWithLifecycle()
    val targetPercent by viewModel.targetAttendancePercent.collectAsStateWithLifecycle()
    val allTasks by plannerViewModel.allTasks.collectAsStateWithLifecycle()
    val allExams by plannerViewModel.allExams.collectAsStateWithLifecycle()
    
    var mode by remember { 
        mutableStateOf(
            when(initialMode?.lowercase()) {
                "timetable" -> PlannerMode.Timetable
                "daily" -> PlannerMode.Daily
                "calendar" -> PlannerMode.Calendar
                "tasks" -> PlannerMode.Tasks
                "exams" -> PlannerMode.Exams
                else -> PlannerMode.Weekly
            }
        ) 
    }
    var editingClass by remember { mutableStateOf<ClassEntity?>(null) }
    var historyClass by remember { mutableStateOf<ClassEntity?>(null) }
    var showAddTaskDialog by remember { mutableStateOf(false) }
    var showAddExamDialog by remember { mutableStateOf(false) }
    
    // For Daily mode
    var selectedDay by remember {
        val today = LocalDate.now().dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase()
        mutableStateOf(try { DayOfWeek.valueOf(today) } catch (_: Exception) { DayOfWeek.MON })
    }
    var selectedCalendarDate by remember { mutableStateOf(LocalDate.now()) }
    var calendarMonth by remember { mutableStateOf(YearMonth.now()) }

    Scaffold(
        topBar = {
            Column {
                TopAppBar(
                    title = { Text("Planner") },
                    actions = {
                        IconButton(onClick = {
                            when (mode) {
                                PlannerMode.Tasks, PlannerMode.Calendar -> showAddTaskDialog = true
                                PlannerMode.Exams -> showAddExamDialog = true
                                else -> onAddClass()
                            }
                        }) {
                            Icon(
                                Icons.Default.Add,
                                contentDescription = when (mode) {
                                    PlannerMode.Tasks, PlannerMode.Calendar -> "Add Task"
                                    PlannerMode.Exams -> "Add Exam"
                                    else -> "Add Class"
                                }
                            )
                        }
                    },
                    windowInsets = TopAppBarDefaults.windowInsets
                )
                
                SecondaryScrollableTabRow(
                    selectedTabIndex = mode.ordinal,
                    edgePadding = 12.dp,
                    containerColor = Color.Transparent,
                    divider = {}
                ) {
                    PlannerMode.entries.forEach { plannerMode ->
                        Tab(
                            selected = mode == plannerMode,
                            onClick = { mode = plannerMode },
                            text = { Text(plannerMode.name) }
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            when (mode) {
                PlannerMode.Timetable -> {
                    TimetableView(
                        classes = classes,
                        onEdit = { editingClass = it }
                    )
                }
                PlannerMode.Weekly -> {
                    WeeklyListView(
                        classes = classes,
                        allStats = allStats,
                        targetPercent = targetPercent,
                        onTargetChanged = { viewModel.setTargetAttendancePercent(it) },
                        onAddClass = onAddClass,
                        onEdit = { editingClass = it },
                        onViewHistory = { historyClass = it },
                        viewModel = viewModel
                    )
                }
                PlannerMode.Daily -> {
                    DailyView(
                        classes = classes,
                        selectedDay = selectedDay,
                        allStats = allStats,
                        onDaySelected = { selectedDay = it },
                        onAddClass = onAddClass,
                        onEdit = { editingClass = it }
                    )
                }
                PlannerMode.Calendar -> {
                    PlannerCalendarView(
                        tasks = allTasks,
                        exams = allExams,
                        selectedDate = selectedCalendarDate,
                        month = calendarMonth,
                        onDateSelected = { selectedCalendarDate = it },
                        onMonthChanged = { newMonth ->
                            calendarMonth = newMonth
                            if (YearMonth.from(selectedCalendarDate) != newMonth) {
                                selectedCalendarDate = newMonth.atDay(1)
                            }
                        },
                        onAddTask = { showAddTaskDialog = true },
                        onAddExam = { showAddExamDialog = true },
                        onToggleTask = { plannerViewModel.toggleTaskCompletion(it) },
                        onDeleteTask = { plannerViewModel.deleteTask(it) },
                        onDeleteExam = { plannerViewModel.deleteExam(it) }
                    )
                }
                PlannerMode.Tasks -> {
                    TasksTabView(
                        tasks = allTasks,
                        onToggle = { plannerViewModel.toggleTaskCompletion(it) },
                        onDelete = { plannerViewModel.deleteTask(it) },
                        onAddTask = { showAddTaskDialog = true }
                    )
                }
                PlannerMode.Exams -> {
                    ExamsTabView(
                        exams = allExams,
                        onDelete = { plannerViewModel.deleteExam(it) },
                        onAddExam = { showAddExamDialog = true }
                    )
                }
            }
        }
    }

    editingClass?.let { entity ->
        EditClassDialog(
            classEntity = entity,
            onDismiss = { editingClass = null },
            onUpdate = { viewModel.updateClass(it) },
            onDelete = { viewModel.deleteClass(it) }
        )
    }

    historyClass?.let { entity ->
        AttendanceHistoryDialog(
            classEntity = entity,
            stats = allStats[entity.id],
            targetPercent = targetPercent,
            viewModel = viewModel,
            onDismiss = { historyClass = null }
        )
    }

    if (showAddTaskDialog) {
        AddTaskDialog(
            onDismiss = { showAddTaskDialog = false },
            onSave = { title, dueDate, dueTime, priority, notes, reminderEnabled ->
                plannerViewModel.addTask(
                    title = title,
                    dueDate = dueDate,
                    dueTime = dueTime,
                    priority = priority,
                    notes = notes,
                    reminderEnabled = reminderEnabled
                )
                showAddTaskDialog = false
            }
        )
    }

    if (showAddExamDialog) {
        AddExamDialog(
            onDismiss = { showAddExamDialog = false },
            onSave = { subject, date, time, location, totalMarks, reminderEnabled ->
                plannerViewModel.addExam(
                    subjectName = subject,
                    examDate = date,
                    examTime = time,
                    location = location,
                    totalMarks = totalMarks,
                    reminderEnabled = reminderEnabled
                )
                showAddExamDialog = false
            }
        )
    }
}

@Composable
fun WeeklyListView(
    classes: List<ClassEntity>?,
    allStats: Map<Long, AttendanceStats>,
    targetPercent: Double,
    onTargetChanged: (Double) -> Unit,
    onAddClass: () -> Unit,
    onEdit: (ClassEntity) -> Unit,
    onViewHistory: (ClassEntity) -> Unit,
    viewModel: AttendanceViewModel
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "weekly_header") {
            Spacer(modifier = Modifier.height(8.dp))
            Text("Weekly Schedule & Attendance", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(modifier = Modifier.height(8.dp))
            Text("Target Attendance", style = MaterialTheme.typography.labelLarge)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(65.0, 70.0, 75.0, 80.0, 85.0, 90.0).forEach { pct ->
                    FilterChip(
                        selected = targetPercent == pct,
                        onClick = { onTargetChanged(pct) },
                        label = { Text("${pct.toInt()}%") }
                    )
                }
            }
        }

        if (classes == null) {
            item {
                Box(modifier = Modifier.fillMaxWidth(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
        } else if (classes.isEmpty()) {
            item {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                    Text("No classes scheduled.", color = MaterialTheme.colorScheme.outline)
                    Button(onClick = onAddClass) {
                        Text("Add your first class")
                    }
                }
            }
        } else {
            DayOfWeek.entries.forEach { day ->
                val classesForDay = classes.filter { it.dayOfWeek == day }
                if (classesForDay.isNotEmpty()) {
                    item {
                        Text(day.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                    }
                    items(classesForDay, key = { "class_${it.id}" }) { classEntity ->
                        val stats = allStats[classEntity.id]
                        val leaveResult = remember(stats, targetPercent) {
                            viewModel.calculateLeaveMargin(
                                presentCount = stats?.presentCount ?: 0,
                                absentCount = stats?.absentCount ?: 0,
                                targetPercentage = targetPercent
                            )
                        }
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            ClassAttendanceItem(
                                classEntity = classEntity,
                                stats = stats,
                                currentStatus = null,
                                onMarkAttendance = {},
                                onEdit = { onEdit(classEntity) }
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 4.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                val marginText = when {
                                    (stats?.totalCount ?: 0) == 0 -> "No attendance recorded yet"
                                    leaveResult.isSafe -> "Safe: Can skip ${leaveResult.classesCanBunk} class(es)"
                                    else -> "Attend next ${leaveResult.classesToAttend} class(es) to reach ${targetPercent.toInt()}%"
                                }
                                Text(
                                    text = marginText,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (leaveResult.isSafe) StudentTheme.colors.safeAttendance else StudentTheme.colors.dangerAttendance
                                )
                                TextButton(
                                    onClick = { onViewHistory(classEntity) },
                                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                                ) {
                                    Text("History", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
        item(key = "bottom_spacer") { Spacer(modifier = Modifier.height(16.dp)) }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DailyView(
    classes: List<ClassEntity>,
    selectedDay: DayOfWeek,
    allStats: Map<Long, AttendanceStats>,
    onDaySelected: (DayOfWeek) -> Unit,
    onAddClass: () -> Unit,
    onEdit: (ClassEntity) -> Unit
) {
    val classesForDay = remember(classes, selectedDay) {
        classes.filter { it.dayOfWeek == selectedDay }
            .sortedBy { it.startTime }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        SecondaryScrollableTabRow(
            selectedTabIndex = selectedDay.ordinal,
            edgePadding = 16.dp,
            containerColor = Color.Transparent,
            divider = {}
        ) {
            DayOfWeek.entries.forEach { day ->
                Tab(
                    selected = selectedDay == day,
                    onClick = { onDaySelected(day) },
                    text = { Text(day.name) }
                )
            }
        }

        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item { Spacer(modifier = Modifier.height(16.dp)) }

            if (classesForDay.isEmpty()) {
                item {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth()) {
                        Text("No classes scheduled for ${selectedDay.name}.", color = MaterialTheme.colorScheme.outline)
                        TextButton(onClick = onAddClass) {
                            Text("+ Add a class")
                        }
                    }
                }
            } else {
                items(classesForDay, key = { "daily_class_${it.id}" }) { classEntity ->
                    ClassAttendanceItem(
                        classEntity = classEntity,
                        stats = allStats[classEntity.id],
                        currentStatus = null,
                        onMarkAttendance = {},
                        onEdit = { onEdit(classEntity) }
                    )
                }
            }
            item { Spacer(modifier = Modifier.height(16.dp)) }
        }
    }
}

@Composable
fun TimetableView(
    classes: List<ClassEntity>,
    onEdit: (ClassEntity) -> Unit
) {
    val horizontalScrollState = rememberScrollState()
    val verticalScrollState = rememberScrollState()
    
    val timeFormatter = DateTimeFormatter.ofPattern("HH:mm")
    
    // Determine the time range (start and end hour)
    val startHour = remember(classes) {
        classes.minOfOrNull { 
            try { LocalTime.parse(it.startTime, timeFormatter).hour } catch(_: Exception) { 9 }
        }?.coerceAtMost(8) ?: 8
    }
    val endHour = remember(classes) {
        classes.maxOfOrNull { 
            try { LocalTime.parse(it.endTime, timeFormatter).hour } catch(_: Exception) { 18 }
        }?.coerceAtLeast(18) ?: 18
    }

    val hours = (startHour..endHour).toList()
    val hourHeight = 100.dp
    val timeLabelWidth = 56.dp

    // Layout calculation for overlapping classes
    val dayLayouts = remember(classes) {
        DayOfWeek.entries.associateWith { day ->
            calculateDayLayout(classes.filter { it.dayOfWeek == day })
        }
    }

    // Dynamic width per day based on max overlaps (at least 160dp, 120dp per lane)
    val dayWidths = remember(dayLayouts) {
        dayLayouts.mapValues { (_, layout) ->
            val maxLanes = layout.maxOfOrNull { it.totalLanes } ?: 1
            (120.dp * maxLanes).coerceAtLeast(160.dp)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        // Headers (Days)
        Row(
            modifier = Modifier
                .padding(start = timeLabelWidth)
                .horizontalScroll(horizontalScrollState)
        ) {
            DayOfWeek.entries.forEach { day ->
                Box(
                    modifier = Modifier
                        .width(dayWidths[day] ?: 160.dp)
                        .padding(vertical = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = day.name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(verticalScrollState)
        ) {
            // Grid and Blocks
            Row(
                modifier = Modifier
                    .padding(start = timeLabelWidth)
                    .horizontalScroll(horizontalScrollState)
            ) {
                DayOfWeek.entries.forEach { day ->
                    val columnWidth = dayWidths[day] ?: 160.dp
                    Box(
                        modifier = Modifier
                            .width(columnWidth)
                            .height(hourHeight * hours.size)
                    ) {
                        // Background slot lines
                        Column {
                            hours.forEach { _ ->
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(hourHeight)
                                        .border(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.2f))
                                )
                            }
                        }

                        // Day separator line (vertical)
                        Box(modifier = Modifier.fillMaxHeight().width(0.5.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))

                        // Class Blocks
                        dayLayouts[day]?.forEach { layoutInfo ->
                            val classEntity = layoutInfo.classEntity
                            val startTime = try { LocalTime.parse(classEntity.startTime, timeFormatter) } catch(_: Exception) { null }
                            val endTime = try { LocalTime.parse(classEntity.endTime, timeFormatter) } catch(_: Exception) { null }
                            
                            if (startTime != null && endTime != null) {
                                val startOffsetMinutes = (startTime.hour - startHour) * 60 + startTime.minute
                                val durationMinutes = (endTime.hour - startTime.hour) * 60 + (endTime.minute - startTime.minute)
                                
                                val topOffset = (startOffsetMinutes.toFloat() / 60f) * hourHeight.value
                                val blockHeight = (durationMinutes.toFloat() / 60f) * hourHeight.value
                                
                                val blockWidth = columnWidth / layoutInfo.totalLanes
                                val startPadding = blockWidth * layoutInfo.laneIndex

                                TimetableBlock(
                                    classEntity = classEntity,
                                    modifier = Modifier
                                        .offset(x = startPadding, y = topOffset.dp)
                                        .width(blockWidth)
                                        .height(blockHeight.dp)
                                        .padding(1.dp),
                                    onClick = { onEdit(classEntity) }
                                )
                            }
                        }
                    }
                }
            }

            // Time Labels (sticky on the left, but scrolls vertically)
            Column(
                modifier = Modifier
                    .width(timeLabelWidth)
                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.95f))
            ) {
                hours.forEach { hour ->
                    Box(
                        modifier = Modifier
                            .height(hourHeight)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        Text(
                            text = String.format(Locale.getDefault(), "%02d:00", hour),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.outline,
                            modifier = Modifier.padding(top = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun TimetableBlock(
    classEntity: ClassEntity,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val backgroundColor = if (classEntity.colorInt != null) {
        Color(classEntity.colorInt.toInt())
    } else {
        getSubjectColor(classEntity.subjectName)
    }
    val contentColor = if (isColorDark(backgroundColor)) Color.White else Color.Black

    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = MaterialTheme.shapes.extraSmall,
        color = backgroundColor,
        tonalElevation = 2.dp,
        border = BorderStroke(0.5.dp, contentColor.copy(alpha = 0.15f))
    ) {
        BoxWithConstraints(modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)) {
            val h = maxHeight
            val w = maxWidth
            
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = classEntity.subjectName,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = if (h < 40.dp) 9.sp else 11.sp,
                        fontWeight = FontWeight.Bold,
                        lineHeight = if (h < 40.dp) 10.sp else 13.sp
                    ),
                    color = contentColor,
                    maxLines = if (h < 55.dp) 1 else 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )

                if (!classEntity.subjectCode.isNullOrBlank() && h > 60.dp && w > 80.dp) {
                    Text(
                        text = classEntity.subjectCode,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
                        color = contentColor.copy(alpha = 0.9f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }
                
                if (h > 35.dp && w > 60.dp) {
                    Text(
                        text = classEntity.startTime,
                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp, lineHeight = 10.sp),
                        color = contentColor.copy(alpha = 0.8f),
                        maxLines = 1,
                        overflow = TextOverflow.Clip,
                        textAlign = TextAlign.Center
                    )
                }
            }
        }
    }
}

data class ClassLayoutInfo(
    val classEntity: ClassEntity,
    val laneIndex: Int,
    val totalLanes: Int
)

fun calculateDayLayout(dayClasses: List<ClassEntity>): List<ClassLayoutInfo> {
    if (dayClasses.isEmpty()) return emptyList()

    // 1. Sort by start time
    val sorted = dayClasses.sortedBy { it.startTime }
    
    // 2. Group into overlapping clusters
    val clusters = mutableListOf<MutableList<ClassEntity>>()
    for (classEntity in sorted) {
        val lastCluster = clusters.lastOrNull()
        if (lastCluster == null) {
            clusters.add(mutableListOf(classEntity))
        } else {
            // Check if this class overlaps with ANY class in the current cluster
            // A simple check is to compare its start time with the maximum end time in the cluster
            val maxEndTimeStr = lastCluster.maxOf { it.endTime }
            if (classEntity.startTime < maxEndTimeStr) {
                lastCluster.add(classEntity)
            } else {
                clusters.add(mutableListOf(classEntity))
            }
        }
    }

    // 3. Position classes within each cluster using lane assignment
    val result = mutableListOf<ClassLayoutInfo>()
    for (cluster in clusters) {
        val lanes = mutableListOf<MutableList<ClassEntity>>()
        
        for (classEntity in cluster) {
            var assigned = false
            for (i in lanes.indices) {
                val lane = lanes[i]
                // Check if classEntity overlaps with the last class in this lane
                val lastInLane = lane.last()
                if (classEntity.startTime >= lastInLane.endTime) {
                    lane.add(classEntity)
                    assigned = true
                    break
                }
            }
            if (!assigned) {
                lanes.add(mutableListOf(classEntity))
            }
        }
        
        val totalLanes = lanes.size
        for (i in lanes.indices) {
            for (classEntity in lanes[i]) {
                result.add(ClassLayoutInfo(classEntity, i, totalLanes))
            }
        }
    }
    
    return result
}

fun getSubjectColor(subject: String): Color {
    val colors = listOf(
        Color(0xFFFFD1D1), // Soft Red
        Color(0xFFD1E9FF), // Soft Blue
        Color(0xFFD1FFD1), // Soft Green
        Color(0xFFFFF6D1), // Soft Yellow
        Color(0xFFE9D1FF), // Soft Purple
        Color(0xFFD1FFF6), // Soft Cyan
        Color(0xFFFFE0D1), // Soft Orange
        Color(0xFFF0F0F0), // Soft Gray
        Color(0xFFE0FFD1), // Soft Lime
        Color(0xFFFFD1F6)  // Soft Pink
    )
    
    val hash = subject.lowercase().trim().hashCode()
    return colors[abs(hash) % colors.size]
}

@Composable
fun PlannerCalendarView(
    tasks: List<TaskEntity>,
    exams: List<ExamEntity>,
    selectedDate: LocalDate,
    month: YearMonth,
    onDateSelected: (LocalDate) -> Unit,
    onMonthChanged: (YearMonth) -> Unit,
    onAddTask: () -> Unit,
    onAddExam: () -> Unit,
    onToggleTask: (TaskEntity) -> Unit,
    onDeleteTask: (TaskEntity) -> Unit,
    onDeleteExam: (ExamEntity) -> Unit
) {
    val firstDayOffset = month.atDay(1).dayOfWeek.value - 1
    val monthFormatter = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }
    val selectedDateText = selectedDate.toString()
    val tasksForDate = tasks.filter { it.dueDate == selectedDateText }
    val examsForDate = exams.filter { it.examDate == selectedDateText }

    LazyColumn(
        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 12.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = { onMonthChanged(month.minusMonths(1)) }) { Text("‹") }
                Text(month.format(monthFormatter), style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                TextButton(onClick = { onMonthChanged(month.plusMonths(1)) }) { Text("›") }
            }
        }
        item {
            Row(modifier = Modifier.fillMaxWidth()) {
                listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun").forEach { day ->
                    Text(day, modifier = Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
        items(6) { weekIndex ->
            Row(modifier = Modifier.fillMaxWidth()) {
                repeat(7) { dayIndex ->
                    val dayNumber = weekIndex * 7 + dayIndex - firstDayOffset + 1
                    if (dayNumber in 1..month.lengthOfMonth()) {
                        val date = month.atDay(dayNumber)
                        val hasItems = tasks.any { it.dueDate == date.toString() } || exams.any { it.examDate == date.toString() }
                        Surface(
                            onClick = { onDateSelected(date) },
                            modifier = Modifier.weight(1f).aspectRatio(1f).padding(2.dp),
                            shape = CircleShape,
                            color = if (date == selectedDate) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.Center) {
                                Text(
                                    dayNumber.toString(),
                                    color = if (date == selectedDate) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface
                                )
                                if (hasItems) {
                                    Box(Modifier.size(4.dp).background(MaterialTheme.colorScheme.primary, CircleShape))
                                } else {
                                    Spacer(Modifier.size(4.dp))
                                }
                            }
                        }
                    } else {
                        Spacer(modifier = Modifier.weight(1f).aspectRatio(1f).padding(2.dp))
                    }
                }
            }
        }
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(selectedDate.format(DateTimeFormatter.ofPattern("EEE, d MMM", Locale.getDefault())), style = MaterialTheme.typography.titleMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    TextButton(onClick = onAddTask) { Text("Task +") }
                    TextButton(onClick = onAddExam) { Text("Exam +") }
                }
            }
        }
        if (tasksForDate.isEmpty() && examsForDate.isEmpty()) {
            item { Text("Nothing scheduled for this day.", color = MaterialTheme.colorScheme.onSurfaceVariant) }
        }
        items(tasksForDate, key = { "calendar_task_${it.id}" }) { task ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = task.isCompleted, onCheckedChange = { onToggleTask(task) })
                    Column(Modifier.weight(1f)) {
                        Text(task.title, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("Task${task.dueTime?.let { " · $it" } ?: ""} · ${task.priority.name}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDeleteTask(task) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete task", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
        items(examsForDate, key = { "calendar_exam_${it.id}" }) { exam ->
            Card(modifier = Modifier.fillMaxWidth()) {
                Row(Modifier.fillMaxWidth().padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text(exam.subjectName, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text("Exam${exam.examTime?.let { " · $it" } ?: ""}${exam.location?.let { " · $it" } ?: ""}", style = MaterialTheme.typography.bodySmall)
                    }
                    IconButton(onClick = { onDeleteExam(exam) }) {
                        Icon(Icons.Default.Delete, contentDescription = "Delete exam", tint = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }
    }
}

@Composable
fun TasksTabView(
    tasks: List<TaskEntity>,
    onToggle: (TaskEntity) -> Unit,
    onDelete: (TaskEntity) -> Unit,
    onAddTask: () -> Unit
) {
    var selectedPriority by remember { mutableStateOf<TaskPriority?>(null) }
    var hideCompleted by remember { mutableStateOf(false) }
    val filteredTasks = tasks.filter { task ->
        (selectedPriority == null || task.priority == selectedPriority) &&
            (!hideCompleted || !task.isCompleted)
    }

    if (tasks.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("No assignments or tasks yet.", color = MaterialTheme.colorScheme.outline)
                Button(onClick = onAddTask) { Text("Add Task") }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            item(key = "task_filters") {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = selectedPriority == null,
                        onClick = { selectedPriority = null },
                        label = { Text("All") }
                    )
                    TaskPriority.entries.forEach { priority ->
                        FilterChip(
                            selected = selectedPriority == priority,
                            onClick = { selectedPriority = if (selectedPriority == priority) null else priority },
                            label = { Text(priority.name) }
                        )
                    }
                    FilterChip(
                        selected = hideCompleted,
                        onClick = { hideCompleted = !hideCompleted },
                        label = { Text("Hide Completed") }
                    )
                }
            }
            if (filteredTasks.isEmpty()) {
                item(key = "task_filter_empty") {
                    EmptyStateView(
                        icon = Icons.Default.Add,
                        title = "No matching tasks",
                        message = "Change the priority or completed filter to see more tasks."
                    )
                }
            }
            items(filteredTasks, key = { "task_${it.id}" }) { task ->
                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Checkbox(
                            checked = task.isCompleted,
                            onCheckedChange = { onToggle(task) }
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = task.title,
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = FontWeight.SemiBold,
                                textDecoration = if (task.isCompleted) TextDecoration.LineThrough else TextDecoration.None
                            )
                            Text(
                                text = "Due: ${task.dueDate} at ${task.dueTime ?: "09:00"} • ${task.priority.name} • ${if (task.reminderEnabled) "Reminders on" else "Reminders off"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = if (task.priority == TaskPriority.HIGH && !task.isCompleted) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
                            )
                            if (!task.notes.isNullOrBlank()) {
                                Text(task.notes, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        IconButton(onClick = { onDelete(task) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete Task", tint = MaterialTheme.colorScheme.error)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ExamsTabView(
    exams: List<ExamEntity>,
    onDelete: (ExamEntity) -> Unit,
    onAddExam: () -> Unit
) {
    val today = remember { LocalDate.now() }
    if (exams.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("No exams scheduled yet.", color = MaterialTheme.colorScheme.outline)
                Button(onClick = onAddExam) { Text("Add Exam") }
            }
        }
    } else {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(vertical = 12.dp)
        ) {
            items(exams, key = { "exam_${it.id}" }) { exam ->
                val daysRemaining = try {
                    ChronoUnit.DAYS.between(today, LocalDate.parse(exam.examDate))
                } catch (_: Exception) { null }
                val badgeText = when {
                    daysRemaining == null -> exam.examDate
                    daysRemaining < 0L -> "Past"
                    daysRemaining == 0L -> "Today!"
                    daysRemaining == 1L -> "1 day left"
                    else -> "$daysRemaining days left"
                }

                Card(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            Text(exam.subjectName, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                text = listOfNotNull(exam.examDate, exam.examTime, exam.location).joinToString(" • "),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                            if (exam.totalMarks != null) {
                                Text("Total Marks: ${exam.totalMarks}", style = MaterialTheme.typography.labelSmall)
                            }
                            Text(
                                if (exam.reminderEnabled) "Reminders on: 24h and 1h before" else "Reminders off",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            AssistChip(onClick = {}, label = { Text(badgeText) })
                            IconButton(onClick = { onDelete(exam) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Exam", tint = MaterialTheme.colorScheme.error)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AttendanceHistoryDialog(
    classEntity: ClassEntity,
    stats: AttendanceStats?,
    targetPercent: Double,
    viewModel: AttendanceViewModel,
    onDismiss: () -> Unit
) {
    val history by viewModel.getAttendanceHistory(classEntity.id).collectAsStateWithLifecycle(initialValue = emptyList())
    val leaveResult = remember(stats, targetPercent) {
        viewModel.calculateLeaveMargin(stats?.presentCount ?: 0, stats?.absentCount ?: 0, targetPercent)
    }
    val monthlyAnalytics = remember(history) { calculateMonthlyAttendance(history) }
    val streakSummary = remember(history) { calculateAttendanceStreak(history) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${classEntity.subjectName} History") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Present: ${stats?.presentCount ?: 0}  |  Absent: ${stats?.absentCount ?: 0}  |  ${String.format(Locale.getDefault(), "%.1f%%", stats?.percentage ?: 0f)}",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = if ((stats?.totalCount ?: 0) == 0) {
                        "No records yet."
                    } else if (leaveResult.isSafe) {
                        "Target ${targetPercent.toInt()}%: You can miss ${leaveResult.classesCanBunk} more class(es)."
                    } else {
                        "Target ${targetPercent.toInt()}%: Attend the next ${leaveResult.classesToAttend} class(es)."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = if (leaveResult.isSafe) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                )
                if (history.isNotEmpty()) {
                    Text(
                        "Streak: ${streakSummary.currentPresentStreak} current present • ${streakSummary.longestPresentStreak} longest present • ${streakSummary.longestAbsentStreak} longest absent",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (monthlyAnalytics.isNotEmpty()) {
                    Text("Monthly trend", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                    monthlyAnalytics.forEach { summary ->
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text(summary.month.format(DateTimeFormatter.ofPattern("MMM yy", Locale.getDefault())), modifier = Modifier.width(58.dp), style = MaterialTheme.typography.labelSmall)
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(8.dp)
                                    .background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth((summary.percentage / 100f).coerceIn(0f, 1f))
                                        .fillMaxHeight()
                                        .background(
                                            if (summary.percentage >= targetPercent) StudentTheme.colors.safeAttendance else StudentTheme.colors.dangerAttendance,
                                            CircleShape
                                        )
                                )
                            }
                            Text(String.format(Locale.getDefault(), "%.0f%%", summary.percentage), modifier = Modifier.width(38.dp), style = MaterialTheme.typography.labelSmall)
                        }
                    }
                    HorizontalDivider()
                }
                if (history.isEmpty()) {
                    Text("No attendance history recorded.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.outline)
                } else {
                    Column(
                        modifier = Modifier
                            .heightIn(max = 240.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        history.forEach { record ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(record.date, style = MaterialTheme.typography.bodySmall)
                                Text(
                                    text = record.status.name,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = if (record.status == AttendanceStatus.PRESENT) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

@Composable
fun AddTaskDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String, TaskPriority, String?, Boolean) -> Unit
) {
    var title by remember { mutableStateOf("") }
    var dueDate by remember { mutableStateOf(LocalDate.now().plusDays(1).toString()) }
    var dueTime by remember { mutableStateOf("09:00") }
    var priority by remember { mutableStateOf(TaskPriority.MEDIUM) }
    var notes by remember { mutableStateOf("") }
    var reminderEnabled by remember { mutableStateOf(true) }
    val validDate = runCatching { LocalDate.parse(dueDate) }.isSuccess
    val validTime = runCatching { LocalTime.parse(dueTime) }.isSuccess

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Assignment / Task") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueDate,
                    onValueChange = { dueDate = it },
                    label = { Text("Due Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dueTime,
                    onValueChange = { dueTime = it },
                    label = { Text("Due Time (HH:mm)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    Text("Remind me 24 hours and 1 hour before")
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskPriority.entries.forEach { p ->
                        FilterChip(
                            selected = priority == p,
                            onClick = { priority = p },
                            label = { Text(p.name) }
                        )
                    }
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Notes (Optional)") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onSave(title.trim(), dueDate.trim(), dueTime.trim(), priority, notes.trim().ifBlank { null }, reminderEnabled) },
                enabled = title.isNotBlank() && validDate && validTime
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

@Composable
fun AddExamDialog(
    onDismiss: () -> Unit,
    onSave: (String, String, String?, String?, Double?, Boolean) -> Unit
) {
    var subject by remember { mutableStateOf("") }
    var date by remember { mutableStateOf(LocalDate.now().plusDays(7).toString()) }
    var time by remember { mutableStateOf("") }
    var location by remember { mutableStateOf("") }
    var marks by remember { mutableStateOf("") }
    var reminderEnabled by remember { mutableStateOf(true) }
    val validDate = runCatching { LocalDate.parse(date) }.isSuccess
    val validTime = time.isBlank() || runCatching { LocalTime.parse(time) }.isSuccess

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Exam") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = subject,
                    onValueChange = { subject = it },
                    label = { Text("Subject Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = date,
                    onValueChange = { date = it },
                    label = { Text("Exam Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = time,
                    onValueChange = { time = it },
                    label = { Text("Time (Optional, e.g. 09:30)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    Text("Remind me 24 hours and 1 hour before")
                }
                OutlinedTextField(
                    value = location,
                    onValueChange = { location = it },
                    label = { Text("Room / Location (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = marks,
                    onValueChange = { marks = it },
                    label = { Text("Total Marks (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    onSave(
                        subject.trim(),
                        date.trim(),
                        time.trim().ifBlank { null },
                        location.trim().ifBlank { null },
                        marks.trim().toDoubleOrNull(),
                        reminderEnabled
                    )
                },
                enabled = subject.isNotBlank() && validDate && validTime
            ) { Text("Save") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
