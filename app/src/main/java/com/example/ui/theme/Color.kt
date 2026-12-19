package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

// Clean light palette harmonized with sky-blue geometric wallpaper & milky frosted glass panels
val LightBackground = Color(0xFFD4E9FF)
val LightSurface = Color(0xFFF6FAFF)
val LightSurfaceLow = Color(0xFFEFF6FF)
val LightSurfaceContainer = Color(0xFFE8F2FE)
val LightSurfaceHigh = Color(0xFFDCEBFC)
val LightSurfaceVariant = Color(0xFFE4EEF9)
val LightOutline = Color(0xFFB3C9E2)
val LightOutlineVariant = Color(0xFFCEE0F2)
val LightOnSurface = Color(0xFF0A1629)
val LightOnSurfaceVariant = Color(0xFF3E5573)

// Deep midnight-navy glassmorphism dark palette
val DarkBackground = Color(0xFF02061B)
val DarkSurface = Color(0xFF0A142E)
val DarkSurfaceLow = Color(0xFF060E24)
val DarkSurfaceContainer = Color(0xFF0E1B3A)
val DarkSurfaceHigh = Color(0xFF13244B)
val DarkSurfaceVariant = Color(0xFF16274F)
val DarkOutline = Color(0xFF325082)
val DarkOutlineVariant = Color(0xFF213761)
val DarkOnSurface = Color(0xFFF3F6FC)
val DarkOnSurfaceVariant = Color(0xFF9FB3CE)

// Core glassmorphism brand accents
val GlassElectricBlue = Color(0xFF3B82F6)
val GlassElectricBlueSoft = Color(0xFF60A5FA)
val GlassCyan = Color(0xFF22D3EE)
val GlassCyanSoft = Color(0xFF67E8F9)

// Semantic status accents (refined for high legibility on dark & light glass)
val StatusLiveBg = Color(0xFFDCFCE7)
val StatusLiveFg = Color(0xFF15803D)
val StatusLiveBgDark = Color(0xFF0F3D29)
val StatusLiveFgDark = Color(0xFF6EE7B7)

val StatusWarnBg = Color(0xFFFEF3C7)
val StatusWarnFg = Color(0xFFB45309)
val StatusWarnBgDark = Color(0xFF3B1E08)
val StatusWarnFgDark = Color(0xFFFCD34D)

/** Shared refined rounded-rectangle corner shape (16.dp) for frosted glass cards. */
val FrostedCardShape = RoundedCornerShape(16.dp)

/** Slightly larger rounded shape (18.dp) reserved for featured panels like Weekend cards. */
val FeaturedGlassCardShape = RoundedCornerShape(18.dp)

/**
 * Translucent frosted glass fill color:
 * - Dark theme: refined translucent dark navy so the midnight cobalt background subtly glows through
 *   while soft-white text retains crisp contrast.
 * - Light theme: milky-white frosted glass (~81%–88% opacity) with crisp dark ink legibility.
 * - Lite mode: solid high-contrast surface for zero overdraw cost on low-RAM devices.
 */
fun frostedCardFill(isDark: Boolean, isLiteMode: Boolean, strong: Boolean = false): Color {
    if (isLiteMode) {
        return if (isDark) DarkSurface else Color.White
    }
    return if (isDark) {
        if (strong) Color(0xBD0D1B3E) else Color(0xA30A1633)
    } else {
        if (strong) Color(0xE6FFFFFF) else Color(0xD4FFFFFF)
    }
}

/**
 * Thin, subtle white/blue specular border for frosted glass cards.
 * Avoids heavy colorful borders; uses an optional whisper-soft tint only for special states.
 */
fun frostedGlassBorder(
    isDark: Boolean,
    isLiteMode: Boolean,
    subjectColor: Color? = null
): Color {
    if (isLiteMode) {
        val base = if (isDark) DarkOutlineVariant else LightOutlineVariant
        return if (subjectColor != null) lerp(base, subjectColor, 0.22f) else base
    }
    val glassEdge = if (isDark) {
        Color(0xFF93C5FD).copy(alpha = 0.20f)
    } else {
        Color.White.copy(alpha = 0.86f)
    }
    return if (subjectColor != null) {
        lerp(glassEdge, subjectColor.copy(alpha = if (isDark) 0.34f else 0.28f), 0.28f)
    } else {
        glassEdge
    }
}

/**
 * Gradient specular border brush giving glass panels a realistic lit top edge
 * transitioning gently into subtle electric-blue/cyan glass edges.
 */
fun frostedGlassBorderBrush(
    isDark: Boolean,
    isLiteMode: Boolean,
    accentHint: Color? = null
): Brush {
    if (isLiteMode) {
        val c = if (isDark) DarkOutlineVariant else LightOutlineVariant
        return Brush.verticalGradient(listOf(c, c))
    }
    return if (isDark) {
        val top = Color.White.copy(alpha = 0.24f)
        val mid = (accentHint ?: GlassElectricBlueSoft).copy(alpha = 0.16f)
        val bottom = GlassCyan.copy(alpha = 0.11f)
        Brush.verticalGradient(listOf(top, mid, bottom))
    } else {
        val top = Color.White.copy(alpha = 0.94f)
        val mid = (accentHint ?: GlassElectricBlue).copy(alpha = 0.18f)
        val bottom = Color(0xFF93C5FD).copy(alpha = 0.34f)
        Brush.verticalGradient(listOf(top, mid, bottom))
    }
}

/**
 * Subtle translucent background for inline subject chips/badges.
 */
fun subjectBadgeBg(subjectColor: Color, isDark: Boolean): Color {
    return if (isDark) {
        subjectColor.copy(alpha = 0.18f)
    } else {
        lerp(subjectColor, Color.White, 0.87f)
    }
}

/**
 * High-contrast foreground text color in the subject's subtle hue.
 */
fun subjectBadgeFg(subjectColor: Color, isDark: Boolean): Color {
    return if (isDark) {
        lerp(subjectColor, Color.White, 0.62f)
    } else {
        lerp(subjectColor, Color.Black, 0.26f)
    }
}

/**
 * Subtle subject-tinted border helper (kept intentionally soft and minimal).
 */
fun subjectCardBorder(subjectColor: Color, isDark: Boolean, fallback: Color): Color {
    return frostedGlassBorder(isDark = isDark, isLiteMode = false, subjectColor = subjectColor)
}
