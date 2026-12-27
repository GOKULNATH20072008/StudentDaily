package com.example.studentdaily

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class ReminderRequestCodesTest {
    @Test
    fun classTaskExamAndMealRequestCodesStayInSeparateNamespaces() {
        val classCode = ReminderRequestCodes.classAlarm(1L, 1)
        val taskCode = ReminderRequestCodes.taskAlarm(1L, 1)
        val examCode = ReminderRequestCodes.examAlarm(1L, 1)
        val mealCode = ReminderRequestCodes.mealAlarm(0)

        assertNotEquals(classCode, taskCode)
        assertNotEquals(classCode, examCode)
        assertNotEquals(taskCode, examCode)
        assertNotEquals(mealCode, classCode)
    }

    @Test
    fun sameReminderEntitySlotIsStableAcrossCalls() {
        assertEquals(
            ReminderRequestCodes.taskAlarm(42L, 2),
            ReminderRequestCodes.taskAlarm(42L, 2)
        )
    }
}
