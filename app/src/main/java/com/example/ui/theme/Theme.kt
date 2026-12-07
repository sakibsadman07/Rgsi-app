package com.example.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import com.example.data.AppLanguage
import com.example.data.DefaultScheduleData
import com.example.data.PerformanceMode
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.data.parseHexColor

data class AccentGradient(
    val start: Color,
    val end: Color,
    val isLiteMode: Boolean,
    val isDark: Boolean
)

val LocalAccentGradient = staticCompositionLocalOf {
    AccentGradient(
        start = Color(0xFF0F766E),
        end = Color(0xFF0284C7),
        isLiteMode = false,
        isDark = false
    )
}

@Composable
fun RgsiAppTheme(
    preferences: UserPreferences,
    content: @Composable () -> Unit
) {
    val isDark = when (preferences.themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val swatch = DefaultScheduleData.presetSwatches
        .getOrElse(preferences.swatchIndex) { DefaultScheduleData.presetSwatches.first() }

    val customColor = preferences.customColorHex?.let { parseHexColor(it, swatch.primaryColor) }
    val basePrimary = customColor ?: swatch.primaryColor
    val baseSecondary = if (customColor != null) {
        lerp(customColor, Color(0xFF0EA5E9), 0.35f)
    } else {
        swatch.secondaryColor
    }

    val colorScheme = if (isDark) {
        val liftedPrimary = lerp(basePrimary, Color.White, 0.32f)
        val liftedSecondary = lerp(baseSecondary, Color.White, 0.28f)
        darkColorScheme(
            primary = liftedPrimary,
            onPrimary = Color(0xFF061316),
            primaryContainer = lerp(basePrimary, DarkSurface, 0.62f),
            onPrimaryContainer = lerp(basePrimary, Color.White, 0.78f),
            secondary = liftedSecondary,
            onSecondary = Color(0xFF061316),
            secondaryContainer = lerp(baseSecondary, DarkSurface, 0.68f),
            onSecondaryContainer = lerp(baseSecondary, Color.White, 0.80f),
            background = DarkBackground,
            onBackground = DarkOnSurface,
            surface = DarkSurface,
            onSurface = DarkOnSurface,
            surfaceVariant = DarkSurfaceVariant,
            onSurfaceVariant = DarkOnSurfaceVariant,
            outline = DarkOutline,
            outlineVariant = DarkOutlineVariant,
            error = Color(0xFFF87171),
            onError = Color(0xFF2B0707)
        )
    } else {
        lightColorScheme(
            primary = basePrimary,
            onPrimary = Color.White,
            primaryContainer = lerp(basePrimary, Color.White, 0.86f),
            onPrimaryContainer = lerp(basePrimary, Color.Black, 0.35f),
            secondary = baseSecondary,
            onSecondary = Color.White,
            secondaryContainer = lerp(baseSecondary, Color.White, 0.87f),
            onSecondaryContainer = lerp(baseSecondary, Color.Black, 0.35f),
            background = LightBackground,
            onBackground = LightOnSurface,
            surface = LightSurface,
            onSurface = LightOnSurface,
            surfaceVariant = LightSurfaceVariant,
            onSurfaceVariant = LightOnSurfaceVariant,
            outline = LightOutline,
            outlineVariant = LightOutlineVariant,
            error = Color(0xFFDC2626),
            onError = Color.White
        )
    }

    val isLiteMode = preferences.performanceMode == PerformanceMode.LITE
    val accentGradient = AccentGradient(
        start = basePrimary,
        end = baseSecondary,
        isLiteMode = isLiteMode,
        isDark = isDark
    )

    CompositionLocalProvider(LocalAccentGradient provides accentGradient) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = buildAppTypography(preferences.language),
            content = content
        )
    }
}
