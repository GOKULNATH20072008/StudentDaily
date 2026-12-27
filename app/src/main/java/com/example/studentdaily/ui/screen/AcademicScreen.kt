package com.example.studentdaily.ui.screen

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.School
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.studentdaily.data.model.CourseGradeEntity
import com.example.studentdaily.ui.viewmodel.AcademicViewModel
import com.example.studentdaily.ui.theme.StudentTheme
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AcademicScreen(
    academicViewModel: AcademicViewModel,
    onNavigateBack: () -> Unit
) {
    val allGrades by academicViewModel.allCourseGrades.collectAsStateWithLifecycle()
    val cgpa by academicViewModel.cgpa.collectAsStateWithLifecycle()
    val totalCredits by academicViewModel.totalCredits.collectAsStateWithLifecycle()
    val semesterGpaMap by academicViewModel.semesterGpaMap.collectAsStateWithLifecycle()
    val targetGpa by academicViewModel.targetGpa.collectAsStateWithLifecycle()
    val maximumGradePoint by academicViewModel.maximumGradePoint.collectAsStateWithLifecycle()

    var showAddDialog by remember { mutableStateOf(false) }
    var showScaleDialog by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Academic & GPA Tracker") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                    }
                },
                actions = {
                    if (allGrades.isEmpty()) {
                        TextButton(onClick = { showScaleDialog = true }) { Text("Grading scale") }
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(onClick = { showAddDialog = true }) {
                Icon(Icons.Default.Add, contentDescription = "Add Course Grade")
            }
        }
    ) { paddingValues ->
        if (allGrades.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        imageVector = Icons.Default.School,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.height(16.dp))
                    Text(
                        text = "No course grades recorded yet.",
                        style = MaterialTheme.typography.bodyLarge
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Button(onClick = { showAddDialog = true }) {
                        Text("Add Course Grade")
                    }
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(paddingValues)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item {
                    // Hero CGPA Card
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(20.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "Cumulative GPA (CGPA)",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = String.format(Locale.getDefault(), "%.2f", cgpa),
                                style = MaterialTheme.typography.displayLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Total Credits: ${String.format(Locale.getDefault(), "%.1f", totalCredits)} | Semesters: ${semesterGpaMap.size}",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Spacer(modifier = Modifier.height(6.dp))
                            Text(
                                text = "Target GPA: ${String.format(Locale.getDefault(), "%.2f", targetGpa)} (${if (cgpa >= targetGpa) "On Track" else "Keep Pushing"})",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Scale: 0–${String.format(Locale.getDefault(), "%.1f", maximumGradePoint)}")
                                TextButton(onClick = { showScaleDialog = true }) { Text("Change") }
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(0.6, 0.7, 0.8, 0.9, 1.0).forEach { fraction ->
                                    val target = maximumGradePoint * fraction
                                    FilterChip(
                                        selected = kotlin.math.abs(targetGpa - target) < 0.001,
                                        onClick = { academicViewModel.setTargetGpa(target) },
                                        label = { Text(String.format(Locale.getDefault(), "%.1f", target)) }
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text("Semester GPA trend", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                        semesterGpaMap.toSortedMap().forEach { (semester, gpa) ->
                            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text("Sem $semester", modifier = Modifier.width(48.dp), style = MaterialTheme.typography.labelSmall)
                                Box(Modifier.weight(1f).height(8.dp).background(MaterialTheme.colorScheme.surfaceVariant, MaterialTheme.shapes.small)) {
                                    Box(
                                        Modifier
                                            .fillMaxWidth((gpa / maximumGradePoint).toFloat().coerceIn(0f, 1f))
                                            .fillMaxHeight()
                                            .background(StudentTheme.colors.academic, MaterialTheme.shapes.small)
                                    )
                                }
                                Text(String.format(Locale.getDefault(), "%.2f", gpa), modifier = Modifier.width(44.dp), style = MaterialTheme.typography.labelSmall)
                            }
                        }
                    }
                }
                val semGrouped = allGrades.groupBy { it.semester }.toSortedMap(compareByDescending { it })
                items(semGrouped.keys.toList()) { semester ->
                    val courses = semGrouped[semester] ?: emptyList()
                    val sgpa = semesterGpaMap[semester] ?: 0.0
                    SemesterGradeCard(
                        semester = semester,
                        sgpa = sgpa,
                        courses = courses,
                        onDeleteCourse = { academicViewModel.deleteCourseGrade(it) }
                    )
                }
            }
        }

        if (showScaleDialog) {
            GradeScaleDialog(
                currentMaximum = maximumGradePoint,
                minimumMaximum = maxOf(1.0, allGrades.maxOfOrNull { it.gradePoint } ?: 0.0),
                onDismiss = { showScaleDialog = false },
                onSave = {
                    academicViewModel.setMaximumGradePoint(it)
                    showScaleDialog = false
                }
            )
        }

        if (showAddDialog) {
            AddCourseGradeDialog(
                maximumGradePoint = maximumGradePoint,
                onDismiss = { showAddDialog = false },
                onSave = { sem, code, name, credits, points, letter, internalMarks, examMarks, totalMarks ->
                    academicViewModel.addCourseGrade(
                        sem,
                        code,
                        name,
                        credits,
                        points,
                        letter,
                        internalMarks,
                        examMarks,
                        totalMarks
                    )
                    showAddDialog = false
                }
            )
        }
    }
}

@Composable
private fun GradeScaleDialog(
    currentMaximum: Double,
    minimumMaximum: Double,
    onDismiss: () -> Unit,
    onSave: (Double) -> Unit
) {
    var value by remember(currentMaximum) { mutableStateOf(currentMaximum.toString()) }
    val parsed = value.toDoubleOrNull()?.takeIf { it.isFinite() && it in minimumMaximum..20.0 }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Grading scale") },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text("Maximum grade point (${String.format(Locale.getDefault(), "%.1f", minimumMaximum)}–20)") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true
            )
        },
        confirmButton = {
            TextButton(onClick = { parsed?.let(onSave) }, enabled = parsed != null) { Text("Save") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
fun SemesterGradeCard(
    semester: Int,
    sgpa: Double,
    courses: List<CourseGradeEntity>,
    onDeleteCourse: (CourseGradeEntity) -> Unit
) {
    var expanded by remember { mutableStateOf(true) }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { expanded = !expanded },
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text(
                        text = "Semester $semester",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "SGPA: ${String.format(Locale.getDefault(), "%.2f", sgpa)} (${courses.size} Courses)",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
                IconButton(onClick = { expanded = !expanded }) {
                    Icon(
                        imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = "Expand/Collapse"
                    )
                }
            }

            AnimatedVisibility(visible = expanded) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    courses.forEach { course ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${course.courseCode} - ${course.courseName}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = "${course.credits} Credits | Grade: ${course.gradeLetter} (${course.gradePoint})",
                                    style = MaterialTheme.typography.bodySmall
                                )
                                val marksText = listOfNotNull(
                                    course.internalMarks?.let { "Internal $it" },
                                    course.examMarks?.let { "Exam $it" },
                                    course.totalMarks?.let { "Total $it" }
                                ).joinToString(" | ")
                                if (marksText.isNotBlank()) {
                                    Text(marksText, style = MaterialTheme.typography.labelSmall)
                                }
                            }
                            IconButton(onClick = { onDeleteCourse(course) }) {
                                Icon(
                                    imageVector = Icons.Default.Delete,
                                    contentDescription = "Delete Course",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun AddCourseGradeDialog(
    maximumGradePoint: Double,
    onDismiss: () -> Unit,
    onSave: (Int, String, String, Double, Double, String, Double?, Double?, Double?) -> Unit
) {
    var semesterText by remember { mutableStateOf("1") }
    var courseCode by remember { mutableStateOf("") }
    var courseName by remember { mutableStateOf("") }
    var creditsText by remember { mutableStateOf("3.0") }
    var gradePointText by remember(maximumGradePoint) { mutableStateOf((maximumGradePoint * 0.8).toString()) }
    var gradeLetter by remember { mutableStateOf("A") }
    var internalMarksText by remember { mutableStateOf("") }
    var examMarksText by remember { mutableStateOf("") }
    var totalMarksText by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add Course Grade") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = semesterText,
                    onValueChange = { semesterText = it },
                    label = { Text("Semester (Number)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = courseCode,
                    onValueChange = { courseCode = it },
                    label = { Text("Course Code (e.g. CS101)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = courseName,
                    onValueChange = { courseName = it },
                    label = { Text("Course Name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = creditsText,
                    onValueChange = { creditsText = it },
                    label = { Text("Credits (e.g. 3.0)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = gradePointText,
                    onValueChange = { gradePointText = it },
                    label = { Text("Grade Point (0–${String.format(Locale.getDefault(), "%.1f", maximumGradePoint)})") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = gradeLetter,
                    onValueChange = { gradeLetter = it },
                    label = { Text("Grade Letter (e.g. A+, A, B)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = internalMarksText,
                    onValueChange = { internalMarksText = it },
                    label = { Text("Internal Marks (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = examMarksText,
                    onValueChange = { examMarksText = it },
                    label = { Text("Exam Marks (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = totalMarksText,
                    onValueChange = { totalMarksText = it },
                    label = { Text("Total Marks (Optional)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            val semester = semesterText.toIntOrNull()
            val credits = creditsText.toDoubleOrNull()
            val points = gradePointText.toDoubleOrNull()
            val internalMarks = internalMarksText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
            val examMarks = examMarksText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
            val totalMarks = totalMarksText.trim().takeIf { it.isNotEmpty() }?.toDoubleOrNull()
            val marksValid = listOfNotNull(internalMarks, examMarks, totalMarks).all { it.isFinite() && it >= 0.0 } &&
                (totalMarks == null || (internalMarks == null || internalMarks <= totalMarks) && (examMarks == null || examMarks <= totalMarks))
            val valid = semester != null && semester > 0 && courseCode.isNotBlank() && courseName.isNotBlank() &&
                credits != null && credits.isFinite() && credits > 0.0 &&
                points != null && points.isFinite() && points in 0.0..maximumGradePoint && gradeLetter.isNotBlank() &&
                marksValid
            TextButton(
                onClick = {
                    if (valid) {
                        onSave(
                            semester!!,
                            courseCode.trim(),
                            courseName.trim(),
                            credits!!,
                            points!!,
                            gradeLetter.trim(),
                            internalMarks,
                            examMarks,
                            totalMarks
                        )
                    }
                },
                enabled = valid
            ) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
