package com.example.studentdaily

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import com.example.studentdaily.data.model.ExamEntity
import com.example.studentdaily.data.model.TaskEntity

class PlannerReminderManager(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    fun scheduleTask(task: TaskEntity) {
        cancelTask(task.id)
        if (!task.reminderEnabled) return
        scheduleEvent(task.id, "TASK", task.dueDate, task.dueTime)
    }

    fun cancelTask(id: Long) {
        cancel(taskRequestCode(id, 1))
        cancel(taskRequestCode(id, 2))
    }

    fun scheduleExam(exam: ExamEntity) {
        cancelExam(exam.id)
        if (!exam.reminderEnabled) return
        scheduleEvent(exam.id, "EXAM", exam.examDate, exam.examTime)
    }

    fun cancelExam(id: Long) {
        cancel(examRequestCode(id, 1))
        cancel(examRequestCode(id, 2))
    }

    private fun scheduleEvent(eventId: Long, kind: String, dueDate: String, dueTime: String?) {
        calculatePlannerReminderTriggers(kind, dueDate, dueTime, System.currentTimeMillis()).forEach { trigger ->
            schedule(eventId, trigger.type, requestCode(eventId, trigger.type), trigger.triggerAtMillis)
        }
    }

    private fun schedule(eventId: Long, type: String, requestCode: Int, triggerAtMillis: Long) {
        if (triggerAtMillis <= System.currentTimeMillis()) return
        val intent = Intent(appContext, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_EVENT_ID, eventId)
            putExtra(EXTRA_TYPE, type)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        try {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAtMillis, pendingIntent)
        }
    }

    private fun cancel(requestCode: Int) {
        val intent = Intent(appContext, AlarmReceiver::class.java)
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
    }

    private fun taskRequestCode(id: Long, offset: Int): Int =
        ReminderRequestCodes.taskAlarm(id, offset)
    private fun examRequestCode(id: Long, offset: Int): Int =
        ReminderRequestCodes.examAlarm(id, offset)

    private fun requestCode(id: Long, type: String): Int = when (type) {
        "TASK_24H" -> taskRequestCode(id, 1)
        "TASK_1H" -> taskRequestCode(id, 2)
        "EXAM_24H" -> examRequestCode(id, 1)
        else -> examRequestCode(id, 2)
    }

    companion object {
        const val EXTRA_EVENT_ID = "plannerEventId"
        const val EXTRA_TYPE = "type"
        const val DEFAULT_DUE_TIME = "09:00"
    }
}
