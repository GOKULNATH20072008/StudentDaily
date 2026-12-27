package com.example.studentdaily.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.studentdaily.data.model.*
import com.example.studentdaily.ui.viewmodel.AttendanceStats
import com.example.studentdaily.ui.viewmodel.AttendanceViewModel
import com.example.studentdaily.ui.theme.StudentTheme
import java.util.Locale

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ClassAttendanceItem(
    classEntity: ClassEntity,
    stats: AttendanceStats?,
    currentStatus: AttendanceStatus?,
    onMarkAttendance: (AttendanceStatus) -> Unit,
    onEdit: () -> Unit
) {
    val backgroundColor = if (classEntity.colorInt != null) Color(classEntity.colorInt.toInt()) else MaterialTheme.colorScheme.surface
    val contentColor = if (classEntity.colorInt != null) {
        if (isColorDark(backgroundColor)) Color.White else Color.Black
    } else MaterialTheme.colorScheme.onSurface

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = {},
                onLongClick = onEdit
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
        colors = if (classEntity.colorInt != null) CardDefaults.cardColors(containerColor = backgroundColor) else CardDefaults.cardColors()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(classEntity.subjectName, style = MaterialTheme.typography.titleLarge, color = contentColor)
                    if (!classEntity.subjectCode.isNullOrBlank() || !classEntity.classCode.isNullOrBlank()) {
                        Text(
                            text = listOfNotNull(classEntity.subjectCode, classEntity.classCode).joinToString(" | "),
                            style = MaterialTheme.typography.labelMedium,
                            color = contentColor.copy(alpha = 0.8f)
                        )
                    }
                    Text("${classEntity.startTime} - ${classEntity.endTime}", style = MaterialTheme.typography.bodyMedium, color = contentColor.copy(alpha = 0.7f))
                }
                Column(horizontalAlignment = Alignment.End) {
                    IconButton(onClick = onEdit) {
                        Icon(Icons.Default.Edit, contentDescription = "Edit Class", modifier = Modifier.size(16.dp), tint = contentColor)
                    }
                    Text(
                        text = String.format(Locale.getDefault(), "%.1f%%", stats?.percentage ?: 0f),
                        style = MaterialTheme.typography.headlineSmall,
                        color = if (classEntity.colorInt != null) contentColor else MaterialTheme.colorScheme.primary
                    )
                }
            }
            
            Spacer(modifier = Modifier.height(12.dp))
            
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = { onMarkAttendance(AttendanceStatus.ABSENT) },
                    colors = if (currentStatus == AttendanceStatus.ABSENT) 
                        ButtonDefaults.outlinedButtonColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                        else ButtonDefaults.outlinedButtonColors(),
                    border = if (classEntity.colorInt != null)
                        BorderStroke(1.dp, contentColor.copy(alpha = 0.5f))
                    else
                        BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Text("ABSENT", color = if (classEntity.colorInt != null) contentColor else MaterialTheme.colorScheme.error)
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    onClick = { onMarkAttendance(AttendanceStatus.PRESENT) },
                    colors = if (currentStatus == AttendanceStatus.PRESENT)
                        ButtonDefaults.buttonColors(containerColor = if (classEntity.colorInt != null) contentColor.copy(alpha = 0.8f) else MaterialTheme.colorScheme.primary)
                        else ButtonDefaults.filledTonalButtonColors()
                ) {
                    Text("PRESENT", color = if (currentStatus == AttendanceStatus.PRESENT && classEntity.colorInt != null) backgroundColor else contentColor)
                }
            }
        }
    }
}

