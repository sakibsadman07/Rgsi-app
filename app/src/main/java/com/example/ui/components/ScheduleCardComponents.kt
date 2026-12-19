package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ClassStatus
import com.example.ui.theme.FeaturedGlassCardShape
import com.example.ui.theme.FrostedCardShape
import com.example.ui.theme.GlassCyan
import com.example.ui.theme.GlassElectricBlue
import com.example.ui.theme.GlassElectricBlueSoft
import com.example.ui.theme.GlassLavenderSoft
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.StatusLiveBg
import com.example.ui.theme.StatusLiveBgDark
import com.example.ui.theme.StatusLiveFg
import com.example.ui.theme.StatusLiveFgDark
import com.example.ui.theme.WinterIcyBlue
import com.example.ui.theme.WinterIcyBlueSoft
import com.example.ui.theme.WinterMutedLavenderSoft
import com.example.ui.theme.WinterSoftTeal
import com.example.ui.theme.WinterSoftTealSoft
import com.example.ui.theme.WinterWarmCream
import com.example.ui.theme.frostedCardFill
import com.example.ui.theme.frostedGlassBorderBrush
import com.example.ui.theme.subjectBadgeBg
import com.example.ui.theme.subjectBadgeFg
import com.example.util.AppStrings
import com.example.util.LocaleUtils

/** Shared refined rounded-rectangle corner shape (16.dp) for cards. */
val ScheduleCardShape = FrostedCardShape

/**
 * Clean card surface fill:
 * - Light mode: crisp solid white for maximum readability over any wallpaper.
 * - Dark mode: high-opacity obsidian glass allowing background contours to show subtly.
 */
fun scheduleCardSurfaceColor(
    isDark: Boolean,
    isLiteMode: Boolean,
    elevated: Boolean = false
): Color = frostedCardFill(isDark = isDark, isLiteMode = isLiteMode, strong = elevated)

/** Thin, understated hairline border; Light Mode relies on subtle soft shadows instead of heavy borders. */
fun scheduleCardBorder(
    isDark: Boolean,
    isLiteMode: Boolean = false,
    isLive: Boolean = false,
    accentHint: Color? = null
): BorderStroke {
    if (isLive) {
        val liveBrush = Brush.verticalGradient(
            listOf(
                if (isDark) StatusLiveFgDark.copy(alpha = 0.55f) else StatusLiveFg.copy(alpha = 0.45f),
                if (isDark) GlassCyan.copy(alpha = 0.24f) else StatusLiveFg.copy(alpha = 0.22f)
            )
        )
        return BorderStroke(if (isDark) 1.dp else 0.9.dp, liveBrush)
    }
    return BorderStroke(
        width = if (isDark) 0.9.dp else 0.65.dp,
        brush = frostedGlassBorderBrush(isDark = isDark, isLiteMode = isLiteMode, accentHint = accentHint)
    )
}

/**
 * Clean card surface finish drawn behind content:
 * - Light mode: stays pure solid white (zero hazy tint), adding only the whisper-thin top subject accent.
 * - Dark mode: subtle vertical obsidian glass sheen + top specular hairline or subject accent line.
 */
fun Modifier.glassPanelFinish(
    isDark: Boolean,
    isLiteMode: Boolean,
    accentLineColor: Color? = null,
    accentLineHeight: Dp = 2.5.dp
): Modifier {
    if (isLiteMode || !isDark) {
        if (accentLineColor == null) return this
        return drawWithCache {
            val lineSize = Size(size.width, accentLineHeight.toPx())
            onDrawBehind {
                drawRect(color = accentLineColor, topLeft = Offset.Zero, size = lineSize)
            }
        }
    }
    return drawWithCache {
        val frostBrush = Brush.verticalGradient(
            colors = listOf(
                Color.White.copy(alpha = 0.065f),
                Color.White.copy(alpha = 0.01f),
                GlassLavenderSoft.copy(alpha = 0.035f)
            )
        )
        val topHighlight = Color.White.copy(alpha = 0.16f)
        val hairlinePx = 0.9.dp.toPx()
        val inset = size.width * 0.04f
        val barSize = Size(size.width, accentLineHeight.toPx())
        onDrawBehind {
            drawRect(brush = frostBrush)
            if (accentLineColor != null) {
                drawRect(color = accentLineColor, topLeft = Offset.Zero, size = barSize)
            } else {
                drawLine(
                    color = topHighlight,
                    start = Offset(inset, hairlinePx),
                    end = Offset(size.width - inset, hairlinePx),
                    strokeWidth = hairlinePx
                )
            }
        }
    }
}

