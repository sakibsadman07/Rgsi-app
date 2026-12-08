package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.lifecycle.repeatOnLifecycle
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
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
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
 * Displays the bundled RGSI INSIDER institute emblem without stretching,
 * placed inside a clean white circular badge (zero elevation shadow overhead).
 */
@Composable
fun RgsiLogoBadge(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "RGSI INSIDER logo"
) {
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)
    val badgeBorder = remember(borderColor) { BorderStroke(1.dp, borderColor) }
    val innerPad = remember(size) { (size.value * 0.08f).dp }

    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Color.White,
        border = badgeBorder,
        shadowElevation = 0.dp
    ) {
        Image(
            painter = painterResource(id = R.drawable.rgsi_logo),
            contentDescription = contentDescription,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPad)
        )
    }
}

/**
 * Theme-aware visual wallpaper background using the optimized `drawable-nodpi` artwork:
 * - Dark theme: deep midnight navy with layered cobalt corner waves (`bg_dark_waves`).
 * - Light theme: sky-blue geometric vertical capsules & floating rings (`bg_light_geo`).
 * - Merges the atmospheric contrast veil and subtle top-right ambient highlight into a
 *   single cached `drawWithCache` pass on the Image (eliminates extra layout nodes,
 *   cuts full-screen overdraw, and avoids per-frame infinite GPU wakeups during 90Hz+ scroll).
 */
