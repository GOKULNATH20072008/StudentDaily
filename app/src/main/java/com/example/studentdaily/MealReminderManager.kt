package com.example.studentdaily

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import androidx.core.content.edit
import com.example.studentdaily.data.model.MealType
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

class MealReminderManager(context: Context) {
    private val appContext = context.applicationContext
    private val alarmManager = appContext.getSystemService(Context.ALARM_SERVICE) as AlarmManager
    private val prefs: SharedPreferences = appContext.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE)

    fun isEnabled(meal: MealType): Boolean = prefs.getBoolean(enabledKey(meal), false)

    fun timeFor(meal: MealType): String = prefs.getString(timeKey(meal), defaultTime(meal)) ?: defaultTime(meal)

    fun update(meal: MealType, enabled: Boolean, time: String) {
        LocalTime.parse(time)
        prefs.edit {
            putBoolean(enabledKey(meal), enabled)
            putString(timeKey(meal), time)
        }
        schedule(meal)
    }

    fun scheduleAll() {
        MealType.entries.forEach(::schedule)
    }

    fun deliver(meal: MealType) {
        if (!isEnabled(meal)) return
        NotificationHelper(appContext).showNotification(
            NotificationHelper.MESS_REMINDERS_CHANNEL_ID,
            "${meal.name.lowercase().replaceFirstChar { it.uppercase() }} reminder",
            "Check today's mess menu for ${meal.name.lowercase()}.",
            MEAL_NOTIFICATION_ID_BASE + meal.ordinal
        )
        schedule(meal)
    }

    private fun schedule(meal: MealType) {
        val requestCode = ReminderRequestCodes.mealAlarm(meal.ordinal)
        val intent = Intent(appContext, AlarmReceiver::class.java).apply {
            putExtra(EXTRA_TYPE, TYPE_MEAL)
            putExtra(EXTRA_MEAL, meal.name)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            appContext,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        alarmManager.cancel(pendingIntent)
        if (!isEnabled(meal)) return

        val time = try {
            LocalTime.parse(timeFor(meal))
        } catch (_: DateTimeParseException) {
            return
        }
        val next = nextMealReminderDateTime(LocalDateTime.now(), time)
        val triggerAt = next.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        try {
            if (alarmManager.canScheduleExactAlarms()) {
                alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            } else {
                alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
            }
        } catch (_: SecurityException) {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    private fun enabledKey(meal: MealType) = "meal_reminder_${meal.name.lowercase()}_enabled"
    private fun timeKey(meal: MealType) = "meal_reminder_${meal.name.lowercase()}_time"

    private fun defaultTime(meal: MealType) = when (meal) {
        MealType.BREAKFAST -> "08:00"
        MealType.LUNCH -> "12:00"
        MealType.SNACKS -> "16:30"
        MealType.DINNER -> "19:00"
    }

    companion object {
        const val EXTRA_TYPE = "type"
        const val EXTRA_MEAL = "mealType"
        const val TYPE_MEAL = "MEAL"
        const val PREFERENCES_NAME = "student_daily_prefs"
        const val MEAL_REQUEST_CODE_BASE = 41000
        const val MEAL_NOTIFICATION_ID_BASE = 42000
    }
}
