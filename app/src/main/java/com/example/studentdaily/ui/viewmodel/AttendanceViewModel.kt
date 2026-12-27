package com.example.studentdaily.ui.viewmodel

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.studentdaily.ClassReminderManager
import com.example.studentdaily.data.dao.AttendanceDao
import com.example.studentdaily.data.dao.ClassDao
import com.example.studentdaily.data.dao.SettingsDao
import com.example.studentdaily.data.model.*
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.TextStyle
import java.util.Locale

data class AttendanceStats(val presentCount: Int, val absentCount: Int) {
    val totalCount: Int get() = presentCount + absentCount
    val percentage: Float get() = if (totalCount == 0) 0f else (presentCount.toFloat() / totalCount) * 100
}

data class LeaveCalculatorResult(
    val currentPercentage: Float,
    val targetPercentage: Double,
    val classesCanBunk: Int,
    val classesToAttend: Int,
    val isSafe: Boolean
)

class AttendanceViewModel(
    private val classDao: ClassDao,
    private val attendanceDao: AttendanceDao,
    private val settingsDao: SettingsDao,
    application: Application
) : AndroidViewModel(application) {
    private val reminderManager = ClassReminderManager(application)
    private val prefs = application.getSharedPreferences("student_daily_prefs", android.content.Context.MODE_PRIVATE)

    private val _targetAttendancePercent = MutableStateFlow(
        prefs.getFloat("target_attendance_percent", 75.0f).toDouble()
    )
    val targetAttendancePercent: StateFlow<Double> = _targetAttendancePercent.asStateFlow()

    fun setTargetAttendancePercent(percent: Double) {
        val clamped = percent.coerceIn(50.0, 100.0)
        _targetAttendancePercent.value = clamped
        prefs.edit().putFloat("target_attendance_percent", clamped.toFloat()).apply()
    }

    fun getAttendanceHistory(classId: Long): Flow<List<AttendanceEntity>> {
        return attendanceDao.getAttendanceForClass(classId).map { list ->
            list.sortedByDescending { it.date }
        }
    }

    private fun dayOfWeekFor(date: LocalDate): DayOfWeek {
        val name = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH).uppercase()
        return try {
            DayOfWeek.valueOf(name)
        } catch (e: Exception) {
            DayOfWeek.MON // Fallback
        }
    }

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val todayClasses: StateFlow<List<ClassEntity>> = com.example.studentdaily.data.AppClock.currentDate
        .flatMapLatest { date -> classDao.getClassesForDay(dayOfWeekFor(date)) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val nextClass: StateFlow<ClassEntity?> = todayClasses.map { list ->
        val now = LocalTime.now()
        list.mapNotNull { entity ->
            val parsedTime = try {
                LocalTime.parse(entity.startTime)
            } catch (_: Exception) {
                null
            }
            if (parsedTime != null && parsedTime.isAfter(now)) entity to parsedTime else null
        }.minByOrNull { it.second }?.first
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val allClasses: StateFlow<List<ClassEntity>> = classDao.getAllClasses()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    val todayAttendance: StateFlow<Map<Long, AttendanceStatus>> = com.example.studentdaily.data.AppClock.currentDate
        .flatMapLatest { date -> attendanceDao.getAttendanceForDate(date.toString()) }
        .map { list -> list.associate { it.classId to it.status } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    val allAttendanceStats: StateFlow<Map<Long, AttendanceStats>> = attendanceDao.getAllAttendanceStats().map { list ->
        list.associate { 
            it.classId to AttendanceStats(it.presentCount, it.absentCount)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyMap())

    fun getAttendanceStats(classId: Long): Flow<AttendanceStats> {
        return attendanceDao.getAttendanceForClass(classId).map { attendanceList ->
            val present = attendanceList.count { it.status == AttendanceStatus.PRESENT }
            val absent = attendanceList.count { it.status == AttendanceStatus.ABSENT }
            AttendanceStats(present, absent)
        }
    }

    fun markAttendance(classId: Long, status: AttendanceStatus) {
        viewModelScope.launch {
            val todayDate = com.example.studentdaily.data.AppClock.currentDate.value.toString()
            val existing = attendanceDao.getAttendanceForClassOnDate(classId, todayDate)
            
            if (existing != null) {
                if (existing.status == status) {
                    // Toggle off if tapping the same status
                    attendanceDao.delete(existing)
                } else {
                    // Update if tapping the other status
                    attendanceDao.update(existing.copy(status = status))
                }
            } else {
                // Insert new record
                val entity = AttendanceEntity(
                    classId = classId,
                    date = todayDate,
                    status = status
                )
                attendanceDao.insert(entity)
            }
        }
    }

    fun updateClass(classEntity: ClassEntity) {
        viewModelScope.launch {
            classDao.update(classEntity)
            val settings = settingsDao.getSettingsSync() ?: NotificationSettingsEntity()
            reminderManager.scheduleClassAlarms(classEntity, settings)
        }
    }

    fun deleteClass(classEntity: ClassEntity) {
        viewModelScope.launch {
            classDao.delete(classEntity)
            reminderManager.cancelAllClassAlarms(classEntity)
        }
    }

    fun saveClass(subjectName: String, dayOfWeek: DayOfWeek, startTime: String, endTime: String, colorInt: Long? = null, classCode: String? = null, subjectCode: String? = null) {
        viewModelScope.launch {
            val entity = ClassEntity(
                subjectName = subjectName,
                dayOfWeek = dayOfWeek,
                startTime = startTime,
                endTime = endTime,
                colorInt = colorInt,
                classCode = classCode,
                subjectCode = subjectCode
            )
            val id = classDao.insert(entity)
            val newEntity = entity.copy(id = id)
            val settings = settingsDao.getSettingsSync() ?: NotificationSettingsEntity()
            reminderManager.scheduleClassAlarms(newEntity, settings)
        }
    }

    fun calculateLeaveMargin(presentCount: Int, absentCount: Int, targetPercentage: Double = 75.0): LeaveCalculatorResult {
        val total = presentCount + absentCount
        if (total == 0) {
            return LeaveCalculatorResult(
                currentPercentage = 0f,
                targetPercentage = targetPercentage,
                classesCanBunk = 0,
                classesToAttend = 0,
                isSafe = true
            )
        }
        val target = targetPercentage.coerceIn(0.0, 100.0).toInt()
        if (target == 100) {
            if (absentCount > 0) {
                return LeaveCalculatorResult(
                    currentPercentage = (presentCount * 100 / total).toFloat(),
                    targetPercentage = targetPercentage,
                    classesCanBunk = 0,
                    classesToAttend = Int.MAX_VALUE,
                    isSafe = false
                )
            } else {
                return LeaveCalculatorResult(
                    currentPercentage = 100f,
                    targetPercentage = targetPercentage,
                    classesCanBunk = 0,
                    classesToAttend = 0,
                    isSafe = true
                )
            }
        }
        val presentL = presentCount.toLong()
        val absentL = absentCount.toLong()
        val totalL = total.toLong()
        val targetL = target.toLong()
        val presentTimes100 = presentL * 100L
        val targetTimesTotal = targetL * totalL
        val diff = targetTimesTotal - presentTimes100
        if (diff <= 0L) {
            val maxBunk = (presentTimes100 - targetTimesTotal) / (100L - targetL)
            val currentPct = (presentL.toDouble() / totalL) * 100.0
            return LeaveCalculatorResult(
                currentPercentage = currentPct.toFloat(),
                targetPercentage = targetPercentage,
                classesCanBunk = maxOf(0, maxBunk.toInt()),
                classesToAttend = 0,
                isSafe = true
            )
        } else {
            val needed = (diff + (100L - targetL) - 1L) / (100L - targetL)
            val neededInt = maxOf(1L, needed).toInt()
            val currentPct = (presentL.toDouble() / totalL) * 100.0
            return LeaveCalculatorResult(
                currentPercentage = currentPct.toFloat(),
                targetPercentage = targetPercentage,
                classesCanBunk = 0,
                classesToAttend = neededInt,
                isSafe = false
            )
        }
    }

    fun checkScheduleConflict(
        dayOfWeek: DayOfWeek,
        startTime: String,
        endTime: String,
        excludeId: Long = 0,
        classList: List<ClassEntity> = allClasses.value
    ): ClassEntity? {
        val newStart = try { LocalTime.parse(startTime) } catch (_: Exception) { return null }
        val newEnd = try { LocalTime.parse(endTime) } catch (_: Exception) { return null }

        return classList.firstOrNull { existing ->
            if (existing.id == excludeId || existing.dayOfWeek != dayOfWeek) return@firstOrNull false
            val exStart = try { LocalTime.parse(existing.startTime) } catch (_: Exception) { return@firstOrNull false }
            val exEnd = try { LocalTime.parse(existing.endTime) } catch (_: Exception) { return@firstOrNull false }

            // Overlap check: newStart < exEnd && newEnd > exStart
            newStart.isBefore(exEnd) && newEnd.isAfter(exStart)
        }
    }
}
