package com.example.studentdaily

import android.app.AlarmManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.example.studentdaily.data.AppDatabase
import com.example.studentdaily.data.model.NotificationSettingsEntity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val action = intent.action ?: return
        val supportedActions = setOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_TIME_CHANGED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED
        )
        if (action !in supportedActions) return

        val pendingResult = goAsync()
        val appContext = context.applicationContext
        val database = AppDatabase.getInstance(appContext)
        val reminderManager = ClassReminderManager(appContext)
        val plannerReminderManager = PlannerReminderManager(appContext)
        val mealReminderManager = MealReminderManager(appContext)

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val allClasses = database.classDao().getAllClasses().first()
                val allTasks = database.taskDao().getAllTasks().first()
                val allExams = database.examDao().getAllExams().first()
                val settings = database.settingsDao().getSettingsSync() ?: NotificationSettingsEntity()

                if (action == Intent.ACTION_MY_PACKAGE_REPLACED) {
                    LegacyAlarmCleanup.cancelAllLegacyAlarms(appContext, allClasses, allTasks, allExams)
                }

                allClasses.forEach { classEntity ->
                    reminderManager.scheduleClassAlarms(classEntity, settings)
                }
                allTasks.forEach(plannerReminderManager::scheduleTask)
                allExams.forEach(plannerReminderManager::scheduleExam)
                mealReminderManager.scheduleAll()
            } finally {
                pendingResult.finish()
            }
        }
    }
}
