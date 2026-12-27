package com.example.studentdaily

internal object ReminderRequestCodes {
    private const val CLASS_BASE = 100_000_000
    private const val TASK_BASE = 200_000_000
    private const val EXAM_BASE = 300_000_000
    private const val MEAL_BASE = 400_000_000
    private const val LEGACY_ENTITY_STRIDE = 10_000_000
    private const val ENTITY_STRIDE = 1_000_000L
    private const val SLOTS_PER_ENTITY = 10

    fun classAlarm(entityId: Long, slot: Int): Int =
        entityRequestCode(CLASS_BASE, entityId, slot)

    fun taskAlarm(entityId: Long, slot: Int): Int =
        entityRequestCode(TASK_BASE, entityId, slot)

    fun examAlarm(entityId: Long, slot: Int): Int =
        entityRequestCode(EXAM_BASE, entityId, slot)

    fun mealAlarm(mealOrdinal: Int): Int =
        MEAL_BASE + mealOrdinal.coerceIn(0, SLOTS_PER_ENTITY - 1)

    fun legacyClassAlarm(entityId: Long, slot: Int): Int =
        legacyEntityRequestCode(CLASS_BASE, entityId, slot)

    fun legacyTaskAlarm(entityId: Long, slot: Int): Int =
        legacyEntityRequestCode(TASK_BASE, entityId, slot)

    fun legacyExamAlarm(entityId: Long, slot: Int): Int =
        legacyEntityRequestCode(EXAM_BASE, entityId, slot)

    private fun entityRequestCode(base: Int, entityId: Long, slot: Int): Int {
        val boundedId = ((entityId % ENTITY_STRIDE) + ENTITY_STRIDE) % ENTITY_STRIDE
        return base + boundedId.toInt() * SLOTS_PER_ENTITY + slot.coerceIn(0, SLOTS_PER_ENTITY - 1)
    }

    private fun legacyEntityRequestCode(base: Int, entityId: Long, slot: Int): Int {
        val normalizedId = ((entityId % LEGACY_ENTITY_STRIDE) + LEGACY_ENTITY_STRIDE) % LEGACY_ENTITY_STRIDE
        return base + normalizedId.toInt() + slot.coerceIn(0, SLOTS_PER_ENTITY - 1)
    }
}
