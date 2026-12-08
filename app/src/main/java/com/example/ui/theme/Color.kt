package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp

// Clean, pure white cards over a distinctly tinted airy academic canvas
val LightBackground = Color(0xFFEAF0F6)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceLow = Color(0xFFF8FAFC)
val LightSurfaceContainer = Color(0xFFEFF4F9)
val LightSurfaceHigh = Color(0xFFE4ECF4)
val LightSurfaceVariant = Color(0xFFE9EFF5)
val LightOutline = Color(0xFFC4D1DF)
val LightOutlineVariant = Color(0xFFD8E2EC)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceVariant = Color(0xFF475569)

// High-contrast crisp slate dark palette (cards clearly elevated above page canvas, never pure black)
val DarkBackground = Color(0xFF0A1017)
val DarkSurface = Color(0xFF16212E)
val DarkSurfaceLow = Color(0xFF111A24)
val DarkSurfaceContainer = Color(0xFF1A2736)
val DarkSurfaceHigh = Color(0xFF213042)
val DarkSurfaceVariant = Color(0xFF202F40)
val DarkOutline = Color(0xFF394C62)
val DarkOutlineVariant = Color(0xFF2A3B4E)
val DarkOnSurface = Color(0xFFF1F5F9)
val DarkOnSurfaceVariant = Color(0xFFA6B8CA)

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
