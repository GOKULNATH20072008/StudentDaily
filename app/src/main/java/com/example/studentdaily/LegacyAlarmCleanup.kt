package com.example.studentdaily

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.studentdaily.data.model.ClassEntity
import com.example.studentdaily.data.model.ExamEntity
import com.example.studentdaily.data.model.TaskEntity

internal object LegacyAlarmCleanup {
    fun cancelAllLegacyAlarms(
        context: Context,
        classes: List<ClassEntity>,
        tasks: List<TaskEntity>,
        exams: List<ExamEntity>
    ) {
        val alarmManager = context.getSystemService(Context.ALARM_SERVICE) as AlarmManager
        fun cancel(requestCode: Int) {
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                Intent(context, AlarmReceiver::class.java),
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
            ) ?: return
            alarmManager.cancel(pendingIntent)
        }

        classes.forEach { classEntity ->
            (1..3).forEach { cancel(ReminderRequestCodes.legacyClassAlarm(classEntity.id, it)) }
        }
        tasks.forEach { task ->
            (1..2).forEach { cancel(ReminderRequestCodes.legacyTaskAlarm(task.id, it)) }
        }
        exams.forEach { exam ->
            (1..2).forEach { cancel(ReminderRequestCodes.legacyExamAlarm(exam.id, it)) }
        }
    }
}
