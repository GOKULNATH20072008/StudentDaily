package com.example.studentdaily

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderRequestCodesTest {
    private val ids = -5L..2000L
    private val slots = 0..9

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

    @Test
    fun allEntitySlotCodesAreUniqueAcrossManyIdsAndSlots() {
        val codes = HashSet<Int>()
        var count = 0
        ids.forEach { id ->
            slots.forEach { slot ->
                assertTrue("class code must be positive", ReminderRequestCodes.classAlarm(id, slot) > 0)
                assertTrue("task code must be positive", ReminderRequestCodes.taskAlarm(id, slot) > 0)
                assertTrue("exam code must be positive", ReminderRequestCodes.examAlarm(id, slot) > 0)
                assertTrue(codes.add(ReminderRequestCodes.classAlarm(id, slot)))
                assertTrue(codes.add(ReminderRequestCodes.taskAlarm(id, slot)))
                assertTrue(codes.add(ReminderRequestCodes.examAlarm(id, slot)))
                count += 3
            }
        }
        (0..9).forEach { assertTrue(codes.add(ReminderRequestCodes.mealAlarm(it))) }
        assertEquals(count + 10, codes.size)
    }

    @Test
    fun namespacesStayWithinBoundedRanges() {
        ids.forEach { id ->
            slots.forEach { slot ->
                assertTrue(ReminderRequestCodes.classAlarm(id, slot) in 100_000_000..109_999_999)
                assertTrue(ReminderRequestCodes.taskAlarm(id, slot) in 200_000_000..209_999_999)
                assertTrue(ReminderRequestCodes.examAlarm(id, slot) in 300_000_000..309_999_999)
            }
        }
        (0..9).forEach { assertTrue(ReminderRequestCodes.mealAlarm(it) in 400_000_000..400_000_009) }
    }

    @Test
    fun legacyAdjacentEntityCodesCollidedButNewCodesDoNot() {
        val legacyClass1Start = ReminderRequestCodes.legacyClassAlarm(1L, 2)
        val legacyClass2Reminder = ReminderRequestCodes.legacyClassAlarm(2L, 1)
        assertEquals(legacyClass1Start, legacyClass2Reminder)

        val newClass1Start = ReminderRequestCodes.classAlarm(1L, 2)
        val newClass2Reminder = ReminderRequestCodes.classAlarm(2L, 1)
        assertNotEquals(newClass1Start, newClass2Reminder)

        val legacyTask1OneHour = ReminderRequestCodes.legacyTaskAlarm(1L, 2)
        val legacyTask2TwentyFourHour = ReminderRequestCodes.legacyTaskAlarm(2L, 1)
        assertEquals(legacyTask1OneHour, legacyTask2TwentyFourHour)
        assertNotEquals(
            ReminderRequestCodes.taskAlarm(1L, 2),
            ReminderRequestCodes.taskAlarm(2L, 1)
        )

        assertEquals(
            ReminderRequestCodes.legacyExamAlarm(10L, 3),
            ReminderRequestCodes.legacyExamAlarm(11L, 2)
        )
        assertNotEquals(
            ReminderRequestCodes.examAlarm(10L, 3),
            ReminderRequestCodes.examAlarm(11L, 2)
        )
    }

    @Test
    fun idsOutsideBoundedRangeWrapDeterministicallyWithinNamespace() {
        listOf(1_000_000L, 2_000_000L, Long.MAX_VALUE, Long.MIN_VALUE).forEach { id ->
            val bounded = ((id % 1_000_000L) + 1_000_000L) % 1_000_000L
            (0..9).forEach { slot ->
                assertEquals(ReminderRequestCodes.classAlarm(bounded, slot), ReminderRequestCodes.classAlarm(id, slot))
                assertEquals(ReminderRequestCodes.taskAlarm(bounded, slot), ReminderRequestCodes.taskAlarm(id, slot))
                assertEquals(ReminderRequestCodes.examAlarm(bounded, slot), ReminderRequestCodes.examAlarm(id, slot))
            }
        }
    }

    @Test
    fun encodedSlotSpacingMatchesBasePlusIdTimesTenPlusSlot() {
        assertEquals(100_000_012, ReminderRequestCodes.classAlarm(1L, 2))
        assertEquals(200_000_041, ReminderRequestCodes.taskAlarm(4L, 1))
        assertEquals(300_000_093, ReminderRequestCodes.examAlarm(9L, 3))
    }
}
