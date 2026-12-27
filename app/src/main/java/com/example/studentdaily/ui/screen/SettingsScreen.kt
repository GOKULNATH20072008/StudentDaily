package com.example.studentdaily.ui.screen

import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.studentdaily.NotificationPermissionState
import com.example.studentdaily.data.UnmatchedLegacyRow
import com.example.studentdaily.ui.viewmodel.BackupViewModel
import com.example.studentdaily.ui.viewmodel.SettingsViewModel
import com.example.studentdaily.ui.components.ConfirmActionSheet
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    backupViewModel: BackupViewModel,
    settingsViewModel: SettingsViewModel,
    notificationPermissionState: NotificationPermissionState = NotificationPermissionState.REQUESTABLE,
    onRequestNotificationPermission: () -> Unit = {},
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val settings by settingsViewModel.settings.collectAsState(initial = null)
    var showResetDialog by remember { mutableStateOf(false) }
    var showImportConfirmDialog by remember { mutableStateOf<String?>(null) }
    var showUnmatchedReviewDialog by remember { mutableStateOf(false) }
    var unmatchedRows by remember { mutableStateOf<List<UnmatchedLegacyRow>>(emptyList()) }
    var selectedUnmatchedKeys by remember { mutableStateOf<Set<String>>(emptySet()) }
    var isBackupBusy by remember { mutableStateOf(false) }

    fun runBackupImport(json: String, selectedKeys: Set<String>) {
        scope.launch {
            isBackupBusy = true
            try {
                val result = backupViewModel.importBackupJson(json, selectedKeys)
                if (result.isSuccess) {
                    snackbarHostState.showSnackbar("Backup imported successfully.")
                } else {
                    val reason = result.exceptionOrNull()?.localizedMessage ?: "The file may be invalid or corrupted."
                    snackbarHostState.showSnackbar("Unable to import backup: $reason")
                }
            } finally {
                isBackupBusy = false
            }
        }
    }

    val alarmManager = remember(context) {
        context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    }
    var canScheduleExact by remember { mutableStateOf(alarmManager.canScheduleExactAlarms()) }
    DisposableEffect(lifecycleOwner, alarmManager) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canScheduleExact = alarmManager.canScheduleExactAlarms()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    if (showResetDialog) {
        ConfirmActionSheet(
            title = "Reset all app data?",
            message = "This permanently deletes classes, attendance, mess menus, finance records, academic records, notification settings and alert history. This action cannot be undone.",
            confirmLabel = "Reset Everything",
            destructive = true,
            onConfirm = {
                settingsViewModel.resetAllData(
                    onComplete = {
                        scope.launch {
                            snackbarHostState.showSnackbar("All app data has been reset.")
                        }
                    },
                    onError = { errorMsg ->
                        scope.launch {
                            snackbarHostState.showSnackbar("Reset failed: $errorMsg")
                        }
                    }
                )
                showResetDialog = false
            },
            onDismiss = { showResetDialog = false }
        )
    }

    val pendingImportJson = showImportConfirmDialog
    if (pendingImportJson != null && showUnmatchedReviewDialog) {
        AlertDialog(
            onDismissRequest = {
                showUnmatchedReviewDialog = false
                showImportConfirmDialog = null
            },
            title = { Text("Review Unmatched Rows") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        "These backup rows reference missing classes, accounts or people. Select only the rows you want to import; placeholder entries will be created for selected rows.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        unmatchedRows.forEach { row ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Checkbox(
                                    checked = row.key in selectedUnmatchedKeys,
                                    onCheckedChange = { checked ->
                                        selectedUnmatchedKeys = if (checked) {
                                            selectedUnmatchedKeys + row.key
                                        } else {
                                            selectedUnmatchedKeys - row.key
                                        }
                                    }
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        "${row.kind.label}: ${row.title}",
                                        style = MaterialTheme.typography.bodyMedium
                                    )
                                    Text(
                                        listOfNotNull(row.detail.takeIf { it.isNotBlank() }, row.reason)
                                            .joinToString(" · "),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.outline
                                    )
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    enabled = !isBackupBusy,
                    onClick = {
                        val selected = selectedUnmatchedKeys
                        showUnmatchedReviewDialog = false
                        showImportConfirmDialog = null
                        runBackupImport(pendingImportJson, selected)
                    }
                ) {
                    Text("Import ${selectedUnmatchedKeys.size}/${unmatchedRows.size}")
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        showUnmatchedReviewDialog = false
                        showImportConfirmDialog = null
                    }
                ) {
                    Text("Cancel")
                }
            }
        )
    } else if (pendingImportJson != null) {
        AlertDialog(
            onDismissRequest = { showImportConfirmDialog = null },
            title = { Text("Import Backup?") },
            text = { Text("Importing this backup will replace your current StudentDaily data. Continue?") },
            confirmButton = {
                Button(
                    enabled = !isBackupBusy,
                    onClick = {
                        showImportConfirmDialog = null
                        runBackupImport(pendingImportJson, emptySet())
                    }
                ) {
                    Text("Import")
                }
            },
            dismissButton = {
                TextButton(onClick = { showImportConfirmDialog = null }) {
                    Text("Cancel")
                }
            }
        )
    }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json"),
        onResult = { uri ->
            uri?.let {
                scope.launch {
                    isBackupBusy = true
                    try {
                        val json = backupViewModel.prepareExportJson()
                        val wrote = withContext(Dispatchers.IO) {
                            val stream = context.contentResolver.openOutputStream(it)
                            if (stream != null) {
                                stream.use { out ->
                                    out.write(json.toByteArray(Charsets.UTF_8))
                                    out.flush()
                                }
                                true
                            } else {
                                false
                            }
                        }
                        if (wrote) {
                            snackbarHostState.showSnackbar("Data exported successfully.")
                        } else {
                            snackbarHostState.showSnackbar("Export failed: Unable to open destination file.")
                        }
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar("Export failed: ${e.message}")
                    } finally {
                        isBackupBusy = false
                    }
                }
            }
        }
    )

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
        onResult = { uri ->
            uri?.let {
                scope.launch {
                    isBackupBusy = true
                    try {
                        val jsonString = withContext(Dispatchers.IO) {
                            context.contentResolver.openInputStream(it)?.use { stream ->
                                stream.bufferedReader(Charsets.UTF_8).readText()
                            }
                        }
                        if (!jsonString.isNullOrBlank()) {
                            val inspection = backupViewModel.inspectBackupJson(jsonString)
                            if (inspection.isFailure) {
                                val reason = inspection.exceptionOrNull()?.localizedMessage
                                    ?: "The file may be invalid or corrupted."
                                snackbarHostState.showSnackbar("Unable to read backup: $reason")
                            } else {
                                val rows = inspection.getOrThrow()
                                unmatchedRows = rows
                                selectedUnmatchedKeys = emptySet()
                                showUnmatchedReviewDialog = rows.isNotEmpty()
                                showImportConfirmDialog = jsonString
                            }
                        } else {
                            snackbarHostState.showSnackbar("Failed to read backup file.")
                        }
                    } catch (e: Exception) {
                        snackbarHostState.showSnackbar("Error reading file: ${e.message}")
                    } finally {
                        isBackupBusy = false
                    }
                }
            }
        }
    )

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                windowInsets = TopAppBarDefaults.windowInsets
            )
        }
    ) { padding ->
        val currentSettings = settings
        if (currentSettings == null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(padding)
                    .padding(16.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(24.dp)
            ) {
                // Section: Theme Customization
                val currentThemeMode by settingsViewModel.themeMode.collectAsState()
                val currentThemeStyle by settingsViewModel.themeStyle.collectAsState()
                val currentAmoledMode by settingsViewModel.amoledMode.collectAsState()
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Appearance", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Brightness", style = MaterialTheme.typography.labelLarge)
                    val themeOptions = listOf("SYSTEM" to "System", "LIGHT" to "Light", "DARK" to "Dark")
                    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                        themeOptions.forEachIndexed { index, (value, label) ->
                            SegmentedButton(
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = themeOptions.size),
                                onClick = { settingsViewModel.updateThemeMode(value) },
                                selected = currentThemeMode == value
                            ) {
                                Text(label)
                            }
                        }
                    }

                    Text("Style Preset", style = MaterialTheme.typography.labelLarge)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        com.example.studentdaily.ui.theme.ThemeStyle.entries.forEach { style ->
                            FilterChip(
                                selected = currentThemeStyle == style.storageKey,
                                onClick = { settingsViewModel.updateThemeStyle(style.storageKey) },
                                label = { Text(style.label) }
                            )
                        }
                    }

                    if (currentThemeMode != "LIGHT") {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("AMOLED True Black")
                                Text(
                                    "Use pure black backgrounds in dark mode",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = currentAmoledMode,
                                onCheckedChange = { settingsViewModel.updateAmoledMode(it) }
                            )
                        }
                    }
                }

                HorizontalDivider()

                // Section: Dashboard Customization
                val showUpcoming by settingsViewModel.showUpcomingCard.collectAsState()
                val showMess by settingsViewModel.showMessCard.collectAsState()
                val showExpenses by settingsViewModel.showExpensesCard.collectAsState()
                val showTodayClasses by settingsViewModel.showTodayClassesCard.collectAsState()
                val showQuickActions by settingsViewModel.showQuickActionsCard.collectAsState()
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Home Dashboard", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Today's Classes", modifier = Modifier.weight(1f))
                        Switch(checked = showTodayClasses, onCheckedChange = { settingsViewModel.setShowTodayClassesCard(it) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Upcoming Tasks & Exams", modifier = Modifier.weight(1f))
                        Switch(checked = showUpcoming, onCheckedChange = { settingsViewModel.setShowUpcomingCard(it) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Quick Actions", modifier = Modifier.weight(1f))
                        Switch(checked = showQuickActions, onCheckedChange = { settingsViewModel.setShowQuickActionsCard(it) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Today's Mess Menu", modifier = Modifier.weight(1f))
                        Switch(checked = showMess, onCheckedChange = { settingsViewModel.setShowMessCard(it) })
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Show Today's Expenses", modifier = Modifier.weight(1f))
                        Switch(checked = showExpenses, onCheckedChange = { settingsViewModel.setShowExpensesCard(it) })
                    }
                }

                HorizontalDivider()

                // Section: Class Notifications
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Class Notifications", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Enable Class Reminders", modifier = Modifier.weight(1f))
                        Switch(
                            checked = currentSettings.classRemindersEnabled,
                            onCheckedChange = { settingsViewModel.updateSettings(currentSettings.copy(classRemindersEnabled = it)) }
                        )
                    }

                    if (currentSettings.classRemindersEnabled) {
                        Text("Reminder Interval", style = MaterialTheme.typography.labelLarge)
                        val intervals = listOf(5, 10, 15, 30, 60)
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            intervals.forEach { min ->
                                FilterChip(
                                    selected = currentSettings.reminderMinutesBefore == min,
                                    onClick = { settingsViewModel.updateSettings(currentSettings.copy(reminderMinutesBefore = min)) },
                                    label = { Text("${min}m") }
                                )
                            }
                        }
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Notify when class starts", modifier = Modifier.weight(1f))
                        Switch(
                            checked = currentSettings.notifyClassStart,
                            onCheckedChange = { settingsViewModel.updateSettings(currentSettings.copy(notifyClassStart = it)) }
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Notify when class ends", modifier = Modifier.weight(1f))
                        Switch(
                            checked = currentSettings.notifyClassEnd,
                            onCheckedChange = { settingsViewModel.updateSettings(currentSettings.copy(notifyClassEnd = it)) }
                        )
                    }

                    if (!canScheduleExact) {
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            "Exact alarms are disabled. Class reminders may be delayed on Android 14+.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        TextButton(
                            onClick = {
                                try {
                                    val intent = Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM).apply {
                                        data = Uri.fromParts("package", context.packageName, null)
                                    }
                                    context.startActivity(intent)
                                    canScheduleExact = alarmManager.canScheduleExactAlarms()
                                } catch (_: ActivityNotFoundException) {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Unable to open alarm settings on this device.")
                                    }
                                }
                            },
                            modifier = Modifier.align(Alignment.End)
                        ) {
                            Text("Allow Exact Alarms")
                        }
                    }
                }

                HorizontalDivider()

                // Section: Expense Limits
                Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                    Text("Expense Limits", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                    LimitInput(
                        label = "Daily Limit",
                        enabled = currentSettings.dailyLimitEnabled,
                        value = currentSettings.dailyLimit,
                        onToggle = { settingsViewModel.updateSettings(currentSettings.copy(dailyLimitEnabled = it)) },
                        onValueChange = { settingsViewModel.updateSettings(currentSettings.copy(dailyLimit = it)) }
                    )

                    LimitInput(
                        label = "Weekly Limit",
                        enabled = currentSettings.weeklyLimitEnabled,
                        value = currentSettings.weeklyLimit,
                        onToggle = { settingsViewModel.updateSettings(currentSettings.copy(weeklyLimitEnabled = it)) },
                        onValueChange = { settingsViewModel.updateSettings(currentSettings.copy(weeklyLimit = it)) }
                    )

                    LimitInput(
                        label = "Monthly Limit",
                        enabled = currentSettings.monthlyLimitEnabled,
                        value = currentSettings.monthlyLimit,
                        onToggle = { settingsViewModel.updateSettings(currentSettings.copy(monthlyLimitEnabled = it)) },
                        onValueChange = { settingsViewModel.updateSettings(currentSettings.copy(monthlyLimit = it)) }
                    )

                    Text("Alert Thresholds", style = MaterialTheme.typography.titleMedium)
                    FlowRow(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThresholdChip("50%", currentSettings.threshold50) { settingsViewModel.updateSettings(currentSettings.copy(threshold50 = it)) }
                        ThresholdChip("75%", currentSettings.threshold75) { settingsViewModel.updateSettings(currentSettings.copy(threshold75 = it)) }
                        ThresholdChip("90%", currentSettings.threshold90) { settingsViewModel.updateSettings(currentSettings.copy(threshold90 = it)) }
                        ThresholdChip("100%", currentSettings.threshold100) { settingsViewModel.updateSettings(currentSettings.copy(threshold100 = it)) }
                        ThresholdChip("Over Limit", currentSettings.thresholdOver) { settingsViewModel.updateSettings(currentSettings.copy(thresholdOver = it)) }
                    }
                }

                // Section: App Preferences
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("App Preferences", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                    Text("Default Open Tab", style = MaterialTheme.typography.labelLarge)

                    val options = listOf(
                        "Home" to "home",
                        "Planner - Timetable" to "planner?mode=timetable",
                        "Planner - Weekly" to "planner?mode=weekly",
                        "Planner - Daily" to "planner?mode=daily",
                        "Mess" to "mess",
                        "Expenses" to "expenses",
                        "Academic" to "academic"
                    )

                    var prefExpanded by remember { mutableStateOf(false) }
                    val currentLabel = options.find { it.second == currentSettings.startDestination }?.first ?: "Home"

                    ExposedDropdownMenuBox(
                        expanded = prefExpanded,
                        onExpandedChange = { prefExpanded = !prefExpanded }
                    ) {
                        OutlinedTextField(
                            value = currentLabel,
                            onValueChange = {},
                            readOnly = true,
                            label = { Text("App opens to") },
                            trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = prefExpanded) },
                            modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true).fillMaxWidth()
                        )
                        ExposedDropdownMenu(
                            expanded = prefExpanded,
                            onDismissRequest = { prefExpanded = false }
                        ) {
                            options.forEach { (label, route) ->
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    onClick = {
                                        settingsViewModel.updateSettings(currentSettings.copy(startDestination = route))
                                        prefExpanded = false
                                    }
                                )
                            }
                        }
                    }
                }

                HorizontalDivider()

                // Section: Notification Preferences
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Notification Preferences", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Sound", modifier = Modifier.weight(1f))
                        Switch(
                            checked = currentSettings.soundEnabled,
                            onCheckedChange = { settingsViewModel.updateSettings(currentSettings.copy(soundEnabled = it)) }
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Vibration", modifier = Modifier.weight(1f))
                        Switch(
                            checked = currentSettings.vibrationEnabled,
                            onCheckedChange = { settingsViewModel.updateSettings(currentSettings.copy(vibrationEnabled = it)) }
                        )
                    }

                    Spacer(modifier = Modifier.height(8.dp))
                    when (notificationPermissionState) {
                        NotificationPermissionState.GRANTED -> Unit
                        NotificationPermissionState.REQUESTABLE -> {
                            Button(
                                onClick = onRequestNotificationPermission,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text("Allow Notifications")
                            }
                        }
                        NotificationPermissionState.BLOCKED -> {
                            Text(
                                "Notifications are blocked. Enable them in system settings.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.outline
                            )
                        }
                    }
                    Text(
                        "Note: On Android 8+, sound and vibration are primarily managed per channel in System Notification Settings.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.outline
                    )

                    TextButton(
                        onClick = {
                            try {
                                val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
                                    putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                }
                                context.startActivity(intent)
                            } catch (_: ActivityNotFoundException) {
                                scope.launch {
                                    snackbarHostState.showSnackbar("Unable to open notification settings on this device.")
                                }
                            }
                        },
                        modifier = Modifier.align(Alignment.End)
                    ) {
                        Text("System Notification Settings")
                    }
                }

                HorizontalDivider()

                // Section: Data
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Data", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text("Manage your backup and local data.", style = MaterialTheme.typography.bodyMedium)

                    if (isBackupBusy) {
                        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                    }

                    Button(
                        onClick = {
                            val timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmm"))
                            exportLauncher.launch("student_daily_backup_$timestamp.json")
                        },
                        enabled = !isBackupBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Share, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Export Backup")
                    }

                    Button(
                        onClick = {
                            importLauncher.launch("application/json")
                        },
                        enabled = !isBackupBusy,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.Refresh, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Import Backup")
                    }

                    OutlinedButton(
                        onClick = { showResetDialog = true },
                        enabled = !isBackupBusy,
                        modifier = Modifier.fillMaxWidth(),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error)
                    ) {
                        Icon(Icons.Default.Delete, null)
                        Spacer(Modifier.width(8.dp))
                        Text("Reset All App Data")
                    }
                }
            }
        }
    }
}