/**
 * Soft multi-layer elevation shadow rendered strictly via DrawScope (zero Android clipping artifacts).
 * Gives solid white Light Mode cards crisp separation against light/gray wallpapers without heavy borders.
 */
fun Modifier.subtleGlassDepth(
    isDark: Boolean,
    isLiteMode: Boolean,
    cornerRadius: Dp = 16.dp
): Modifier {
    if (isLiteMode) return this
    return if (isDark) {
        val shadowColor = Color(0x52000000)
        drawWithCache {
            val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
            val yOffset = 2.5.dp.toPx()
            onDrawBehind {
                drawRoundRect(
                    color = shadowColor,
                    topLeft = Offset(0f, yOffset),
                    size = size,
                    cornerRadius = cr
                )
            }
        }
    } else {
        val softAmbient = Color(0x0B0F172A)
        val softDrop = Color(0x140F172A)
        drawWithCache {
            val basePx = cornerRadius.toPx()
            val ambientCr = CornerRadius(basePx + 1.dp.toPx(), basePx + 1.dp.toPx())
            val dropCr = CornerRadius(basePx, basePx)
            val ambientPad = 1.dp.toPx()
            val ambientY = 1.dp.toPx()
            val dropY = 3.dp.toPx()
            onDrawBehind {
                drawRoundRect(
                    color = softAmbient,
                    topLeft = Offset(-ambientPad, ambientY),
                    size = Size(size.width + ambientPad * 2f, size.height + ambientPad),
                    cornerRadius = ambientCr
                )
                drawRoundRect(
                    color = softDrop,
                    topLeft = Offset(0f, dropY),
                    size = size,
                    cornerRadius = dropCr
                )
            }
        }
    }
}

/** Very subtle horizontal accent line along the top edge of a clipped card. */
fun Modifier.topAccentIndicator(
    color: Color,
    height: Dp = 2.5.dp
): Modifier = drawWithCache {
    val barSize = Size(size.width, height.toPx())
    onDrawBehind {
        drawRect(
            color = color,
            topLeft = Offset.Zero,
            size = barSize
        )
    }
}

/**
 * Unified, proportionate card container shared across Home, Routine, Teacher, Calendar, Exams, and Notices.
 * Uses crisp solid white + soft shadow in Light Mode, and rich obsidian glass in Dark Mode.
 */
