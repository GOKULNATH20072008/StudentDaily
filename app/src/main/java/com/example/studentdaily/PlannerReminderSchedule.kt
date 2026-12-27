package com.example.studentdaily

import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeParseException

data class PlannerReminderTrigger(val type: String, val triggerAtMillis: Long)

internal fun calculatePlannerReminderTriggers(
    kind: String,
    dueDate: String,
    dueTime: String?,
    nowMillis: Long,
    zoneId: ZoneId = ZoneId.systemDefault()
): List<PlannerReminderTrigger> {
    require(kind == "TASK" || kind == "EXAM")
    val dueAtMillis = try {
        LocalDate.parse(dueDate)
            .atTime(LocalTime.parse(dueTime ?: PlannerReminderManager.DEFAULT_DUE_TIME))
            .atZone(zoneId)
            .toInstant()
            .toEpochMilli()
    } catch (_: DateTimeParseException) {
        return emptyList()
    }

    return listOf(
        "24H" to DAY_MILLIS,
        "1H" to HOUR_MILLIS
    ).mapNotNull { (suffix, leadMillis) ->
        val triggerAtMillis = dueAtMillis - leadMillis
        if (triggerAtMillis > nowMillis) PlannerReminderTrigger("${kind}_$suffix", triggerAtMillis) else null
    }
}

private const val HOUR_MILLIS = 60L * 60L * 1000L
private const val DAY_MILLIS = 24L * HOUR_MILLIS
