package com.example.studentdaily

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.app.ActivityCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat

class NotificationHelper(private val context: Context) {
    companion object {
        const val CLASS_REMINDERS_CHANNEL_ID = "CLASS_REMINDERS"
        const val EXPENSE_ALERTS_CHANNEL_ID = "EXPENSE_ALERTS"
        const val DAILY_SUMMARY_CHANNEL_ID = "DAILY_SUMMARY"
        const val MESS_REMINDERS_CHANNEL_ID = "MESS_REMINDERS"
        const val PLANNER_REMINDERS_CHANNEL_ID = "PLANNER_REMINDERS"
    }

    init {
        createNotificationChannels()
    }

    private fun createNotificationChannels() {
        val classRemindersChannel = NotificationChannel(
            CLASS_REMINDERS_CHANNEL_ID,
            "Class Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Notifications for upcoming classes"
        }

        val expenseAlertsChannel = NotificationChannel(
            EXPENSE_ALERTS_CHANNEL_ID,
            "Expense Alerts",
            NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = "Alerts when expense limits are reached"
        }

        val dailySummaryChannel = NotificationChannel(
            DAILY_SUMMARY_CHANNEL_ID,
            "Daily Summary",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Morning summary of your day"
        }

        val messRemindersChannel = NotificationChannel(
            MESS_REMINDERS_CHANNEL_ID,
            "Mess Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminders to check today's meal menu"
        }

        val plannerRemindersChannel = NotificationChannel(
            PLANNER_REMINDERS_CHANNEL_ID,
            "Planner Reminders",
            NotificationManager.IMPORTANCE_DEFAULT
        ).apply {
            description = "Reminders for upcoming tasks and exams"
        }

        val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        manager.createNotificationChannel(classRemindersChannel)
        manager.createNotificationChannel(expenseAlertsChannel)
        manager.createNotificationChannel(dailySummaryChannel)
        manager.createNotificationChannel(messRemindersChannel)
        manager.createNotificationChannel(plannerRemindersChannel)
    }

    fun showNotification(
        channelId: String,
        title: String,
        content: String,
        notificationId: Int,
        soundEnabled: Boolean = true,
        vibrationEnabled: Boolean = true
    ) {
        if (ActivityCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            return
        }

        val openAppIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentIntent = PendingIntent.getActivity(
            context,
            notificationId,
            openAppIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val builder = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(title)
            .setContentText(content)
            .setStyle(NotificationCompat.BigTextStyle().bigText(content))
            .setContentIntent(contentIntent)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)

        if (!soundEnabled && !vibrationEnabled) {
            builder.setSilent(true)
        } else {
            if (!soundEnabled) {
                builder.setSound(null)
                builder.setDefaults(NotificationCompat.DEFAULT_VIBRATE)
            }
            if (!vibrationEnabled) {
                builder.setVibrate(longArrayOf(0))
                builder.setDefaults(NotificationCompat.DEFAULT_SOUND)
            }
            if (soundEnabled && vibrationEnabled) {
                builder.setDefaults(NotificationCompat.DEFAULT_ALL)
            }
        }

        try {
            with(NotificationManagerCompat.from(context)) {
                notify(notificationId, builder.build())
            }
        } catch (_: SecurityException) {
            // Permission revoked between check and notify
        }
    }
}
