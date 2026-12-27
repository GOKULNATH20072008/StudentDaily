package com.example.studentdaily

internal object ReminderRequestCodes {
    private const val CLASS_BASE = 100_000_000
    private const val TASK_BASE = 200_000_000
    private const val EXAM_BASE = 300_000_000
    private const val MEAL_BASE = 400_000_000
    private const val ENTITY_STRIDE = 10_000_000

    fun classAlarm(entityId: Long, slot: Int): Int =
        entityRequestCode(CLASS_BASE, entityId, slot)

    fun taskAlarm(entityId: Long, slot: Int): Int =
        entityRequestCode(TASK_BASE, entityId, slot)

    fun examAlarm(entityId: Long, slot: Int): Int =
        entityRequestCode(EXAM_BASE, entityId, slot)

    fun mealAlarm(mealOrdinal: Int): Int =
        MEAL_BASE + mealOrdinal

    private fun entityRequestCode(base: Int, entityId: Long, slot: Int): Int {
        val normalizedId = ((entityId % ENTITY_STRIDE) + ENTITY_STRIDE) % ENTITY_STRIDE
        return base + normalizedId.toInt() + slot.coerceIn(0, 9)
    }
}