@Composable
fun RgsiPatternBackground(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    val accent = LocalAccentGradient.current
    val isDark = accent.isDark
    val isLite = accent.isLiteMode
    val reduceMotion = accent.reduceMotion
    val bgDrawableRes = if (isDark) R.drawable.bg_dark_waves else R.drawable.bg_light_geo
    val veilColor = if (isDark) {
        Color(0xFF030829).copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.16f)
    }
    val orbColor = if (isDark) {
        Color(0xFF2563EB).copy(alpha = 0.14f)
    } else {
        Color.White.copy(alpha = 0.22f)
    }

    val ambientState = remember { AmbientMotionState() }
    val nestedScrollConn = remember(ambientState) {
        object : androidx.compose.ui.input.nestedscroll.NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
            ): Offset {
                if (available.x != 0f || available.y != 0f) {
                    ambientState.markScrollActive()
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: androidx.compose.ui.unit.Velocity): androidx.compose.ui.unit.Velocity {
                if (available.x != 0f || available.y != 0f) {
                    ambientState.markScrollActive()
                }
                return androidx.compose.ui.unit.Velocity.Zero
            }
        }
    }

    // Automatically resume ambient motion 240ms after the last scroll event settles
    androidx.compose.runtime.LaunchedEffect(ambientState.isScrolling, ambientState.lastScrollEventMillis) {
        if (ambientState.isScrolling) {
            kotlinx.coroutines.delay(240L)
            ambientState.markScrollIdle()
        }
    }

    // Ultra-light, slow (18s) ambient glow drift driven strictly in GPU graphicsLayer phase:
    // - Paused in background via repeatOnLifecycle(STARTED)
    // - Paused immediately while scrolling/flinging
    // - Disabled in Lite mode / system reduced-motion
    // - Auto-throttled if repeated slow frames (>42ms) indicate device lag
    val driftPhase = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val shouldAnimateAmbient = !isLite && !reduceMotion && !ambientState.isScrolling && !ambientState.isThrottledForJank
    androidx.compose.runtime.LaunchedEffect(lifecycleOwner, shouldAnimateAmbient) {
        if (!shouldAnimateAmbient) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(androidx.lifecycle.Lifecycle.State.STARTED) {
            var lastFrameNs = 0L
            var consecutiveSlowFrames = 0
            val cycleSeconds = 18f
            while (true) {
                androidx.compose.runtime.withFrameNanos { frameNs ->
                    if (lastFrameNs != 0L) {
                        val dtMs = (frameNs - lastFrameNs) / 1_000_000f
                        if (dtMs in 42f..500f) {
                            consecutiveSlowFrames++
                            if (consecutiveSlowFrames >= 6) {
                                ambientState.throttleAmbientForSession()
                            }
                        } else if (dtMs < 32f) {
                            consecutiveSlowFrames = 0
                        }
                        val dtSec = (dtMs / 1000f).coerceIn(0f, 0.05f)
                        driftPhase.floatValue = (driftPhase.floatValue + dtSec / cycleSeconds) % 1f
                    }
                    lastFrameNs = frameNs
                }
            }
        }
    }

    androidx.compose.runtime.CompositionLocalProvider(LocalAmbientMotionState provides ambientState) {
        Box(
            modifier = modifier.then(
                if (isLite || reduceMotion) Modifier
                else Modifier.nestedScroll(nestedScrollConn)
            ),
            contentAlignment = contentAlignment
        ) {
            // Static cached wallpaper + subtle veil (zero per-frame re-decode)
            Image(
                painter = painterResource(id = bgDrawableRes),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        onDrawWithContent {
                            drawContent()
                            drawRect(color = veilColor)
                        }
                    }
            )
            // Separate lightweight GPU-composited radial glow layer (transform + opacity only)
            if (!isLite) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            val angle = driftPhase.floatValue * (Math.PI * 2.0)
                            translationX = (kotlin.math.sin(angle) * 18f).toFloat()
                            translationY = (kotlin.math.cos(angle) * 14f).toFloat()
                            alpha = 0.86f + (0.14f * kotlin.math.sin(angle).toFloat())
                        }
                        .drawWithCache {
                            val glowCenter = Offset(size.width * 0.80f, size.height * 0.18f)
                            val glowRadius = size.minDimension * 0.58f
                            val glowBrush = Brush.radialGradient(
                                colors = listOf(orbColor, Color.Transparent),
                                center = glowCenter,
                                radius = glowRadius
                            )
                            onDrawBehind {
                                drawCircle(brush = glowBrush, radius = glowRadius, center = glowCenter)
                            }
                        }
                )
            }
            content()
        }
    }
}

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
    val subjectColor = remember(entry.subject, entry.subjectColorHex) {
        DefaultScheduleData.resolveSubjectColor(entry.subject, entry.subjectColorHex)
    }
    var expanded by remember(entry.id) { mutableStateOf(showBreakdownDefault) }
    val subSlots = remember(entry.startPeriod, entry.endPeriod) {
        LocaleUtils.subPeriodBreakdown(entry)
    }
    val periodText = remember(entry.startPeriod, entry.endPeriod, strings.lang) {
        LocaleUtils.periodLabel(entry, strings.lang)
    }
    val durationText = remember(entry.startPeriod, entry.endPeriod, strings.lang) {
        LocaleUtils.durationLabel(entry, strings.lang)
    }
    val timeRangeText = remember(entry.startTime, entry.endTime, strings.lang) {
        LocaleUtils.formatTimeRange(entry.startTime, entry.endTime, strings.lang)
    }
    val roomText = remember(entry.room, strings.room, strings.lang) {
        if (entry.room.isNotBlank()) "${strings.room}: ${LocaleUtils.localizeDigits(entry.room, strings.lang)}" else null
    }
    val teacherLabel = remember(entry.teacher, entry.teacherCode) {
        if (entry.teacher.isNotBlank()) {
            if (entry.teacherCode.isNotBlank()) "${entry.teacher} (${entry.teacherCode})" else entry.teacher
        } else null
    }
    val minuteBucket = nowMillis?.div(60_000L)
    val countdown = remember(entry.id, entry.startTime, entry.endTime, minuteBucket, status) {
        if (nowMillis != null && !entry.freePeriod && status != null && status != ClassStatus.FINISHED) {
            LocaleUtils.computeClassCountdown(entry, nowMillis)
        } else {
            null
        }
    }

    val cardFill = frostedCardFill(accent.isDark, accent.isLiteMode)

    if (entry.freePeriod) {
        val freeBorderColor = frostedGlassBorder(accent.isDark, accent.isLiteMode)
        val freeBorder = remember(freeBorderColor) { BorderStroke(1.dp, freeBorderColor) }
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("free_period_card_${entry.id}"),
            shape = FrostedCardShape,
            color = cardFill,
            border = freeBorder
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
                            text = periodText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Text(
                            text = "• $timeRangeText",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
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

    val isLive = status == ClassStatus.LIVE
    val borderColor = if (isLive) {
        if (accent.isDark) StatusLiveFgDark.copy(alpha = 0.82f) else StatusLiveFg.copy(alpha = 0.72f)
    } else {
        frostedGlassBorder(accent.isDark, accent.isLiteMode, subjectColor)
    }
    val cardBorder = remember(isLive, borderColor) {
        BorderStroke(if (isLive) 1.5.dp else 1.1.dp, borderColor)
    }
    val badgeBg = remember(subjectColor, accent.isDark) { subjectBadgeBg(subjectColor, accent.isDark) }
    val badgeFg = remember(subjectColor, accent.isDark) { subjectBadgeFg(subjectColor, accent.isDark) }
    val badgeBorder = remember(subjectColor, accent.isDark) {
        BorderStroke(0.6.dp, subjectColor.copy(alpha = if (accent.isDark) 0.4f else 0.25f))
    }

    val cardInteraction = remember { MutableInteractionSource() }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(
                if (entry.isCombined) {
                    Modifier
                        .pressScaleFeedback(cardInteraction, accent.reduceMotion, pressedScale = 0.982f)
                        .clickable(
                            interactionSource = cardInteraction,
                            indication = androidx.compose.material3.ripple()
                        ) { expanded = !expanded }
                } else Modifier
            )
            .testTag("routine_card_${entry.id}"),
        shape = FrostedCardShape,
        color = cardFill,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 0.dp,
        border = cardBorder
    ) {
        // Cached frosted glass specular sheen + 6.dp left subject-color accent stripe
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlassSheen(accent.isDark, accent.isLiteMode)
                .drawWithCache {
                    val stripeSize = Size(6.dp.toPx(), size.height)
                    onDrawBehind {
                        drawRect(
                            color = subjectColor,
                            topLeft = Offset.Zero,
                            size = stripeSize
                        )
                    }
                }
                .padding(start = 20.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Single-pass top metadata row: period badge + duration + status chip
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeBg,
                        border = badgeBorder
                    ) {
                        Text(
                            text = periodText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = badgeFg,
                            maxLines = 1,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    Text(
                        text = durationText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                if (status != null || entry.isCombined) {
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
                if (entry.subjectCode.isNotBlank()) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = if (accent.isDark) 0.55f else 0.72f)
                    ) {
                        Text(
                            text = LocaleUtils.localizeDigits(entry.subjectCode, strings.lang),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            // Live / Upcoming local-time countdown pill (hidden when Finished)
            if (countdown != null) {
                ClassCountdownPill(
                    countdown = countdown,
                    subjectColor = subjectColor,
                    strings = strings
                )
            }

            // Single-pass Time + Room row
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetaIconText(
                    icon = Icons.Outlined.Schedule,
                    text = timeRangeText
                )
                if (roomText != null) {
                    MetaIconText(
                        icon = Icons.Outlined.MeetingRoom,
                        text = roomText,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                }
            }

            // Single-pass Teacher + Note row
            if (teacherLabel != null || !entry.note.isNullOrBlank()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    if (teacherLabel != null) {
                        MetaIconText(
                            icon = Icons.Outlined.Person,
                            text = teacherLabel,
                            modifier = Modifier.weight(1f, fill = false)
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
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
            }

            // Combined 45-min slot breakdown
            if (entry.isCombined && subSlots.isNotEmpty()) {
                if (accent.reduceMotion) {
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
    modifier: Modifier = Modifier,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        modifier = modifier,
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
            color = tint,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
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

@Immutable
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
        val haloColor = if (isDark) Color(0x42000614) else Color(0x1C0F2942)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .height(66.dp)
                .then(
                    if (isLite) Modifier else Modifier.drawWithCache {
                        val cr = CornerRadius(32.dp.toPx(), 32.dp.toPx())
                        val yOff = 3.dp.toPx()
                        onDrawBehind {
                            drawRoundRect(
                                color = haloColor,
                                topLeft = Offset(0f, yOff),
                                size = size,
                                cornerRadius = cr
                            )
                        }
                    }
                )
                .testTag("floating_glass_bottom_bar"),
            shape = dockShape,
            color = dockFill,
            shadowElevation = 0.dp,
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
                    val reduceMotion = accent.reduceMotion
                    val tabInteraction = remember(item.route) { MutableInteractionSource() }
                    val targetContentColor = if (item.selected) {
                        primary
                    } else {
                        onSurface.copy(alpha = if (isDark) 0.78f else 0.72f)
                    }
                    val contentColor = if (reduceMotion) {
                        targetContentColor
                    } else {
                        animateColorAsState(
                            targetValue = targetContentColor,
                            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                            label = "nav_item_color"
                        ).value
                    }
                    // Use GPU scale instead of changing layout dp size to avoid relayout on tab switch
                    val iconScale = if (reduceMotion) {
                        if (item.selected) 1.06f else 1f
                    } else {
                        animateFloatAsState(
                            targetValue = if (item.selected) 1.08f else 1f,
                            animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
                            label = "nav_icon_scale"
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
                            .pressScaleFeedback(tabInteraction, reduceMotion, pressedScale = 0.94f)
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
                            .clickable(
                                interactionSource = tabInteraction,
                                indication = androidx.compose.material3.ripple(),
                                onClick = item.onClick
                            )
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
                                modifier = Modifier
                                    .size(22.dp)
                                    .graphicsLayer {
                                        scaleX = iconScale
                                        scaleY = iconScale
                                    }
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
        val haloColor = if (isDark) Color(0x38000614) else Color(0x180F2942)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .height(60.dp)
                .then(
                    if (isLite) Modifier else Modifier.drawWithCache {
                        val cr = CornerRadius(28.dp.toPx(), 28.dp.toPx())
                        val yOff = 2.5.dp.toPx()
                        onDrawBehind {
                            drawRoundRect(
                                color = haloColor,
                                topLeft = Offset(0f, yOff),
                                size = size,
                                cornerRadius = cr
                            )
                        }
                    }
                )
                .testTag("floating_glass_top_bar"),
            shape = barShape,
            color = barFill,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 0.dp,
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

                val langInteraction = remember { MutableInteractionSource() }
                val settingsInteraction = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .size(width = 48.dp, height = 48.dp)
                        .pressScaleFeedback(langInteraction, accent.reduceMotion, pressedScale = 0.93f)
                        .clip(CircleShape)
                        .clickable(
                            interactionSource = langInteraction,
                            indication = androidx.compose.material3.ripple(bounded = true),
                            onClick = onToggleLanguage
                        )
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
                    interactionSource = settingsInteraction,
                    modifier = Modifier
                        .pressScaleFeedback(settingsInteraction, accent.reduceMotion, pressedScale = 0.92f)
                        .testTag("topbar_settings_button")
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

/**
 * Compact frosted glass banner shown when Teacher View filter is active,
 * allowing one-tap reset back to the full department routine.
 */
@Composable
fun TeacherViewBanner(
    teacherLabel: String,
    strings: AppStrings,
    onClearTeacherView: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentGradient.current
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("teacher_view_banner"),
        shape = RoundedCornerShape(16.dp),
        color = if (accent.isDark) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f)
        } else {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.86f)
        },
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.Person,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp)
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = strings.teacherViewLabel,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    fontWeight = FontWeight.SemiBold
                )
                Text(
                    text = teacherLabel,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = if (accent.isDark) 0.35f else 0.85f),
                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .clickable(onClick = onClearTeacherView)
                    .testTag("clear_teacher_view_button")
            ) {
                Text(
                    text = strings.fullRoutineShort,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                )
            }
        }
    }
}

/**
 * Amber warning banner shown on student screens whenever the active department's routine
 * is an unverified initial copy waiting for explicit admin confirmation.
 */
@Composable
fun RoutineReviewNoticeBanner(
    departmentName: String?,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentGradient.current
    val bg = if (accent.isDark) StatusWarnBgDark else StatusWarnBg
    val fg = if (accent.isDark) StatusWarnFgDark else StatusWarnFg
    val headerText = if (!departmentName.isNullOrBlank()) {
        "$departmentName • ${strings.routineReviewBannerTitle}"
    } else {
        strings.routineReviewBannerTitle
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("routine_review_needed_banner"),
        shape = RoundedCornerShape(16.dp),
        color = bg.copy(alpha = if (accent.isLiteMode) 1f else if (accent.isDark) 0.88f else 0.94f),
        border = BorderStroke(1.1.dp, fg.copy(alpha = if (accent.isDark) 0.55f else 0.40f)),
        shadowElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 10.dp),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = strings.adminReviewNeededBadge,
                tint = fg,
                modifier = Modifier
                    .padding(top = 1.dp)
                    .size(19.dp)
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = headerText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = fg
                )
                Text(
                    text = strings.routineReviewBannerDesc,
                    style = MaterialTheme.typography.bodySmall,
                    color = fg.copy(alpha = if (accent.isDark) 0.92f else 0.88f)
                )
            }
        }
    }
}

/** Compact amber badge showing "Admin review needed" on individual cards or department rows. */
@Composable
fun AdminReviewNeededPill(
    label: String,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAccentGradient.current.isDark
    val bg = if (isDark) StatusWarnBgDark else StatusWarnBg
    val fg = if (isDark) StatusWarnFgDark else StatusWarnFg
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(8.dp),
        color = bg,
        border = BorderStroke(0.6.dp, fg.copy(alpha = if (isDark) 0.5f else 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.WarningAmber,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(11.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}


