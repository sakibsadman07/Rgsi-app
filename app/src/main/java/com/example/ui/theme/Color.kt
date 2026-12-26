package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp

// Clean, bright Light Mode palette — solid white & soft off-white surfaces with dark navy/charcoal text
val LightBackground = Color(0xFFF1F5F9)
val LightSurface = Color(0xFFFFFFFF)
val LightSurfaceLow = Color(0xFFF8FAFC)
val LightSurfaceContainer = Color(0xFFF1F5F9)
val LightSurfaceHigh = Color(0xFFE2E8F0)
val LightSurfaceVariant = Color(0xFFEEF2F7)
val LightOutline = Color(0xFFCBD5E1)
val LightOutlineVariant = Color(0xFFE2E8F0)
val LightOnSurface = Color(0xFF0F172A)
val LightOnSurfaceVariant = Color(0xFF334155)

// Sleek Dark Mode palette harmonized with deep obsidian & subtle glowing lavender contours
val DarkBackground = Color(0xFF05060A)
val DarkSurface = Color(0xFF10131C)
val DarkSurfaceLow = Color(0xFF0A0C12)
val DarkSurfaceContainer = Color(0xFF151926)
val DarkSurfaceHigh = Color(0xFF1B2030)
val DarkSurfaceVariant = Color(0xFF21273A)
val DarkOutline = Color(0xFF3A4360)
val DarkOutlineVariant = Color(0xFF272E44)
val DarkOnSurface = Color(0xFFF4F6FB)
val DarkOnSurfaceVariant = Color(0xFFB4BED4)

// Core brand & UI accents
val GlassElectricBlue = Color(0xFF2563EB)
val GlassElectricBlueSoft = Color(0xFF60A5FA)
val GlassCyan = Color(0xFF22D3EE)
val GlassCyanSoft = Color(0xFF67E8F9)
val GlassLavenderSoft = Color(0xFFC4B5FD)

// Optional Winter Seasonal Theme accents (icy blue, soft teal, warm cream, muted lavender)
val WinterIcyBlue = Color(0xFF0E7490)
val WinterIcyBlueSoft = Color(0xFF7DD3FC)
val WinterSoftTeal = Color(0xFF0F766E)
val WinterSoftTealSoft = Color(0xFF5EEAD4)
val WinterWarmCream = Color(0xFFFDF8F0)
val WinterWarmCreamTint = Color(0xFFEDE2CE)
val WinterMutedLavender = Color(0xFF6D5CAE)
val WinterMutedLavenderSoft = Color(0xFFC4B5FD)

// Semantic status accents (high legibility on both solid white and dark obsidian cards)
val StatusLiveBg = Color(0xFFDCFCE7)
val StatusLiveFg = Color(0xFF15803D)
val StatusLiveBgDark = Color(0xFF0F3D29)
val StatusLiveFgDark = Color(0xFF6EE7B7)

val StatusWarnBg = Color(0xFFFEF3C7)
val StatusWarnFg = Color(0xFFB45309)
val StatusWarnBgDark = Color(0xFF3B1E08)
val StatusWarnFgDark = Color(0xFFFCD34D)

/** Shared refined rounded-rectangle corner shape (16.dp) for cards. */
val FrostedCardShape = RoundedCornerShape(16.dp)

/** Slightly larger rounded shape (18.dp) reserved for featured panels like Weekend cards. */
val FeaturedGlassCardShape = RoundedCornerShape(18.dp)

/**
 * Surface fill color tuned for strong readability over any wallpaper:
 * - Light theme: crisp solid white (zero washout over bright/gray backgrounds).
 * - Dark theme: rich high-opacity obsidian glass so background contours subtly show through
 *   while soft-white text keeps razor-sharp contrast.
 * - Lite mode: solid high-contrast surface for zero overdraw cost on low-RAM devices.
 */
fun frostedCardFill(isDark: Boolean, isLiteMode: Boolean, strong: Boolean = false): Color {
    if (isLiteMode) {
        return if (isDark) DarkSurface else Color.White
    }
    return if (isDark) {
        if (strong) Color(0xEE111521) else Color(0xE00D101A)
    } else {
        Color.White
    }
}

