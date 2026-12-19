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
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.Timer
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
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.ClassStatus
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.StatusLiveBg
import com.example.ui.theme.StatusLiveBgDark
import com.example.ui.theme.StatusLiveFg
import com.example.ui.theme.StatusLiveFgDark
import com.example.ui.theme.subjectBadgeBg
import com.example.ui.theme.subjectBadgeFg
import com.example.util.AppStrings
import com.example.util.LocaleUtils

/** Shared compact corner radius for routine, teacher, calendar & exam cards. */
val ScheduleCardShape = RoundedCornerShape(16.dp)

/** Clean high-contrast surface color distinctly separated from the light/dark page wallpaper. */
fun scheduleCardSurfaceColor(
    isDark: Boolean,
    isLiteMode: Boolean,
    elevated: Boolean = false
): Color {
    if (isLiteMode) {
        return if (isDark) Color(0xFF0E1B3A) else Color(0xFFFFFFFF)
    }
    return if (isDark) {
        if (elevated) Color(0xF5122347) else Color(0xEC0E1B3A)
    } else {
        if (elevated) Color(0xFFFFFFFF) else Color(0xF7FFFFFF)
    }
}

/** Minimal hairline border; highlights subtly in live green only while a class is active. */
fun scheduleCardBorder(
    isDark: Boolean,
    isLive: Boolean = false
): BorderStroke {
    if (isLive) {
        val liveEdge = if (isDark) StatusLiveFgDark.copy(alpha = 0.55f) else StatusLiveFg.copy(alpha = 0.45f)
        return BorderStroke(1.dp, liveEdge)
    }
    val neutralEdge = if (isDark) {
        Color.White.copy(alpha = 0.11f)
    } else {
        Color(0xFFC4D7EC)
    }
    return BorderStroke(0.8.dp, neutralEdge)
}

/** Thin horizontal subject-color indicator bar drawn along the top edge inside a clipped card. */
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
 * Unified compact mobile-first card container shared across Home, Routine, Teacher, Calendar, and Exams.
 * Uses a clean surface, hairline border, and a thin top subject-color indicator bar instead of thick stripes.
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
    horizontalPadding: Dp = 14.dp,
    verticalPadding: Dp = 10.dp,
    verticalSpacing: Dp = 4.dp,
    content: @Composable ColumnScope.() -> Unit
) {
    val accent = LocalAccentGradient.current
    val surfaceColor = remember(accent.isDark, accent.isLiteMode, elevated) {
        scheduleCardSurfaceColor(accent.isDark, accent.isLiteMode, elevated)
    }
    val borderStroke = remember(accent.isDark, isLive) {
        scheduleCardBorder(accent.isDark, isLive)
    }
    val indicatorColor = when {
        accentColor == null -> null
        isMuted -> accentColor.copy(alpha = 0.36f)
        else -> accentColor
    }
    val interactionSource = remember { MutableInteractionSource() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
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
                .then(
                    if (indicatorColor != null) Modifier.topAccentIndicator(indicatorColor) else Modifier
                )
                .then(if (isMuted) Modifier.alpha(0.76f) else Modifier)
                .padding(horizontal = horizontalPadding, vertical = verticalPadding),
            verticalArrangement = Arrangement.spacedBy(verticalSpacing),
            content = content
        )
    }
}

/** Small, quiet status label for Live / Upcoming / Finished classes. */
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
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (isDark) 0.72f else 0.85f),
            MaterialTheme.colorScheme.onPrimaryContainer,
            strings.statusUpcoming
        )
        ClassStatus.FINISHED -> Triple(
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.65f else 0.85f),
            MaterialTheme.colorScheme.onSurfaceVariant,
            strings.statusFinished
        )
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (status == ClassStatus.LIVE) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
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
        MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (isDark) 0.65f else 0.85f)
    }
    val fg = if (isLive) {
        if (isDark) StatusLiveFgDark else StatusLiveFg
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }
    val label = if (isLive) strings.statusInProgress else strings.statusCompleted

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (isLive) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(fg)
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(11.dp)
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

/** Compact inline countdown pill ("Ends in …" / "Starts in …") placed cleanly beside class time. */
@Composable
fun CompactCountdownLabel(
    countdown: LocaleUtils.ClassCountdown,
    subjectColor: Color,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAccentGradient.current.isDark
    val bg = if (countdown.isLive) {
        if (isDark) StatusLiveBgDark.copy(alpha = 0.80f) else StatusLiveBg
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
            .clip(RoundedCornerShape(6.dp))
            .background(bg)
            .padding(horizontal = 6.dp, vertical = 2.dp)
            .testTag(if (countdown.isLive) "live_countdown_pill" else "upcoming_countdown_pill")
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(12.dp)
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
