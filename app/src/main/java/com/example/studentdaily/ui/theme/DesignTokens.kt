package com.example.studentdaily.ui.theme

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

/**
 * Visual style preset inspired by XPENC's separation of visual style and brightness mode.
 */
enum class ThemeStyle(val storageKey: String, val label: String) {
    CLASSIC("CLASSIC", "Classic"),
    NOIR("NOIR", "Noir"),
    DYNAMIC("DYNAMIC", "Dynamic");

    companion object {
        fun fromKey(key: String?): ThemeStyle =
            entries.firstOrNull { it.storageKey.equals(key, ignoreCase = true) } ?: CLASSIC
    }
}

/**
 * Semantic colors that retain consistent meaning across every theme preset.
 */
@Immutable
data class SemanticColors(
    val income: Color = Color(0xFF16A34A),
    val expense: Color = Color(0xFFDC2626),
    val transfer: Color = Color(0xFF2563EB),
    val person: Color = Color(0xFFA855F7),
    val warning: Color = Color(0xFFD97706),
    val success: Color = Color(0xFF16A34A),
    val destructive: Color = Color(0xFFDC2626),
    val academic: Color = Color(0xFF2563EB),
    val neutral: Color = Color(0xFF64748B),
    val safeAttendance: Color = Color(0xFF16A34A),
    val dangerAttendance: Color = Color(0xFFDC2626)
)

@Immutable
data class StudentSpacing(
    val xs: Dp = 4.dp,
    val sm: Dp = 8.dp,
    val md: Dp = 12.dp,
    val lg: Dp = 16.dp,
    val xl: Dp = 24.dp,
    val xxl: Dp = 32.dp
)

@Immutable
data class StudentShapeTokens(
    val controlRadius: Dp = 18.dp,
    val cardRadius: Dp = 22.dp,
    val sheetRadius: Dp = 28.dp,
    val iconTileRadius: Dp = 12.dp,
    val borderWidth: Dp = 1.dp,
    val showDividers: Boolean = true,
    val floatingNavBar: Boolean = false
) {
    companion object {
        val Classic = StudentShapeTokens(
            controlRadius = 20.dp,
            cardRadius = 24.dp,
            borderWidth = 1.dp,
            showDividers = true,
            floatingNavBar = false
        )

        val Noir = StudentShapeTokens(
            controlRadius = 18.dp,
            cardRadius = 22.dp,
            borderWidth = 1.5.dp,
            showDividers = false,
            floatingNavBar = true
        )

        val Dynamic = StudentShapeTokens(
            controlRadius = 16.dp,
            cardRadius = 20.dp,
            borderWidth = 1.dp,
            showDividers = true,
            floatingNavBar = false
        )
    }
}

object StudentMotion {
    const val PushDurationMs = 240
    const val PopDurationMs = 200
    const val ReducedMotionDurationMs = 1
    val EaseOutCubic = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)
    val EaseOut = CubicBezierEasing(0.16f, 1f, 0.3f, 1f)

    fun pushDuration(reducedMotion: Boolean = false): Int =
        if (reducedMotion) ReducedMotionDurationMs else PushDurationMs

    fun popDuration(reducedMotion: Boolean = false): Int =
        if (reducedMotion) ReducedMotionDurationMs else PopDurationMs
}

val LocalSemanticColors = staticCompositionLocalOf { SemanticColors() }
val LocalStudentSpacing = staticCompositionLocalOf { StudentSpacing() }
val LocalStudentShapeTokens = staticCompositionLocalOf { StudentShapeTokens.Classic }
