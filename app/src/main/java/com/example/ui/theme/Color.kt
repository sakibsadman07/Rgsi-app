package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

// Clean light palette tuned to harmonize with the sky-blue geometric background & frosted white glass cards
val LightBackground = Color(0xFFD4E9FF)
val LightSurface = Color(0xFFF6FAFF)
val LightSurfaceLow = Color(0xFFEFF6FF)
val LightSurfaceContainer = Color(0xFFE8F2FE)
val LightSurfaceHigh = Color(0xFFDCEBFC)
val LightSurfaceVariant = Color(0xFFE4EEF9)
val LightOutline = Color(0xFFB3C9E2)
val LightOutlineVariant = Color(0xFFCEE0F2)
val LightOnSurface = Color(0xFF0A1629)
val LightOnSurfaceVariant = Color(0xFF3A4F6B)

// Deep midnight-navy dark palette tuned to match the cobalt wave background & dark frosted glass cards
val DarkBackground = Color(0xFF030829)
val DarkSurface = Color(0xFF0C1834)
val DarkSurfaceLow = Color(0xFF081229)
val DarkSurfaceContainer = Color(0xFF101F42)
val DarkSurfaceHigh = Color(0xFF162952)
val DarkSurfaceVariant = Color(0xFF182B54)
val DarkOutline = Color(0xFF355084)
val DarkOutlineVariant = Color(0xFF253C69)
val DarkOnSurface = Color(0xFFF1F5FB)
val DarkOnSurfaceVariant = Color(0xFFB2C4DE)

// Semantic status accents
val StatusLiveBg = Color(0xFFDCFCE7)
val StatusLiveFg = Color(0xFF15803D)
val StatusLiveBgDark = Color(0xFF14532D)
val StatusLiveFgDark = Color(0xFF86EFAC)

val StatusWarnBg = Color(0xFFFEF3C7)
val StatusWarnFg = Color(0xFFB45309)
val StatusWarnBgDark = Color(0xFF451A03)
val StatusWarnFgDark = Color(0xFFFCD34D)

/** Shared rounded-rectangle corner shape for frosted glass cards across the app. */
val FrostedCardShape = RoundedCornerShape(20.dp)

/**
 * Translucent frosted glass fill color:
 * - Light theme: luminous milky-white glass (~80% opacity) so the sky-blue geometric capsules
 *   and rings subtly show through while dark text keeps crisp readability.
 * - Dark theme: deep translucent midnight glass (~68% opacity) so the glowing cobalt corner waves
 *   shine through with modern glassmorphism contrast.
 * - Lite mode: solid high-contrast surface for zero overdraw cost on ultra-low-end phones.
 */
fun frostedCardFill(isDark: Boolean, isLiteMode: Boolean, strong: Boolean = false): Color {
    if (isLiteMode) {
        return if (isDark) DarkSurface else Color.White
    }
    return if (isDark) {
        if (strong) Color(0xCC0C1A3A) else Color(0xB00D1D40)
    } else {
        if (strong) Color(0xE8FFFFFF) else Color(0xD2FFFFFF)
    }
}

/**
 * Subtle crisp specular border for frosted glass cards, optionally tinted with the subject's color.
 */
fun frostedGlassBorder(
    isDark: Boolean,
    isLiteMode: Boolean,
    subjectColor: Color? = null
): Color {
    if (isLiteMode) {
        val base = if (isDark) DarkOutlineVariant else LightOutlineVariant
        return if (subjectColor != null) lerp(base, subjectColor, if (isDark) 0.28f else 0.22f) else base
    }
    val glassEdge = if (isDark) Color.White.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.82f)
    return if (subjectColor != null) {
        lerp(glassEdge, subjectColor.copy(alpha = if (isDark) 0.55f else 0.42f), 0.34f)
    } else {
        glassEdge
    }
}

/**
 * Light tinted background for subject period / code badges in both light and dark modes.
 */
fun subjectBadgeBg(subjectColor: Color, isDark: Boolean): Color {
    return if (isDark) {
        subjectColor.copy(alpha = 0.26f)
    } else {
        lerp(subjectColor, Color.White, 0.85f)
    }
}

/**
 * High-contrast foreground text color in the subject's exact hue for both light and dark modes.
 */
fun subjectBadgeFg(subjectColor: Color, isDark: Boolean): Color {
    return if (isDark) {
        lerp(subjectColor, Color.White, 0.58f)
    } else {
        lerp(subjectColor, Color.Black, 0.24f)
    }
}

/**
 * Subtle subject-tinted border for routine & exam cards.
 */
fun subjectCardBorder(subjectColor: Color, isDark: Boolean, fallback: Color): Color {
    return frostedGlassBorder(isDark = isDark, isLiteMode = false, subjectColor = subjectColor)
}