@Composable
fun CustomColorPickerDialog(
    onDismiss: () -> Unit,
    onColorSelected: (Color) -> Unit
) {
    val predefinedColors = listOf(
        Color(0xFFFFD1D1), Color(0xFFD1E9FF), Color(0xFFD1FFD1), Color(0xFFFFF6D1),
        Color(0xFFE9D1FF), Color(0xFFD1FFF6), Color(0xFFFFE0D1), Color(0xFFFFD1F6),
        Color(0xFFE0FFD1), Color(0xFFF0F0F0),
        Color(0xFFFF8A80), Color(0xFF82B1FF), Color(0xFFB9F6CA), Color(0xFFFFFF8D),
        Color(0xFFEA80FC), Color(0xFF84FFFF), Color(0xFFFFD180), Color(0xFFCFD8DC)
    )

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Select Class Color") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text("Predefined Colors", style = MaterialTheme.typography.labelLarge)
                @OptIn(ExperimentalLayoutApi::class)
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    predefinedColors.forEach { color ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(color)
                                .border(1.dp, Color.Black.copy(alpha = 0.1f), CircleShape)
                                .clickable { onColorSelected(color) }
                        )
                    }
                }
                
                HorizontalDivider()
                Text("Custom Color (RGB)", style = MaterialTheme.typography.labelLarge)
                var r by remember { mutableStateOf(200f) }
                var g by remember { mutableStateOf(200f) }
                var b by remember { mutableStateOf(200f) }
                
                val customColor = Color(r.toInt(), g.toInt(), b.toInt())
                
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Slider(value = r, onValueChange = { r = it }, valueRange = 0f..255f)
                    Slider(value = g, onValueChange = { g = it }, valueRange = 0f..255f)
                    Slider(value = b, onValueChange = { b = it }, valueRange = 0f..255f)
                    
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(40.dp)
                            .clip(MaterialTheme.shapes.small)
                            .background(customColor)
                            .border(1.dp, MaterialTheme.colorScheme.outline, MaterialTheme.shapes.small)
                            .clickable { onColorSelected(customColor) },
                        contentAlignment = Alignment.Center
                    ) {
                        Text("Use Custom Color", color = if (isColorDark(customColor)) Color.White else Color.Black)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

fun isColorDark(color: Color): Boolean {
    val luminance = 0.299 * color.red + 0.587 * color.green + 0.114 * color.blue
    return luminance < 0.5
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MealCard(mealType: MealType, menus: List<MenuEntity>, onEdit: (List<MenuEntity>) -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = { onEdit(menus) },
                onLongClick = { onEdit(menus) }
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(mealType.name, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.secondary)
                IconButton(onClick = { onEdit(menus) }) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Menu", modifier = Modifier.size(16.dp))
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            if (menus.isNotEmpty()) {
                Column {
                    menus.forEach { menu ->
                        Text(
                            text = if (menus.size > 1) "• ${menu.itemsText}" else menu.itemsText,
                            style = MaterialTheme.typography.bodyLarge
                        )
                    }
                }
            } else {
                Text("Not set", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.outline)
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ExpenseItem(expense: ExpenseEntity, onEdit: () -> Unit) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onClick = onEdit,
                onLongClick = onEdit
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Row(
            modifier = Modifier
                .padding(12.dp)
                .fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(expense.category, style = MaterialTheme.typography.labelSmall)
                Text(expense.note ?: "No note", style = MaterialTheme.typography.bodyLarge)
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = String.format(Locale.getDefault(), "₹%.2f", expense.amount),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                IconButton(onClick = onEdit) {
                    Icon(Icons.Default.Edit, contentDescription = "Edit Expense", modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

@Composable
fun TimePickerDialog(
    onDismissRequest: () -> Unit,
    onConfirm: () -> Unit,
    content: @Composable () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismissRequest,
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("OK")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismissRequest) {
                Text("Cancel")
            }
        },
        text = { content() }
    )
}

@Composable
fun DiscardChangesDialog(
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Discard changes?") },
        text = { Text("You have unsaved changes. Are you sure you want to discard them and go back?") },
        confirmButton = {
            TextButton(onClick = onConfirm) {
                Text("Discard", color = MaterialTheme.colorScheme.error)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