/**
 * Subtle hairline border color:
 * - Light theme: soft whisper-gray edge so subtle shadows carry separation cleanly.
 * - Dark theme: thin luminous white/lavender-tinted edge against obsidian glass.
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
        Color.White.copy(alpha = 0.14f)
    } else {
        LightOutlineVariant.copy(alpha = 0.85f)
    }
    return if (subjectColor != null) {
        lerp(glassEdge, subjectColor.copy(alpha = if (isDark) 0.34f else 0.26f), 0.26f)
    } else {
        glassEdge
    }
}

/**
 * Gradient border brush:
 * - Light theme: whisper-soft neutral hairline so solid white cards stay clean and uncluttered.
 * - Dark theme: subtle lit top edge fading into electric-blue / lavender contour hints.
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
        val top = Color.White.copy(alpha = 0.22f)
        val mid = (accentHint ?: GlassLavenderSoft).copy(alpha = 0.14f)
        val bottom = GlassElectricBlueSoft.copy(alpha = 0.11f)
        Brush.verticalGradient(listOf(top, mid, bottom))
    } else {
        val edge = if (accentHint != null) {
            lerp(LightOutlineVariant, accentHint, 0.22f)
        } else {
            LightOutlineVariant
        }
        Brush.verticalGradient(listOf(edge.copy(alpha = 0.72f), edge.copy(alpha = 0.90f)))
    }
}

/**
 * Subtle tinted background for inline subject chips/badges.
 */
fun subjectBadgeBg(subjectColor: Color, isDark: Boolean): Color {
    return if (isDark) {
        subjectColor.copy(alpha = 0.20f)
    } else {
        lerp(subjectColor, Color.White, 0.88f)
    }
}

/**
 * High-contrast foreground text color in the subject's subtle hue.
 */
fun subjectBadgeFg(subjectColor: Color, isDark: Boolean): Color {
    return if (isDark) {
        lerp(subjectColor, Color.White, 0.65f)
    } else {
        lerp(subjectColor, Color.Black, 0.34f)
    }
}

/**
 * Subtle subject-tinted border helper (kept intentionally soft and minimal).
 */
fun subjectCardBorder(subjectColor: Color, isDark: Boolean, fallback: Color): Color {
    return frostedGlassBorder(isDark = isDark, isLiteMode = false, subjectColor = subjectColor)
}

/** Spacious rounded shape (20.dp) matching the timeline pastel schedule card redesign. */
val TimelineCardShape = RoundedCornerShape(20.dp)

/**
 * Soft pastel card fill tinted by each subject's own accent color:
 * - Light mode: luminous airy pastel (matches rose/peach/periwinkle/mint/lavender cards).
 * - Dark mode: rich deep muted jewel-tint so subject color stays clear over dark wallpaper.
 * - Lite mode: solid opaque tint for zero alpha overdraw cost.
 */
fun pastelSubjectCardFill(subjectColor: Color, isDark: Boolean, isLiteMode: Boolean): Color {
    return if (isDark) {
        val mixed = lerp(subjectColor, Color(0xFF111521), 0.76f)
        if (isLiteMode) mixed else mixed.copy(alpha = 0.90f)
    } else {
        lerp(subjectColor, Color.White, 0.85f)
    }
}

/** Deep legible subject-colored title (light mode) or luminous pastel title (dark mode). */
fun pastelSubjectTitleColor(subjectColor: Color, isDark: Boolean): Color {
    return if (isDark) {
        lerp(subjectColor, Color.White, 0.58f)
    } else {
        lerp(subjectColor, Color.Black, 0.42f)
    }
}

/** Solid accent border color reserved for the highlighted live / next class card. */
fun pastelSubjectBorderColor(subjectColor: Color, isDark: Boolean): Color {
    return if (isDark) {
        lerp(subjectColor, Color.White, 0.28f)
    } else {
        lerp(subjectColor, Color.Black, 0.28f)
    }
}

/** Solid pill background color matching the highlighted card border. */
fun pastelSubjectPillBg(subjectColor: Color, isDark: Boolean): Color {
    return if (isDark) {
        lerp(subjectColor, Color.Black, 0.16f)
    } else {
        lerp(subjectColor, Color.Black, 0.28f)
    }
}

/** Crisp high-contrast muted metadata color inside pastel subject cards. */
fun pastelSubjectMetaColor(isDark: Boolean): Color {
    return if (isDark) Color(0xFFD5DCEB) else Color(0xFF334155)
}

