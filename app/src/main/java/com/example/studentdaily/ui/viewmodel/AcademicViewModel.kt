package com.example.studentdaily.ui.viewmodel

import android.content.SharedPreferences
import androidx.core.content.edit
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentdaily.data.dao.AcademicDao
import com.example.studentdaily.data.model.CourseGradeEntity
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class AcademicViewModel(
    private val academicDao: AcademicDao,
    private val prefs: SharedPreferences? = null
) : ViewModel() {

    val allCourseGrades: StateFlow<List<CourseGradeEntity>> = academicDao.getAllCourseGrades()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

    val cgpa: StateFlow<Double> = allCourseGrades.map { grades ->
        if (grades.isEmpty()) 0.0
        else {
            val totalWeightedPoints = grades.sumOf { it.credits * it.gradePoint }
            val totalCredits = grades.sumOf { it.credits }
            if (totalCredits == 0.0) 0.0 else totalWeightedPoints / totalCredits
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    val totalCredits: StateFlow<Double> = allCourseGrades.map { grades ->
        grades.sumOf { it.credits }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0.0)

    private val initialMaximumGradePoint = prefs?.getFloat("maximum_grade_point", 10f)?.toDouble()
        ?.takeIf { it.isFinite() && it in 1.0..20.0 } ?: 10.0
    private val _maximumGradePoint = MutableStateFlow(initialMaximumGradePoint)
    val maximumGradePoint: StateFlow<Double> = _maximumGradePoint.asStateFlow()

    private val initialTargetGpa = prefs?.getFloat("target_gpa", (initialMaximumGradePoint * 0.8).toFloat())?.toDouble()
        ?.takeIf { it.isFinite() }
        ?.coerceIn(0.0, initialMaximumGradePoint) ?: initialMaximumGradePoint * 0.8
    private val _targetGpa = MutableStateFlow(initialTargetGpa)
    val targetGpa: StateFlow<Double> = _targetGpa.asStateFlow()

    fun setMaximumGradePoint(value: Double) {
        if (!value.isFinite()) return
        val clamped = value.coerceIn(1.0, 20.0)
        val highestRecordedGrade = allCourseGrades.value.map { it.gradePoint }.filter { it.isFinite() }.maxOrNull() ?: 1.0
        if (clamped < maxOf(1.0, highestRecordedGrade)) return
        _maximumGradePoint.value = clamped
        prefs?.edit { putFloat("maximum_grade_point", clamped.toFloat()) }
        if (_targetGpa.value > clamped) setTargetGpa(clamped)
    }

    fun setTargetGpa(value: Double) {
        if (!value.isFinite()) return
        val clamped = value.coerceIn(0.0, _maximumGradePoint.value)
        _targetGpa.value = clamped
        prefs?.edit { putFloat("target_gpa", clamped.toFloat()) }
    }

    val semesterGpaMap: StateFlow<Map<Int, Double>> = allCourseGrades.map { grades ->
        grades.groupBy { it.semester }.mapValues { (_, semGrades) ->
            val totalWeightedPoints = semGrades.sumOf { it.credits * it.gradePoint }
            val semCredits = semGrades.sumOf { it.credits }
            if (semCredits == 0.0) 0.0 else totalWeightedPoints / semCredits
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun addCourseGrade(
        semester: Int,
        courseCode: String,
        courseName: String,
        credits: Double,
        gradePoint: Double,
        gradeLetter: String,
        internalMarks: Double? = null,
        examMarks: Double? = null,
        totalMarks: Double? = null
    ) {
        if (semester <= 0 || courseCode.isBlank() || courseName.isBlank() || gradeLetter.isBlank()) return
        if (!credits.isFinite() || credits <= 0.0 || !gradePoint.isFinite() || gradePoint !in 0.0.._maximumGradePoint.value) return
        val marks = listOfNotNull(internalMarks, examMarks, totalMarks)
        if (marks.any { !it.isFinite() || it < 0.0 }) return
        if (internalMarks != null && totalMarks != null && internalMarks > totalMarks) return
        if (examMarks != null && totalMarks != null && examMarks > totalMarks) return
        viewModelScope.launch {
            academicDao.insert(
                CourseGradeEntity(
                    semester = semester,
                    courseCode = courseCode.trim(),
                    courseName = courseName.trim(),
                    credits = credits,
                    gradePoint = gradePoint,
                    gradeLetter = gradeLetter.trim(),
                    internalMarks = internalMarks,
                    examMarks = examMarks,
                    totalMarks = totalMarks
                )
            )
        }
    }

    fun updateCourseGrade(courseGrade: CourseGradeEntity) {
        if (courseGrade.semester <= 0 || courseGrade.courseCode.isBlank() || courseGrade.courseName.isBlank()) return
        if (!courseGrade.credits.isFinite() || courseGrade.credits <= 0.0 || !courseGrade.gradePoint.isFinite() || courseGrade.gradePoint !in 0.0.._maximumGradePoint.value) return
        viewModelScope.launch {
            academicDao.update(courseGrade)
        }
    }

    fun deleteCourseGrade(courseGrade: CourseGradeEntity) {
        viewModelScope.launch {
            academicDao.delete(courseGrade)
        }
    }
}
