package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// Clean, pure white & airy academic light palette
val LightBackground = Color(0xFFF4F7FA)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceLow = Color(0xFFFAFBFD)
val LightSurfaceContainer = Color(0xFFF1F5F9)
val LightSurfaceHigh = Color(0xFFE8EEF4)
val LightSurfaceVariant = Color(0xFFEEF2F6)
val LightOutline = Color(0xFFCBD5E1)
val LightOutlineVariant = Color(0xFFE2E8F0)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceVariant = Color(0xFF475569)

// High-contrast crisp slate dark palette
val DarkBackground = Color(0xFF0B1116)
val DarkSurface = Color(0xFF131C24)
val DarkSurfaceLow = Color(0xFF101820)
val DarkSurfaceContainer = Color(0xFF17222C)
val DarkSurfaceHigh = Color(0xFF1D2A36)
val DarkSurfaceVariant = Color(0xFF1E2C38)
val DarkOutline = Color(0xFF334155)
val DarkOutlineVariant = Color(0xFF243341)
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkOnSurfaceVariant = Color(0xFFA3B4C6)

// Semantic status accents
val StatusLiveBg = Color(0xFFDCFCE7)
val StatusLiveFg = Color(0xFF15803D)
val StatusLiveBgDark = Color(0xFF14532D)
val StatusLiveFgDark = Color(0xFF86EFAC)

val StatusWarnBg = Color(0xFFFEF3C7)
val StatusWarnFg = Color(0xFFB45309)
val StatusWarnBgDark = Color(0xFF451A03)
val StatusWarnFgDark = Color(0xFFFCD34D)

/**
 * Light tinted background for subject period / code badges in both light and dark modes.
 */
fun subjectBadgeBg(subjectColor: Color, isDark: Boolean): Color {
    return if (isDark) {
        subjectColor.copy(alpha = 0.24f)
    } else {
        lerp(subjectColor, Color.White, 0.87f)
    }
}

/**
 * High-contrast foreground text color in the subject's exact hue for both light and dark modes.
 */
fun subjectBadgeFg(subjectColor: Color, isDark: Boolean): Color {
    return if (isDark) {
        lerp(subjectColor, Color.White, 0.56f)
    } else {
        lerp(subjectColor, Color.Black, 0.24f)
    }
}

/**
 * Subtle subject-tinted border for routine & exam cards.
 */
fun subjectCardBorder(subjectColor: Color, isDark: Boolean, fallback: Color): Color {
    return if (isDark) {
        lerp(fallback, subjectColor, 0.28f)
    } else {
        lerp(fallback, subjectColor, 0.20f)
    }
}
