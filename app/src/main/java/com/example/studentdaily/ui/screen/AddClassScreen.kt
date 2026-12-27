package com.example.studentdaily.ui.screen

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.unit.dp
import com.example.studentdaily.data.model.DayOfWeek
import com.example.studentdaily.ui.components.CustomColorPickerDialog
import com.example.studentdaily.ui.components.DiscardChangesDialog
import com.example.studentdaily.ui.components.TimePickerDialog
import com.example.studentdaily.ui.viewmodel.AttendanceViewModel
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddClassScreen(viewModel: AttendanceViewModel, onBack: () -> Unit) {
    val initialDay = remember {
        val today = LocalDate.now().dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase()
        try { DayOfWeek.valueOf(today) } catch (e: Exception) { DayOfWeek.MON }
    }
    var subjectName by remember { mutableStateOf("") }
    var classCode by remember { mutableStateOf("") }
    var subjectCode by remember { mutableStateOf("") }
    var dayOfWeek by remember { mutableStateOf(initialDay) }
    var selectedColor by remember { mutableStateOf<Color?>(null) }
    
    var showStartTimePicker by remember { mutableStateOf(false) }
    var showEndTimePicker by remember { mutableStateOf(false) }
    var showColorPicker by remember { mutableStateOf(false) }
    
    val startTimeState = rememberTimePickerState(initialHour = 9, initialMinute = 0)
    val endTimeState = rememberTimePickerState(initialHour = 10, initialMinute = 0)
    
    val startTime = remember(startTimeState.hour, startTimeState.minute) {
        String.format(Locale.getDefault(), "%02d:%02d", startTimeState.hour, startTimeState.minute)
    }
    val endTime = remember(endTimeState.hour, endTimeState.minute) {
        String.format(Locale.getDefault(), "%02d:%02d", endTimeState.hour, endTimeState.minute)
    }
    
    var expanded by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val hasChanges = subjectName.isNotBlank() || classCode.isNotBlank() || subjectCode.isNotBlank() || dayOfWeek != initialDay || selectedColor != null

    fun handleBack() {
        if (hasChanges) {
            showDiscardDialog = true
        } else {
            onBack()
        }
    }

    BackHandler(onBack = ::handleBack)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Add New Class") },
                navigationIcon = {
                    IconButton(onClick = ::handleBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                windowInsets = TopAppBarDefaults.windowInsets
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            OutlinedTextField(
                value = subjectName,
                onValueChange = { subjectName = it },
                label = { Text("Subject Name") },
                modifier = Modifier.fillMaxWidth()
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                OutlinedTextField(
                    value = subjectCode,
                    onValueChange = { subjectCode = it },
                    label = { Text("Subject Code") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                OutlinedTextField(
                    value = classCode,
                    onValueChange = { classCode = it },
                    label = { Text("Class Code") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
            }

            ExposedDropdownMenuBox(
                expanded = expanded,
                onExpandedChange = { expanded = !expanded }
            ) {
                OutlinedTextField(
                    value = dayOfWeek.name,
                    onValueChange = {},
                    readOnly = true,
                    label = { Text("Day of Week") },
                    trailingIcon = { ExposedDropdownMenuDefaults.TrailingIcon(expanded = expanded) },
                    modifier = Modifier.menuAnchor(ExposedDropdownMenuAnchorType.PrimaryNotEditable, true).fillMaxWidth()
                )
                ExposedDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false }
                ) {
                    DayOfWeek.entries.forEach { day ->
                        DropdownMenuItem(
                            text = { Text(day.name) },
                            onClick = {
                                dayOfWeek = day
                                expanded = false
                            }
                        )
                    }
                }
            }

            OutlinedTextField(
                value = startTime,
                onValueChange = {},
                readOnly = true,
                label = { Text("Start Time") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = { showStartTimePicker = true }) {
                        Text("🕒")
                    }
                }
            )

            OutlinedTextField(
                value = endTime,
                onValueChange = {},
                readOnly = true,
                label = { Text("End Time") },
                modifier = Modifier.fillMaxWidth(),
                trailingIcon = {
                    IconButton(onClick = { showEndTimePicker = true }) {
                        Text("🕒")
                    }
                }
            )

            // Color Picker Section
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showColorPicker = true }
                    .padding(vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Theme Color", modifier = Modifier.weight(1f))
                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(selectedColor ?: MaterialTheme.colorScheme.surfaceVariant)
                        .border(1.dp, MaterialTheme.colorScheme.outline, CircleShape)
                )
                Spacer(modifier = Modifier.width(8.dp))
                if (selectedColor != null) {
                    IconButton(onClick = { selectedColor = null }) {
                        Icon(Icons.Default.Clear, "Clear Color")
                    }
                }
            }

            // Timetable Conflict Detection Banner
            val allClasses by viewModel.allClasses.collectAsState()
            val conflictingClass = remember(dayOfWeek, startTime, endTime, allClasses) {
                viewModel.checkScheduleConflict(dayOfWeek, startTime, endTime, classList = allClasses)
            }
            if (conflictingClass != null) {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(modifier = Modifier.padding(12.dp)) {
                        Text(
                            text = "Schedule Conflict Detected",
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                        Text(
                            text = "Overlaps with ${conflictingClass.subjectName} (${conflictingClass.startTime} - ${conflictingClass.endTime}) on ${conflictingClass.dayOfWeek.name}.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Button(
                onClick = {
                    viewModel.saveClass(
                        subjectName, 
                        dayOfWeek, 
                        startTime, 
                        endTime, 
                        selectedColor?.toArgb()?.toLong(),
                        classCode.ifBlank { null },
                        subjectCode.ifBlank { null }
                    )
                    onBack()
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = subjectName.isNotBlank()
            ) {
                Text("Save Class")
            }
        }
    }

    if (showStartTimePicker) {
        TimePickerDialog(
            onDismissRequest = { showStartTimePicker = false },
            onConfirm = { showStartTimePicker = false }
        ) {
            TimePicker(state = startTimeState)
        }
    }

    if (showEndTimePicker) {
        TimePickerDialog(
            onDismissRequest = { showEndTimePicker = false },
            onConfirm = { showEndTimePicker = false }
        ) {
            TimePicker(state = endTimeState)
        }
    }

    if (showColorPicker) {
        CustomColorPickerDialog(
            onDismiss = { showColorPicker = false },
            onColorSelected = { 
                selectedColor = it
                showColorPicker = false
            }
        )
    }

    if (showDiscardDialog) {
        DiscardChangesDialog(
            onDismiss = { showDiscardDialog = false },
            onConfirm = {
                showDiscardDialog = false
                onBack()
            }
        )
    }
}
