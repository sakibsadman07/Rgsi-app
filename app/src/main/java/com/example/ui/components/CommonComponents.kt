package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FreeBreakfast
import androidx.compose.material.icons.outlined.HourglassTop
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.example.R
import com.example.data.ClassStatus
import com.example.data.DefaultScheduleData
import com.example.data.RoutineEntry
import com.example.data.parseHexColor
import com.example.ui.theme.FrostedCardShape
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.StatusLiveBg
import com.example.ui.theme.StatusLiveBgDark
import com.example.ui.theme.StatusLiveFg
import com.example.ui.theme.StatusLiveFgDark
import com.example.ui.theme.StatusWarnBg
import com.example.ui.theme.StatusWarnBgDark
import com.example.ui.theme.StatusWarnFg
import com.example.ui.theme.StatusWarnFgDark
import com.example.ui.theme.frostedCardFill
import com.example.ui.theme.frostedGlassBorder
import com.example.ui.theme.subjectBadgeBg
import com.example.ui.theme.subjectBadgeFg
import com.example.ui.theme.subjectCardBorder
import com.example.util.AppStrings
import com.example.util.LocaleUtils

/**
 * Lightweight cached diagonal specular sheen that gives cards an authentic
 * rounded-rectangle frosted glass highlight with zero per-frame allocations.
 */
fun Modifier.frostedGlassSheen(isDark: Boolean, isLiteMode: Boolean): Modifier {
    if (isLiteMode) return this
    val topHighlight = if (isDark) Color.White.copy(alpha = 0.11f) else Color.White.copy(alpha = 0.34f)
    val midHighlight = if (isDark) Color.White.copy(alpha = 0.03f) else Color.White.copy(alpha = 0.08f)
    val bottomTint = if (isDark) Color(0xFF0A1A3E).copy(alpha = 0.10f) else Color(0xFFDCEEFF).copy(alpha = 0.14f)
    return this.drawWithCache {
        val brush = Brush.linearGradient(
            colors = listOf(topHighlight, midHighlight, bottomTint),
            start = Offset.Zero,
            end = Offset(size.width, size.height)
        )
        onDrawBehind {
            drawRect(brush = brush)
        }
    }
}

/**
 * Displays the exact uploaded RGSI INSIDER institute emblem without stretching,
 * placed inside a clean white circular badge with a graceful fallback icon if unavailable.
 */
@Composable
fun RgsiLogoBadge(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "RGSI INSIDER logo"
) {
    val context = LocalContext.current
    val hasLogoDrawable = remember(context) {
        try {
            context.resources.getResourceTypeName(R.drawable.rgsi_logo) == "drawable"
        } catch (_: Exception) {
            false
        }
    }
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        shadowElevation = 1.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding((size.value * 0.08f).dp),
            contentAlignment = Alignment.Center
        ) {
            if (hasLogoDrawable) {
                Image(
                    painter = painterResource(id = R.drawable.rgsi_logo),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.School,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(size * 0.56f)
                )
            }
        }
    }
}

/**
 * Theme-aware visual wallpaper background using the optimized bundled light & dark artwork:
 * - Dark theme: deep midnight navy with layered cobalt corner waves (`bg_dark_waves`).
 * - Light theme: sky-blue geometric vertical capsules & floating rings (`bg_light_geo`).
 * - Soft atmospheric veil guarantees high readability for frosted glass cards on top.
 * - At most ONE ultra-light GPU-only specular drift (`transform` + `opacity` only),
 *   automatically disabled in Lite mode, system reduced-motion, or low-RAM Android devices.
 */