@Composable
fun CompactScheduleCardShell(
    accentColor: Color?,
    modifier: Modifier = Modifier,
    isLive: Boolean = false,
    isMuted: Boolean = false,
    elevated: Boolean = false,
    onClick: (() -> Unit)? = null,
    onClickLabel: String? = null,
    horizontalPadding: Dp = 16.dp,
    verticalPadding: Dp = 13.dp,
    verticalSpacing: Dp = 6.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val accent = LocalAccentGradient.current
    val surfaceColor = remember(accent.isDark, accent.isLiteMode, elevated) {
        scheduleCardSurfaceColor(accent.isDark, accent.isLiteMode, elevated)
    }
    val borderStroke = remember(accent.isDark, accent.isLiteMode, isLive) {
        scheduleCardBorder(isDark = accent.isDark, isLiteMode = accent.isLiteMode, isLive = isLive)
    }
    val indicatorColor = when {
        accentColor == null -> null
        isMuted -> accentColor.copy(alpha = 0.32f)
        else -> accentColor.copy(alpha = if (accent.isDark) 0.78f else 0.76f)
    }
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .subtleGlassDepth(accent.isDark, accent.isLiteMode, cornerRadius = 16.dp)
            .then(
                if (onClick != null) {
                    Modifier
                        .clip(ScheduleCardShape)
                        .pressScaleFeedback(interactionSource, accent.reduceMotion, pressedScale = 0.985f)
                        .clickable(
                            interactionSource = interactionSource,
                            indication = ripple(),
                            onClickLabel = onClickLabel,
                            onClick = onClick
                        )
                } else Modifier
            ),
        shape = ScheduleCardShape,
        color = surfaceColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 0.dp,
        border = borderStroke
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanelFinish(
                    isDark = accent.isDark,
                    isLiteMode = accent.isLiteMode,
                    accentLineColor = indicatorColor,
                    accentLineHeight = 2.5.dp
                )
                .then(if (isMuted) Modifier.alpha(if (accent.isDark) 0.76f else 0.80f) else Modifier)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            content = content
        )
    }
}

/**
 * Slightly larger Weekend panel with immediate visual recognition,
 * subtle blue/lavender accent, crisp date chip, and clean description.
 */
