package com.example.studentdaily.data

import com.example.studentdaily.data.model.AttendanceStatus
import com.example.studentdaily.data.model.DayOfWeek
import com.example.studentdaily.data.model.MealType
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test

class AppTypeConvertersTest {

    private lateinit var converters: AppTypeConverters

    @Before
    fun setUp() {
        converters = AppTypeConverters()
    }

    @Test
    fun testDayOfWeekConversion() {
        for (day in DayOfWeek.entries) {
            val converted = converters.fromDayOfWeek(day)
            val restored = converters.toDayOfWeek(converted)
            assertEquals(day, restored)
        }
    }

    @Test
    fun testAttendanceStatusConversion() {
        for (status in AttendanceStatus.entries) {
            val converted = converters.fromAttendanceStatus(status)
            val restored = converters.toAttendanceStatus(converted)
            assertEquals(status, restored)
        }
    }

    @Test
    fun testMealTypeConversion() {
        for (meal in MealType.entries) {
            val converted = converters.fromMealType(meal)
            val restored = converters.toMealType(converted)
            assertEquals(meal, restored)
        }
    }
}
