package com.example.studentdaily.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

private val ClassicLightColorScheme = lightColorScheme(
    primary = ClassicLightPrimary,
    onPrimary = ClassicLightOnPrimary,
    primaryContainer = ClassicLightCard,
    onPrimaryContainer = ClassicLightText,
    secondary = ClassicLightAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE8F0FE),
    onSecondaryContainer = ClassicLightText,
    tertiary = ClassicLightAccent,
    tertiaryContainer = Color(0xFFEFEFF4),
    onTertiaryContainer = ClassicLightText,
    background = ClassicLightBg,
    onBackground = ClassicLightText,
    surface = ClassicLightSurface,
    onSurface = ClassicLightText,
    surfaceVariant = ClassicLightCard,
    onSurfaceVariant = ClassicLightTextMuted,
    outline = ClassicLightBorder,
    outlineVariant = ClassicLightBorder
)

private fun classicDarkColorScheme(amoled: Boolean): ColorScheme {
    val bg = if (amoled) ClassicDarkAmoledBg else ClassicDarkBg
    val surface = if (amoled) ClassicDarkAmoledBg else ClassicDarkSurface
    val card = if (amoled) Color(0xFF0E0E11) else ClassicDarkCard
    return darkColorScheme(
        primary = ClassicDarkPrimary,
        onPrimary = ClassicDarkOnPrimary,
        primaryContainer = card,
        onPrimaryContainer = ClassicDarkText,
        secondary = ClassicDarkAccent,
        onSecondary = Color.White,
        secondaryContainer = Color(0xFF1D2433),
        onSecondaryContainer = ClassicDarkText,
        tertiary = ClassicDarkAccent,
        tertiaryContainer = Color(0xFF1C1C22),
        onTertiaryContainer = ClassicDarkText,
        background = bg,
        onBackground = ClassicDarkText,
        surface = surface,
        onSurface = ClassicDarkText,
        surfaceVariant = card,
        onSurfaceVariant = ClassicDarkTextMuted,
        outline = ClassicDarkBorder,
        outlineVariant = ClassicDarkBorder
    )
}

private val NoirLightColorScheme = lightColorScheme(
    primary = NoirLightPrimary,
    onPrimary = NoirLightOnPrimary,
    primaryContainer = NoirLightCard,
    onPrimaryContainer = NoirLightText,
    secondary = NoirLightAccent,
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFFDECE3),
    onSecondaryContainer = NoirLightText,
    tertiary = NoirLightAccent,
    tertiaryContainer = Color(0xFFEFE6DC),
    onTertiaryContainer = NoirLightText,
    background = NoirLightBg,
    onBackground = NoirLightText,
    surface = NoirLightSurface,
    onSurface = NoirLightText,
    surfaceVariant = NoirLightCard,
    onSurfaceVariant = NoirLightTextMuted,
    outline = NoirLightBorder,
    outlineVariant = Color(0xFFD8CCC0)
)

private fun noirDarkColorScheme(amoled: Boolean): ColorScheme {
    val bg = if (amoled) Color(0xFF000000) else NoirDarkBg
    val surface = if (amoled) Color(0xFF000000) else NoirDarkSurface
    val card = if (amoled) Color(0xFF100E12) else NoirDarkCard
    return darkColorScheme(
        primary = NoirDarkPrimary,
        onPrimary = NoirDarkOnPrimary,
        primaryContainer = card,
        onPrimaryContainer = NoirDarkText,
        secondary = NoirDarkAccent,
        onSecondary = NoirDarkOnPrimary,
        secondaryContainer = Color(0xFF2B1F1B),
        onSecondaryContainer = NoirDarkText,
        tertiary = NoirDarkAccent,
        tertiaryContainer = Color(0xFF241E28),
        onTertiaryContainer = NoirDarkText,
        background = bg,
        onBackground = NoirDarkText,
        surface = surface,
        onSurface = NoirDarkText,
        surfaceVariant = card,
        onSurfaceVariant = NoirDarkTextMuted,
        outline = NoirDarkBorder,
        outlineVariant = NoirDarkBorder
    )
}

@Composable
fun StudentdailyTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    themeStyle: ThemeStyle = ThemeStyle.CLASSIC,
    amoledMode: Boolean = false,
    content: @Composable () -> Unit
) {
    val context = LocalContext.current
    val colorScheme = when (themeStyle) {
        ThemeStyle.DYNAMIC -> {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                val scheme = if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
                if (darkTheme && amoledMode) scheme.copy(background = Color.Black, surface = Color.Black) else scheme
            } else {
                if (darkTheme) classicDarkColorScheme(amoledMode) else ClassicLightColorScheme
            }
        }
        ThemeStyle.NOIR -> if (darkTheme) noirDarkColorScheme(amoledMode) else NoirLightColorScheme
        ThemeStyle.CLASSIC -> if (darkTheme) classicDarkColorScheme(amoledMode) else ClassicLightColorScheme
    }

    val shapeTokens = when (themeStyle) {
        ThemeStyle.CLASSIC -> StudentShapeTokens.Classic
        ThemeStyle.NOIR -> StudentShapeTokens.Noir
        ThemeStyle.DYNAMIC -> StudentShapeTokens.Dynamic
    }

    val shapes = Shapes(
        small = RoundedCornerShape(shapeTokens.controlRadius / 2),
        medium = RoundedCornerShape(shapeTokens.controlRadius),
        large = RoundedCornerShape(shapeTokens.cardRadius)
    )

    CompositionLocalProvider(
        LocalSemanticColors provides SemanticColors(),
        LocalStudentSpacing provides StudentSpacing(),
        LocalStudentShapeTokens provides shapeTokens
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            shapes = shapes,
            content = content
        )
    }
}

object StudentTheme {
    val colors: SemanticColors
        @Composable
        @ReadOnlyComposable
        get() = LocalSemanticColors.current

    val spacing: StudentSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalStudentSpacing.current

    val shapes: StudentShapeTokens
        @Composable
        @ReadOnlyComposable
        get() = LocalStudentShapeTokens.current
}