@Composable
fun LimitInput(label: String, enabled: Boolean, value: Double, onToggle: (Boolean) -> Unit, onValueChange: (Double) -> Unit) {
    var textValue by remember {
        mutableStateOf(
            when {
                value == 0.0 -> ""
                value % 1.0 == 0.0 -> value.toLong().toString()
                else -> value.toString()
            }
        )
    }

    // Sync external resets (e.g., resetAllData or import backup) without overwriting active typing
    LaunchedEffect(value) {
        val currentParsed = textValue.toDoubleOrNull() ?: 0.0
        if (currentParsed != value) {
            textValue = when {
                value == 0.0 -> ""
                value % 1.0 == 0.0 -> value.toLong().toString()
                else -> value.toString()
            }
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(label, modifier = Modifier.weight(1f))
            Switch(checked = enabled, onCheckedChange = onToggle)
        }
        if (enabled) {
            OutlinedTextField(
                value = textValue,
                onValueChange = { input ->
                    textValue = input
                    if (input.isBlank()) {
                        onValueChange(0.0)
                    } else {
                        input.toDoubleOrNull()?.let { v ->
                            if (v.isFinite() && v >= 0.0) onValueChange(v)
                        }
                    }
                },
                label = { Text("Amount (₹)") },
                modifier = Modifier.fillMaxWidth(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )
        }
    }
}

@Composable
fun ThresholdChip(label: String, selected: Boolean, onToggle: (Boolean) -> Unit) {
    FilterChip(
        selected = selected,
        onClick = { onToggle(!selected) },
        label = { Text(label) }
    )
}