@Composable
fun WeekendGlassCard(
    title: String,
    description: String,
    modifier: Modifier = Modifier,
    dateLine: String? = null,
    secondaryLine: String? = null,
    badgeLabel: String? = null
) {
    val accent = LocalAccentGradient.current
    val isDark = accent.isDark
    val isLite = accent.isLiteMode
    val isWinter = accent.winterThemeEnabled
    val blueAccent = when {
        isWinter && isDark -> WinterIcyBlueSoft
        isWinter -> WinterIcyBlue
        isDark -> GlassElectricBlueSoft
        else -> GlassElectricBlue
    }
    val secondaryAccent = when {
        isWinter && isDark -> WinterSoftTealSoft
        isWinter -> WinterSoftTeal
        isDark -> GlassCyan
        else -> Color(0xFF0369A1)
    }

    val borderStroke = remember(isDark, isLite, isWinter) {
        BorderStroke(
            width = if (isDark) 1.dp else 0.75.dp,
            brush = frostedGlassBorderBrush(
                isDark = isDark,
                isLiteMode = isLite,
                accentHint = if (isWinter && isDark) WinterMutedLavenderSoft else blueAccent
            )
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .subtleGlassDepth(isDark, isLite, cornerRadius = 18.dp),
        shape = FeaturedGlassCardShape,
        color = frostedCardFill(isDark, isLite, strong = true),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 0.dp,
        border = borderStroke
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isLite) Modifier else Modifier.drawWithCache {
                        val radialGlow = Brush.radialGradient(
                            colors = listOf(
                                blueAccent.copy(alpha = if (isDark) 0.14f else 0.06f),
                                secondaryAccent.copy(alpha = if (isDark) 0.05f else 0.02f),
                                Color.Transparent
                            ),
                            center = Offset(size.width * 0.16f, size.height * 0.22f),
                            radius = size.maxDimension * 0.72f
                        )
                        val frostSheen = if (isDark) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.06f),
                                    Color.Transparent,
                                    GlassLavenderSoft.copy(alpha = 0.05f)
                                )
                            )
                        } else null
                        val topBar = Brush.horizontalGradient(
                            listOf(
                                blueAccent.copy(alpha = if (isDark) 0.80f else 0.78f),
                                secondaryAccent.copy(alpha = if (isDark) 0.60f else 0.56f)
                            )
                        )
                        val barSize = Size(size.width, 3.dp.toPx())
                        onDrawBehind {
                            if (frostSheen != null) drawRect(brush = frostSheen)
                            drawRect(brush = radialGlow)
                            drawRect(brush = topBar, topLeft = Offset.Zero, size = barSize)
                        }
                    }
                )
                .padding(horizontal = 18.dp, vertical = 22.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Weekend,
                    contentDescription = title,
                    tint = blueAccent,
                    modifier = Modifier.size(25.dp)
                )
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                if (!badgeLabel.isNullOrBlank()) {
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(blueAccent.copy(alpha = if (isDark) 0.20f else 0.10f))
                            .padding(horizontal = 9.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = blueAccent,
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                }
            }

            if (!dateLine.isNullOrBlank()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(
                            when {
                                isDark -> Color.White.copy(alpha = 0.06f)
                                isWinter -> WinterWarmCream
                                else -> Color(0xFFF1F5F9)
                            }
                        )
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.CalendarToday,
                        contentDescription = null,
                        tint = blueAccent,
                        modifier = Modifier.size(16.dp)
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = dateLine,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        if (!secondaryLine.isNullOrBlank()) {
                            Text(
                                text = secondaryLine,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = secondaryAccent
                            )
                        }
                    }
                }
            }

            Text(
                text = description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

/** Small, clear status label for Live / Upcoming / Finished classes. */
@Composable
fun CompactStatusLabel(
    status: ClassStatus,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAccentGradient.current.isDark
    val (bg, fg, label) = when (status) {
        ClassStatus.LIVE -> Triple(
            if (isDark) StatusLiveBgDark.copy(alpha = 0.85f) else StatusLiveBg,
            if (isDark) StatusLiveFgDark else StatusLiveFg,
            strings.statusLive
        )
        ClassStatus.UPCOMING -> Triple(
            if (isDark) GlassElectricBlue.copy(alpha = 0.22f) else Color(0xFFDBEAFE),
            if (isDark) GlassElectricBlueSoft else Color(0xFF1D4ED8),
            strings.statusUpcoming
        )
        ClassStatus.FINISHED -> Triple(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.65f else 1f),
            MaterialTheme.colorScheme.onSurfaceVariant,
            strings.statusFinished
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (status == ClassStatus.LIVE) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(fg)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** Matching compact status label for exams (Live / Completed). */
@Composable
fun CompactExamStatusLabel(
    isLive: Boolean,
    isCompleted: Boolean,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    if (!isLive && !isCompleted) return
    val isDark = LocalAccentGradient.current.isDark
    val bg = if (isLive) {
        if (isDark) StatusLiveBgDark.copy(alpha = 0.85f) else StatusLiveBg
    } else {
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.65f else 1f)
    }
    val fg = if (isLive) {
        if (isDark) StatusLiveFgDark else StatusLiveFg
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val label = if (isLive) strings.statusInProgress else strings.statusCompleted

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            if (isLive) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(fg)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}

/** Compact inline countdown chip ("Ends in …" / "Starts in …") placed cleanly beside class time. */
@Composable
fun CompactCountdownLabel(
    countdown: LocaleUtils.ClassCountdown,
    subjectColor: Color,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAccentGradient.current.isDark
    val bg = if (countdown.isLive) {
        if (isDark) StatusLiveBgDark.copy(alpha = 0.82f) else StatusLiveBg
    } else {
        subjectBadgeBg(subjectColor, isDark)
    }
    val fg = if (countdown.isLive) {
        if (isDark) StatusLiveFgDark else StatusLiveFg
    } else {
        subjectBadgeFg(subjectColor, isDark)
    }
    val icon = if (countdown.isLive) Icons.Outlined.Timer else Icons.Outlined.HourglassTop
    val label = if (countdown.isLive) {
        strings.endsInLabel(countdown.remainingMinutes)
    } else {
        strings.startsInLabel(countdown.remainingMinutes)
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(7.dp))
            .background(bg)
            .padding(horizontal = 8.dp, vertical = 3.dp)
            .testTag(if (countdown.isLive) "live_countdown_pill" else "upcoming_countdown_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.5.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                softWrap = false
            )
        }
    }
}
