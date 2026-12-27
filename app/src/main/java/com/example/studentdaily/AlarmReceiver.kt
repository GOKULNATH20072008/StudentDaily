package com.example.studentdaily

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.studentdaily.data.AppDatabase
import com.example.studentdaily.data.model.MealType
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val type = intent.getStringExtra("type") ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val database = AppDatabase.getInstance(appContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                when {
                    type == MealReminderManager.TYPE_MEAL -> {
                        val meal = intent.getStringExtra(MealReminderManager.EXTRA_MEAL)
                            ?.let { runCatching { MealType.valueOf(it) }.getOrNull() }
                            ?: return@launch
                        MealReminderManager(appContext).deliver(meal)
                    }
                    type.startsWith("TASK_") -> {
                        val id = intent.getLongExtra(PlannerReminderManager.EXTRA_EVENT_ID, -1L)
                        if (id < 0L) return@launch
                        val task = database.taskDao().getTaskById(id) ?: return@launch
                        if (task.isCompleted || !task.reminderEnabled) return@launch
                        val settings = database.settingsDao().getSettingsSync()
                        val interval = if (type == "TASK_24H") "24 hours" else "1 hour"
                        NotificationHelper(appContext).showNotification(
                            NotificationHelper.PLANNER_REMINDERS_CHANNEL_ID,
                            "Task due soon: ${task.title}",
                            "${task.title} is due in $interval (${task.dueDate}).",
                            plannerNotificationId(id, type),
                            soundEnabled = settings?.soundEnabled ?: true,
                            vibrationEnabled = settings?.vibrationEnabled ?: true
                        )
                    }
                    type.startsWith("EXAM_") -> {
                        val id = intent.getLongExtra(PlannerReminderManager.EXTRA_EVENT_ID, -1L)
                        if (id < 0L) return@launch
                        val exam = database.examDao().getExamById(id) ?: return@launch
                        if (!exam.reminderEnabled) return@launch
                        val settings = database.settingsDao().getSettingsSync()
                        val interval = if (type == "EXAM_24H") "24 hours" else "1 hour"
                        NotificationHelper(appContext).showNotification(
                            NotificationHelper.PLANNER_REMINDERS_CHANNEL_ID,
                            "Exam coming up: ${exam.subjectName}",
                            "${exam.subjectName} exam is in $interval (${exam.examDate}).",
                            plannerNotificationId(id, type),
                            soundEnabled = settings?.soundEnabled ?: true,
                            vibrationEnabled = settings?.vibrationEnabled ?: true
                        )
                    }
                    else -> deliverClassReminder(appContext, database, intent, type)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    private suspend fun deliverClassReminder(
        context: Context,
        database: AppDatabase,
        intent: Intent,
        type: String
    ) {
        val classId = intent.getLongExtra("classId", -1L)
        if (classId == -1L) return
        val classEntity = database.classDao().getClassById(classId) ?: return
        val settings = database.settingsDao().getSettingsSync() ?: return

        val title: String
        val content: String
        when (type) {
            "REMINDER" -> {
                if (!settings.classRemindersEnabled) return
                title = classEntity.subjectName
                content = "${classEntity.subjectName} starts in ${settings.reminderMinutesBefore} minutes."
            }
            "START" -> {
                if (!settings.notifyClassStart) return
                title = "${classEntity.subjectName} starting"
                content = "${classEntity.subjectName} class is starting now."
            }
            "END" -> {
                if (!settings.notifyClassEnd) return
                title = "${classEntity.subjectName} ended"
                content = "${classEntity.subjectName} class has ended."
            }
            else -> return
        }

        val typeOffset = when (type) {
            "REMINDER" -> 1
            "START" -> 2
            "END" -> 3
            else -> 0
        }
        NotificationHelper(context).showNotification(
            NotificationHelper.CLASS_REMINDERS_CHANNEL_ID,
            title,
            content,
            classId.toInt() * 10 + typeOffset,
            soundEnabled = settings.soundEnabled,
            vibrationEnabled = settings.vibrationEnabled
        )
        ClassReminderManager(context).scheduleClassAlarms(classEntity, settings)
    }

    private fun plannerNotificationId(id: Long, type: String): Int {
        val offset = when (type) {
            "TASK_24H" -> 1
            "TASK_1H" -> 2
            "EXAM_24H" -> 3
            else -> 4
        }
        return (id * 10L + offset).toInt()
    }
}