@Composable
fun RgsiPatternBackground(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val accent = LocalAccentGradient.current
    val baseBg = MaterialTheme.colorScheme.background
    val isDark = accent.isDark
    val bgDrawableRes = if (isDark) R.drawable.bg_dark_waves else R.drawable.bg_light_geo

    val disableMotionForDevice = remember(context) {
        val reducedMotion = try {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            ) == 0f
        } catch (_: Exception) {
            false
        }
        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val isLowRam = am?.isLowRamDevice == true
        reducedMotion || isLowRam
    }

    val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
    val isInForeground = lifecycleState.isAtLeast(Lifecycle.State.STARTED)

    Box(
        modifier = modifier.background(baseBg),
        contentAlignment = contentAlignment
    ) {
        Image(
            painter = painterResource(id = bgDrawableRes),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize()
        )

        // Subtle contrast veil so the artwork shines cleanly beneath frosted glass cards
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    if (isDark) {
                        Color(0xFF030829).copy(alpha = 0.14f)
                    } else {
                        Color.White.copy(alpha = 0.16f)
                    }
                )
        )

        // Single lightweight GPU-only ambient glow (transform + opacity only, 0 recompositions/frame).
        // Pauses automatically when app goes to background, in Lite mode, reduced-motion, or low-RAM devices.
        if (isInForeground && !accent.isLiteMode && !disableMotionForDevice) {
            val orbColor = if (isDark) {
                Color(0xFF2563EB).copy(alpha = 0.14f)
            } else {
                Color.White.copy(alpha = 0.22f)
            }
            val transition = rememberInfiniteTransition(label = "rgsi_bg_single")
            val progressState = transition.animateFloat(
                initialValue = 0f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 22_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Reverse
                ),
                label = "bg_drift"
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = progressState.value
                        translationX = (p - 0.5f) * 32.dp.toPx()
                        translationY = (0.5f - p) * 24.dp.toPx()
                        alpha = 0.75f + (p * 0.25f)
                    }
                    .drawWithCache {
                        val center = Offset(size.width * 0.80f, size.height * 0.18f)
                        val radius = size.minDimension * 0.58f
                        val brush = Brush.radialGradient(
                            colors = listOf(orbColor, Color.Transparent),
                            center = center,
                            radius = radius
                        )
                        onDrawBehind {
                            drawCircle(brush = brush, radius = radius, center = center)
                        }
                    }
            )
        }
        content()
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutinePeriodCard(
    entry: RoutineEntry,
    strings: AppStrings,
    modifier: Modifier = Modifier,
    status: ClassStatus? = null,
    nowMillis: Long? = null,
    showBreakdownDefault: Boolean = false
) {
    val accent = LocalAccentGradient.current
    val subjectColor = DefaultScheduleData.resolveSubjectColor(entry.subject, entry.subjectColorHex)
    var expanded by remember(entry.id) { mutableStateOf(showBreakdownDefault) }
    val subSlots = remember(entry.startPeriod, entry.endPeriod) {
        LocaleUtils.subPeriodBreakdown(entry)
    }
    val minuteBucket = nowMillis?.div(60_000L)
    val countdown = remember(entry.id, entry.startTime, entry.endTime, minuteBucket, status) {
        if (nowMillis != null && !entry.freePeriod && status != null && status != ClassStatus.FINISHED) {
            LocaleUtils.computeClassCountdown(entry, nowMillis)
        } else {
            null
        }
    }

    if (entry.freePeriod) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("free_period_card_${entry.id}"),
            shape = FrostedCardShape,
            color = frostedCardFill(accent.isDark, accent.isLiteMode),
            border = BorderStroke(1.dp, frostedGlassBorder(accent.isDark, accent.isLiteMode))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .frostedGlassSheen(accent.isDark, accent.isLiteMode)
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FreeBreakfast,
                        contentDescription = strings.freePeriodLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = LocaleUtils.periodLabel(entry, strings.lang),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• ${LocaleUtils.formatTimeRange(entry.startTime, entry.endTime, strings.lang)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.freePeriodLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = strings.freePeriodDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                }
                if (status != null) {
                    StatusBadge(status = status, strings = strings)
                }
            }
        }
        return
    }

    val borderColor = if (status == ClassStatus.LIVE) {
        if (accent.isDark) StatusLiveFgDark.copy(alpha = 0.82f) else StatusLiveFg.copy(alpha = 0.72f)
    } else {
        frostedGlassBorder(accent.isDark, accent.isLiteMode, subjectColor)
    }
    val badgeBg = subjectBadgeBg(subjectColor, accent.isDark)
    val badgeFg = subjectBadgeFg(subjectColor, accent.isDark)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("routine_card_${entry.id}")
            .then(
                if (entry.isCombined) {
                    Modifier.clickable { expanded = !expanded }
                } else Modifier
            ),
        shape = FrostedCardShape,
        color = frostedCardFill(accent.isDark, accent.isLiteMode),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 0.dp,
        border = BorderStroke(if (status == ClassStatus.LIVE) 1.5.dp else 1.1.dp, borderColor)
    ) {
        // Draw frosted glass specular sheen + 6.dp left subject-color accent stripe in DrawScope
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlassSheen(accent.isDark, accent.isLiteMode)
                .drawBehind {
                    drawRect(
                        color = subjectColor,
                        topLeft = Offset.Zero,
                        size = Size(6.dp.toPx(), size.height)
                    )
                }
                .padding(start = 20.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
                // Top metadata row: period badge + duration + status chip (wraps cleanly on narrow screens)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeBg,
                            border = BorderStroke(0.6.dp, subjectColor.copy(alpha = if (accent.isDark) 0.4f else 0.25f))
                        ) {
                            Text(
                                text = LocaleUtils.periodLabel(entry, strings.lang),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeFg,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = LocaleUtils.durationLabel(entry, strings.lang),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (status != null) {
                            StatusBadge(status = status, strings = strings)
                        }
                        if (entry.isCombined) {
                            Icon(
                                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = strings.combinedBreakdown,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Subject title with small subject-color highlight dot
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(subjectColor)
                    )
                    Text(
                        text = entry.subject,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                }

                // Live / Upcoming local-time countdown pill (hidden when Finished)
                if (countdown != null) {
                    ClassCountdownPill(
                        countdown = countdown,
                        subjectColor = subjectColor,
                        strings = strings
                    )
                }

                // Time + Room row
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MetaIconText(
                        icon = Icons.Outlined.Schedule,
                        text = LocaleUtils.formatTimeRange(entry.startTime, entry.endTime, strings.lang)
                    )
                    if (entry.room.isNotBlank()) {
                        MetaIconText(
                            icon = Icons.Outlined.MeetingRoom,
                            text = "${strings.room}: ${LocaleUtils.localizeDigits(entry.room, strings.lang)}"
                        )
                    }
                }

                // Teacher + Note row
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (entry.teacher.isNotBlank()) {
                        val teacherLabel = if (entry.teacherCode.isNotBlank()) {
                            "${entry.teacher} (${entry.teacherCode})"
                        } else entry.teacher
                        MetaIconText(
                            icon = Icons.Outlined.Person,
                            text = teacherLabel
                        )
                    }
                    if (!entry.note.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.StickyNote2,
                                    contentDescription = strings.note,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = entry.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Combined 45-min slot breakdown
                if (entry.isCombined && subSlots.isNotEmpty()) {
                    if (accent.isLiteMode) {
                        if (expanded) {
                            SubPeriodBreakdownChips(subSlots, subjectColor, strings)
                        }
                    } else {
                        AnimatedVisibility(visible = expanded) {
                            SubPeriodBreakdownChips(subSlots, subjectColor, strings)
                        }
                    }
                }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubPeriodBreakdownChips(
    subSlots: List<Triple<Int, String, String>>,
    subjectColor: Color,
    strings: AppStrings
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = strings.combinedBreakdown,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            subSlots.forEach { (period, start, end) ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(0.5.dp, subjectColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "P${LocaleUtils.num(period, strings.lang)} • ${LocaleUtils.formatTimeRange(start, end, strings.lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MetaIconText(
    icon: ImageVector,
    text: String,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = tint
        )
    }
}

@Composable
fun ClassCountdownPill(
    countdown: LocaleUtils.ClassCountdown,
    subjectColor: Color,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAccentGradient.current.isDark
    val bg = if (countdown.isLive) {
        if (isDark) StatusLiveBgDark else StatusLiveBg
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

    Surface(
        modifier = modifier.testTag(if (countdown.isLive) "live_countdown_pill" else "upcoming_countdown_pill"),
        shape = RoundedCornerShape(999.dp),
        color = bg,
        border = BorderStroke(0.6.dp, fg.copy(alpha = if (isDark) 0.42f else 0.25f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fg,
                modifier = Modifier.size(13.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StatusBadge(
    status: ClassStatus,
    strings: AppStrings
) {
    val isDark = LocalAccentGradient.current.isDark
    val (bg, fg, label) = when (status) {
        ClassStatus.LIVE -> Triple(
            if (isDark) StatusLiveBgDark else StatusLiveBg,
            if (isDark) StatusLiveFgDark else StatusLiveFg,
            strings.statusLive
        )
        ClassStatus.UPCOMING -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            strings.statusUpcoming
        )
        ClassStatus.FINISHED -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            strings.statusFinished
        )
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            when (status) {
                ClassStatus.LIVE -> Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(fg)
                )
                ClassStatus.UPCOMING -> Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(12.dp)
                )
                ClassStatus.FINISHED -> Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1
            )
        }
    }
}

@Composable
fun SyncStatusBanner(
    isFromCache: Boolean,
    isFromCloud: Boolean,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAccentGradient.current.isDark
    if (!isFromCache && isFromCloud) return

    val (bg, fg, label) = if (isFromCache) {
        Triple(
            if (isDark) StatusWarnBgDark else StatusWarnBg,
            if (isDark) StatusWarnFgDark else StatusWarnFg,
            strings.offlineBanner
        )
    } else {
        Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            strings.bundledBanner
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sync_status_banner"),
        shape = RoundedCornerShape(14.dp),
        color = bg.copy(alpha = if (isDark) 0.82f else 0.90f),
        border = BorderStroke(0.9.dp, frostedGlassBorder(isDark, LocalAccentGradient.current.isLiteMode))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Outlined.EventBusy,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentGradient.current
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = FrostedCardShape,
        color = frostedCardFill(accent.isDark, accent.isLiteMode),
        border = BorderStroke(1.1.dp, frostedGlassBorder(accent.isDark, accent.isLiteMode))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlassSheen(accent.isDark, accent.isLiteMode)
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CreditFooter(
    strings: AppStrings,
    modifier: Modifier = Modifier,
    extraBottomPadding: Dp = 88.dp
) {
    val context = LocalContext.current
    val accent = LocalAccentGradient.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 12.dp, bottom = 12.dp + extraBottomPadding),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            shape = RoundedCornerShape(999.dp),
            color = frostedCardFill(accent.isDark, accent.isLiteMode, strong = false),
            border = BorderStroke(0.8.dp, frostedGlassBorder(accent.isDark, accent.isLiteMode))
        ) {
            Text(
                text = strings.createdBy,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
                textDecoration = TextDecoration.Underline,
                modifier = Modifier
                    .clip(RoundedCornerShape(999.dp))
                    .clickable {
                        try {
                            val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DefaultScheduleData.CREDIT_URL))
                            context.startActivity(intent)
                        } catch (_: Exception) {
                            // Safe no-op if no browser is installed
                        }
                    }
                    .padding(horizontal = 14.dp, vertical = 6.dp)
                    .testTag("credit_link")
            )
        }
    }
}

data class FloatingGlassNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val selected: Boolean,
    val onClick: () -> Unit
)

/**
 * iPhone-inspired floating "Liquid Glass" (glass-on-glass) bottom navigation pill dock.
 * Floats cleanly above the wallpaper and scrolled cards with a beveled specular rim
 * and a nested luminous glass lens pill highlighting the active tab.
 * Uses cached DrawScope gradients for smooth 60fps performance even on low-end phones.
 */
@Composable
fun FloatingGlassBottomBar(
    items: List<FloatingGlassNavItem>,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentGradient.current
    val isDark = accent.isDark
    val isLite = accent.isLiteMode
    val primary = MaterialTheme.colorScheme.primary
    val primaryContainer = MaterialTheme.colorScheme.primaryContainer
    val onSurface = MaterialTheme.colorScheme.onSurface

    val dockShape = RoundedCornerShape(32.dp)
    val lensShape = RoundedCornerShape(24.dp)

    val dockFill = when {
        isLite -> MaterialTheme.colorScheme.surface
        isDark -> Color(0x8E091633)
        else -> Color(0x96FFFFFF)
    }

    val outerRimBrush = remember(isDark, isLite) {
        if (isLite) {
            Brush.verticalGradient(
                listOf(
                    if (isDark) Color(0xFF2B4373) else Color(0xFFC5D8EC),
                    if (isDark) Color(0xFF1F345C) else Color(0xFFC5D8EC)
                )
            )
        } else if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.36f),
                    Color.White.copy(alpha = 0.12f),
                    Color(0xFF60A5FA).copy(alpha = 0.24f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    Color.White.copy(alpha = 0.58f),
                    Color(0xFFBAE6FD).copy(alpha = 0.72f)
                )
            )
        }
    }

    val lensRimBrush = remember(isDark, isLite, primary) {
        if (isLite) {
            Brush.verticalGradient(listOf(primary.copy(alpha = 0.25f), primary.copy(alpha = 0.25f)))
        } else if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.44f),
                    primary.copy(alpha = 0.24f),
                    Color.White.copy(alpha = 0.14f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.98f),
                    Color.White.copy(alpha = 0.65f),
                    primary.copy(alpha = 0.26f)
                )
            )
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(66.dp)
                .testTag("floating_glass_bottom_bar"),
            shape = dockShape,
            color = dockFill,
            shadowElevation = if (isLite) 2.dp else if (isDark) 8.dp else 12.dp,
            border = BorderStroke(1.25.dp, outerRimBrush)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isLite) Modifier else Modifier.drawWithCache {
                            val glassSheen = Brush.verticalGradient(
                                colors = if (isDark) {
                                    listOf(
                                        Color.White.copy(alpha = 0.20f),
                                        Color.White.copy(alpha = 0.04f),
                                        Color(0xFF3B82F6).copy(alpha = 0.09f)
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.62f),
                                        Color.White.copy(alpha = 0.14f),
                                        Color(0xFFE0F2FE).copy(alpha = 0.30f)
                                    )
                                }
                            )
                            val rimLineColor = Color.White.copy(alpha = if (isDark) 0.28f else 0.78f)
                            onDrawBehind {
                                drawRect(brush = glassSheen)
                                // Subtle upper specular reflection line inside the glass pill
                                drawLine(
                                    color = rimLineColor,
                                    start = Offset(size.width * 0.08f, 1.5.dp.toPx()),
                                    end = Offset(size.width * 0.92f, 1.5.dp.toPx()),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        }
                    )
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                items.forEach { item ->
                    val targetContentColor = if (item.selected) {
                        primary
                    } else {
                        onSurface.copy(alpha = if (isDark) 0.78f else 0.72f)
                    }
                    val contentColor = if (isLite) {
                        targetContentColor
                    } else {
                        animateColorAsState(
                            targetValue = targetContentColor,
                            animationSpec = tween(durationMillis = 160),
                            label = "nav_item_color"
                        ).value
                    }
                    val lensBg = if (item.selected) {
                        when {
                            isLite -> primaryContainer
                            isDark -> Color.White.copy(alpha = 0.18f)
                            else -> Color.White.copy(alpha = 0.72f)
                        }
                    } else {
                        Color.Transparent
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(lensShape)
                            .then(
                                if (item.selected) {
                                    Modifier
                                        .background(lensBg, lensShape)
                                        .then(
                                            if (isLite) Modifier else Modifier.drawWithCache {
                                                val lensGlow = Brush.verticalGradient(
                                                    colors = if (isDark) {
                                                        listOf(
                                                            Color.White.copy(alpha = 0.18f),
                                                            primary.copy(alpha = 0.16f)
                                                        )
                                                    } else {
                                                        listOf(
                                                            Color.White.copy(alpha = 0.75f),
                                                            primaryContainer.copy(alpha = 0.45f)
                                                        )
                                                    }
                                                )
                                                onDrawBehind { drawRect(brush = lensGlow) }
                                            }
                                        )
                                        .border(1.dp, lensRimBrush, lensShape)
                                } else Modifier
                            )
                            .clickable(onClick = item.onClick)
                            .testTag("nav_tab_${item.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier.padding(horizontal = 2.dp)
                        ) {
                            Icon(
                                imageVector = if (item.selected) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = contentColor,
                                modifier = Modifier.size(if (item.selected) 23.dp else 21.dp)
                            )
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (item.selected) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Floating transparent "Liquid Glass" top app bar housing the RGSI INSIDER emblem,
 * title/semester subtitle, glass language toggle pill, and settings button.
 * Styled to match [FloatingGlassBottomBar] with cached DrawScope gradients.
 */
@Composable
fun FloatingGlassTopBar(
    title: String,
    subtitle: String,
    logoContentDescription: String,
    languageToggleLabel: String,
    settingsContentDescription: String,
    onToggleLanguage: () -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier,
    showBackButton: Boolean = false,
    onBackClick: () -> Unit = {}
) {
    val accent = LocalAccentGradient.current
    val isDark = accent.isDark
    val isLite = accent.isLiteMode
    val barShape = RoundedCornerShape(28.dp)

    val barFill = when {
        isLite -> MaterialTheme.colorScheme.surface
        isDark -> Color(0x88091633)
        else -> Color(0x8CFFFFFF)
    }

    val outerRimBrush = remember(isDark, isLite) {
        if (isLite) {
            Brush.verticalGradient(
                listOf(
                    if (isDark) Color(0xFF2B4373) else Color(0xFFC5D8EC),
                    if (isDark) Color(0xFF1F345C) else Color(0xFFC5D8EC)
                )
            )
        } else if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.36f),
                    Color.White.copy(alpha = 0.12f),
                    Color(0xFF60A5FA).copy(alpha = 0.24f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.96f),
                    Color.White.copy(alpha = 0.56f),
                    Color(0xFFBAE6FD).copy(alpha = 0.70f)
                )
            )
        }
    }

    val pillFill = when {
        isLite -> MaterialTheme.colorScheme.surfaceVariant
        isDark -> Color.White.copy(alpha = 0.14f)
        else -> Color.White.copy(alpha = 0.68f)
    }
    val pillBorder = when {
        isLite -> Color.Transparent
        isDark -> Color.White.copy(alpha = 0.24f)
        else -> Color.White.copy(alpha = 0.92f)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .height(60.dp)
                .testTag("floating_glass_top_bar"),
            shape = barShape,
            color = barFill,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = if (isLite) 2.dp else if (isDark) 6.dp else 10.dp,
            border = BorderStroke(1.25.dp, outerRimBrush)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isLite) Modifier else Modifier.drawWithCache {
                            val glassSheen = Brush.verticalGradient(
                                colors = if (isDark) {
                                    listOf(
                                        Color.White.copy(alpha = 0.18f),
                                        Color.White.copy(alpha = 0.04f),
                                        Color(0xFF3B82F6).copy(alpha = 0.08f)
                                    )
                                } else {
                                    listOf(
                                        Color.White.copy(alpha = 0.58f),
                                        Color.White.copy(alpha = 0.12f),
                                        Color(0xFFE0F2FE).copy(alpha = 0.26f)
                                    )
                                }
                            )
                            val rimLineColor = Color.White.copy(alpha = if (isDark) 0.28f else 0.78f)
                            onDrawBehind {
                                drawRect(brush = glassSheen)
                                drawLine(
                                    color = rimLineColor,
                                    start = Offset(size.width * 0.08f, 1.5.dp.toPx()),
                                    end = Offset(size.width * 0.92f, 1.5.dp.toPx()),
                                    strokeWidth = 1.dp.toPx()
                                )
                            }
                        }
                    )
                    .padding(start = if (showBackButton) 4.dp else 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (showBackButton) {
                    IconButton(
                        onClick = onBackClick,
                        modifier = Modifier.testTag("admin_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Back",
                            tint = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    RgsiLogoBadge(
                        size = 34.dp,
                        contentDescription = logoContentDescription
                    )
                    Column(horizontalAlignment = Alignment.Start) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleLanguage)
                        .testTag("topbar_language_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = pillFill,
                        border = BorderStroke(0.9.dp, pillBorder)
                    ) {
                        Text(
                            text = languageToggleLabel,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                        )
                    }
                }

                IconButton(
                    onClick = onOpenSettings,
                    modifier = Modifier.testTag("topbar_settings_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Settings,
                        contentDescription = settingsContentDescription,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(22.dp)
                    )
                }
            }
        }
    }
}

