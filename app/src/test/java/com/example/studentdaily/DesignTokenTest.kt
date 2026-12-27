package com.example.studentdaily

import com.example.studentdaily.ui.theme.SemanticColors
import com.example.studentdaily.ui.theme.StudentMotion
import com.example.studentdaily.ui.theme.ThemeStyle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class DesignTokenTest {
    @Test
    fun themeStyleFallsBackForUnknownStoredValue() {
        assertEquals(ThemeStyle.CLASSIC, ThemeStyle.fromKey("unknown"))
        assertEquals(ThemeStyle.NOIR, ThemeStyle.fromKey("NOIR"))
    }

    @Test
    fun reducedMotionUsesNearImmediateDuration() {
        assertEquals(StudentMotion.ReducedMotionDurationMs, StudentMotion.pushDuration(reducedMotion = true))
        assertEquals(StudentMotion.ReducedMotionDurationMs, StudentMotion.popDuration(reducedMotion = true))
        assertNotEquals(StudentMotion.pushDuration(reducedMotion = true), StudentMotion.pushDuration(reducedMotion = false))
    }

    @Test
    fun semanticColorsKeepDistinctBusinessMeanings() {
        val colors = SemanticColors()
        assertNotEquals(colors.income, colors.expense)
        assertNotEquals(colors.transfer, colors.person)
        assertNotEquals(colors.safeAttendance, colors.dangerAttendance)
    }
}
