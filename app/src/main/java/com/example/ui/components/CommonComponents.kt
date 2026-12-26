package com.example.ui.components

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.view.HapticFeedbackConstants
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.repeatOnLifecycle
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.outlined.Layers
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
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.util.lerp as lerpFloat
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.max
import kotlin.math.roundToInt
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.currentStateAsState
import com.example.R
import com.example.data.AppLanguage
import com.example.data.ClassStatus
import com.example.data.DefaultScheduleData
import com.example.data.RoutineEntry
import com.example.data.TeacherEntry
import com.example.data.parseHexColor
import com.example.ui.theme.AppBackgroundConfig
import com.example.ui.theme.FrostedCardShape
import com.example.ui.theme.GlassCyan
import com.example.ui.theme.GlassCyanSoft
import com.example.ui.theme.GlassElectricBlue
import com.example.ui.theme.GlassElectricBlueSoft
import com.example.ui.theme.GlassLavenderSoft
import com.example.ui.theme.AppSeason
import com.example.ui.theme.LightOutlineVariant
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.seasonalPaletteFor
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
import com.example.ui.theme.frostedGlassBorderBrush
import com.example.ui.theme.pastelSubjectMetaColor
import com.example.ui.theme.pastelSubjectTitleColor
import com.example.ui.theme.subjectBadgeBg
import com.example.ui.theme.subjectBadgeFg
import com.example.util.AppStrings
import com.example.util.LocaleUtils

/**
 * Lightweight cached diagonal specular sheen that gives cards an authentic
 * rounded-rectangle frosted glass highlight with zero per-frame allocations.
 */
fun Modifier.frostedGlassSheen(isDark: Boolean, isLiteMode: Boolean): Modifier {
    if (isLiteMode || !isDark) return this
    val topHighlight = Color.White.copy(alpha = 0.08f)
    val midHighlight = Color.White.copy(alpha = 0.015f)
    val bottomTint = GlassLavenderSoft.copy(alpha = 0.04f)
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
 * Theme-aware wallpaper container driven solely by [AppBackgroundConfig].
 * Kept strictly decoupled from card styling so the wallpaper can be replaced or removed
 * from one place without affecting surface contrast or readability.
 */
@Composable
fun RgsiPatternBackground(
    modifier: Modifier = Modifier,
    backgroundConfig: com.example.ui.theme.AppBackgroundSpec = AppBackgroundConfig.default,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    val accent = LocalAccentGradient.current
    val isDark = accent.isDark
    val isLite = accent.isLiteMode
    val reduceMotion = accent.reduceMotion
    val bgDrawableRes = if (isDark) backgroundConfig.darkBackgroundRes else backgroundConfig.lightBackgroundRes
    val fallbackColor = if (isDark) backgroundConfig.darkFallbackColor else backgroundConfig.lightFallbackColor
    val veilColor = if (isDark) backgroundConfig.darkVeilColor else backgroundConfig.lightVeilColor
    val orbColor = if (isDark) backgroundConfig.darkAmbientGlowColor else backgroundConfig.lightAmbientGlowColor

    val ambientState = remember { AmbientMotionState() }
    val bgParallaxEnabled = !isLite && !reduceMotion && bgDrawableRes != null
    val bgOverscanScale = 1.32f
    val bgParallaxFactor = 0.50f
    val containerHeightPx = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val bgScrollShiftPx = remember { androidx.compose.runtime.mutableFloatStateOf(0f) }
    val nestedScrollConn = remember(ambientState, bgParallaxEnabled) {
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

            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: androidx.compose.ui.input.nestedscroll.NestedScrollSource
            ): Offset {
                if (bgParallaxEnabled && consumed.y != 0f) {
                    val h = containerHeightPx.floatValue
                    if (h > 0f) {
                        val maxShiftPx = h * (bgOverscanScale - 1f) * 0.5f
                        // Move wallpaper along with the finger (scrolling down shifts image upward)
                        bgScrollShiftPx.floatValue = (
                            bgScrollShiftPx.floatValue + consumed.y * bgParallaxFactor
                        ).coerceIn(-maxShiftPx * 1.55f, maxShiftPx * 0.45f)
                    }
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
            var lastEmitNs = 0L
            var consecutiveSlowFrames = 0
            val minEmitIntervalNs = 42_000_000L
            val cycleSeconds = 18f
            while (true) {
                androidx.compose.runtime.withFrameNanos { frameNs ->
                    if (lastFrameNs != 0L) {
                        val dtMs = (frameNs - lastFrameNs) / 1_000_000f
                        if (dtMs in 42f..500f) {
                            consecutiveSlowFrames++
                            if (consecutiveSlowFrames >= 8) {
                                ambientState.throttleAmbientForSession()
                            }
                        } else if (dtMs < 32f) {
                            consecutiveSlowFrames = 0
                        }
                        if (lastEmitNs == 0L || (frameNs - lastEmitNs) >= minEmitIntervalNs) {
                            val stepSec = if (lastEmitNs == 0L) {
                                (dtMs / 1000f).coerceIn(0f, 0.05f)
                            } else {
                                ((frameNs - lastEmitNs) / 1_000_000_000f).coerceIn(0f, 0.08f)
                            }
                            driftPhase.floatValue = (driftPhase.floatValue + stepSec / cycleSeconds) % 1f
                            lastEmitNs = frameNs
                        }
                    } else {
                        lastEmitNs = frameNs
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
            // Solid fallback color + optional swappable wallpaper with contrast veil
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(fallbackColor)
            )
            if (bgDrawableRes != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds()
                        .onSizeChanged { containerHeightPx.floatValue = it.height.toFloat() }
                ) {
                    Image(
                        painter = painterResource(id = bgDrawableRes),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer {
                                if (bgParallaxEnabled) {
                                    val maxShiftPx = size.height * (bgOverscanScale - 1f) * 0.5f
                                    scaleX = bgOverscanScale
                                    scaleY = bgOverscanScale
                                    translationY = (maxShiftPx * 0.55f + bgScrollShiftPx.floatValue)
                                        .coerceIn(-maxShiftPx, maxShiftPx)
                                }
                            }
                    )
                    // Keep contrast veil & left-edge dark scrim anchored smoothly over the scrolling wallpaper
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .drawWithCache {
                                val leftEdgeScrim = if (isDark) {
                                    Brush.horizontalGradient(
                                        colors = listOf(
                                            Color(0xFF04060D).copy(alpha = 0.50f),
                                            Color(0xFF04060D).copy(alpha = 0.20f),
                                            Color.Transparent
                                        ),
                                        startX = 0f,
                                        endX = size.width * 0.58f
                                    )
                                } else null
                                onDrawBehind {
                                    drawRect(color = veilColor)
                                    if (leftEdgeScrim != null) {
                                        drawRect(brush = leftEdgeScrim)
                                    }
                                }
                            }
                    )
                }
            }
            // Automatic Rajshahi seasonal background wash (strictly static, cached, zero particles/blur).
            // Immediately switches when the local calendar crosses a season boundary; completely off in Lite mode or NONE.
            val seasonPalette = if (!isLite && accent.activeSeason != AppSeason.NONE) {
                seasonalPaletteFor(accent.activeSeason, isDark)
            } else null
            if (seasonPalette != null) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val seasonalGradient = Brush.linearGradient(
                                colors = if (isDark) {
                                    listOf(
                                        seasonPalette.primary.copy(alpha = 0.08f),
                                        seasonPalette.secondary.copy(alpha = 0.055f),
                                        seasonPalette.mutedAccent.copy(alpha = 0.075f),
                                        Color.Transparent
                                    )
                                } else {
                                    listOf(
                                        seasonPalette.primary.copy(alpha = 0.09f),
                                        seasonPalette.secondary.copy(alpha = 0.065f),
                                        seasonPalette.warmHighlight.copy(alpha = 0.14f),
                                        seasonPalette.mutedAccent.copy(alpha = 0.07f)
                                    )
                                },
                                start = Offset.Zero,
                                end = Offset(size.width, size.height)
                            )
                            val cornerGlow = Brush.radialGradient(
                                colors = listOf(
                                    (if (isDark) seasonPalette.primary else seasonPalette.warmHighlight)
                                        .copy(alpha = if (isDark) 0.07f else 0.16f),
                                    Color.Transparent
                                ),
                                center = Offset(size.width * 0.12f, size.height * 0.08f),
                                radius = size.minDimension * 0.62f
                            )
                            onDrawBehind {
                                drawRect(brush = seasonalGradient)
                                drawCircle(
                                    brush = cornerGlow,
                                    radius = size.minDimension * 0.62f,
                                    center = Offset(size.width * 0.12f, size.height * 0.08f)
                                )
                            }
                        }
                )
                SeasonalBackdropEffect(
                    season = accent.activeSeason,
                    isDark = isDark,
                    isLiteMode = isLite,
                    reduceMotion = reduceMotion
                )
            }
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

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutinePeriodCard(
    entry: RoutineEntry,
    strings: AppStrings,
    modifier: Modifier = Modifier,
    status: ClassStatus? = null,
    nowMillis: Long? = null,
    showBreakdownDefault: Boolean = false,
    isNextClass: Boolean = false,
    teachers: List<TeacherEntry> = DefaultScheduleData.defaultTeachers
) {
    val accent = LocalAccentGradient.current
    val subjectColor = remember(entry.subject, entry.subjectColorHex) {
        DefaultScheduleData.resolveSubjectColor(entry.subject, entry.subjectColorHex)
    }
    var expanded by remember(entry.id) { mutableStateOf(showBreakdownDefault) }
    val subSlots = remember(entry.startPeriod, entry.endPeriod) {
        LocaleUtils.subPeriodBreakdown(entry)
    }
    val startTimeShort = remember(entry.startTime, strings.lang) {
        LocaleUtils.formatTimeShort(entry.startTime, strings.lang)
    }
    val endTimeShort = remember(entry.endTime, strings.lang) {
        LocaleUtils.formatTimeShort(entry.endTime, strings.lang)
    }
    val endTimeRailLabel = remember(endTimeShort, strings.lang) {
        if (strings.lang == AppLanguage.BN) "– $endTimeShort" else "to $endTimeShort"
    }
    val timeRangeShort = remember(startTimeShort, endTimeShort, strings.lang) {
        if (strings.lang == AppLanguage.BN) "$startTimeShort – $endTimeShort" else "$startTimeShort to $endTimeShort"
    }
    val teacherFullName = remember(entry.teacher, entry.teacherCode, entry.departmentId, teachers) {
        entry.resolveTeacherFullName(teachers)
    }
    val roomShort = remember(entry.room, strings.room, strings.lang) {
        val clean = entry.room.trim()
        if (clean.isNotEmpty() && clean != "—") {
            "${strings.room} ${LocaleUtils.localizeDigits(clean, strings.lang)}"
        } else null
    }
    val metaLine = remember(timeRangeShort, teacherFullName, roomShort) {
        listOfNotNull(timeRangeShort, teacherFullName, roomShort).joinToString(" · ")
    }
    val minuteBucket = nowMillis?.div(60_000L)
    val countdown = remember(entry.id, entry.startTime, entry.endTime, minuteBucket, status) {
        if (nowMillis != null && !entry.freePeriod && status != null && status != ClassStatus.FINISHED) {
            LocaleUtils.computeClassCountdown(entry, nowMillis)
        } else {
            null
        }
    }
    val isFinished = status == ClassStatus.FINISHED

    if (entry.freePeriod) {
        TimelinePastelCardShell(
            startTimeLabel = startTimeShort,
            endTimeLabel = endTimeRailLabel,
            subjectColor = null,
            isFinished = isFinished,
            modifier = modifier.testTag("free_period_card_${entry.id}"),
            horizontalPadding = 19.dp,
            verticalPadding = 17.dp,
            verticalSpacing = 5.5.dp
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.FreeBreakfast,
                    contentDescription = strings.freePeriodLabel,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = strings.freePeriodLabel,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = timeRangeShort,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (status != null) {
                    CompactStatusLabel(status = status, strings = strings)
                }
            }
        }
        return
    }

    val isLive = status == ClassStatus.LIVE
    val isHighlighted = isLive || isNextClass
    val titleColor = remember(subjectColor, accent.isDark) {
        pastelSubjectTitleColor(subjectColor, accent.isDark)
    }
    val metaColor = remember(accent.isDark) { pastelSubjectMetaColor(accent.isDark) }

    TimelinePastelCardShell(
        startTimeLabel = startTimeShort,
        endTimeLabel = endTimeRailLabel,
        subjectColor = subjectColor,
        isHighlighted = isHighlighted,
        isFinished = isFinished,
        onClick = if (entry.isCombined) ({ expanded = !expanded }) else null,
        onClickLabel = if (entry.isCombined) strings.combinedBreakdown else null,
        modifier = modifier.testTag("routine_card_${entry.id}"),
        horizontalPadding = 19.dp,
        verticalPadding = 19.dp,
        verticalSpacing = 7.5.dp
    ) {
        // 1. Bold subject-colored title + inline solid pill badge (Live / Next class)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FlowRow(
                modifier = Modifier.weight(1f),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = entry.subject,
                    style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.5.sp),
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
                if (isLive) {
                    TimelineHighlightPill(
                        label = strings.statusLive,
                        subjectColor = subjectColor,
                        isLive = true,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                } else if (isNextClass) {
                    TimelineHighlightPill(
                        label = strings.nextClassBadge,
                        subjectColor = subjectColor,
                        isLive = false,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                } else if (isFinished) {
                    CompactStatusLabel(
                        status = ClassStatus.FINISHED,
                        strings = strings,
                        modifier = Modifier.align(Alignment.CenterVertically)
                    )
                }
            }
            if (entry.isCombined) {
                Icon(
                    imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                    contentDescription = strings.combinedBreakdown,
                    tint = metaColor,
                    modifier = Modifier.size(22.dp)
                )
            }
        }

        // 2. Clean meta line (8:00 to 10:25 · Md. Musfikur Rahman · Room 2203)
        Text(
            text = metaLine,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.5.sp),
            fontWeight = FontWeight.Medium,
            color = metaColor,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        // 3. Optional live/upcoming countdown label
        if (countdown != null) {
            CompactCountdownLabel(
                countdown = countdown,
                subjectColor = subjectColor,
                strings = strings,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        // Optional note line (subtle secondary text)
        if (!entry.note.isNullOrBlank()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.StickyNote2,
                    contentDescription = strings.note,
                    tint = metaColor.copy(alpha = 0.85f),
                    modifier = Modifier.size(12.dp)
                )
                Text(
                    text = entry.note,
                    style = MaterialTheme.typography.labelSmall,
                    color = metaColor.copy(alpha = 0.85f),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // Combined 45-min slot breakdown
        if (entry.isCombined && subSlots.isNotEmpty()) {
            if (accent.reduceMotion) {
                if (expanded) {
                    SubPeriodBreakdownChips(subSlots, strings)
                }
            } else {
                AnimatedVisibility(visible = expanded) {
                    SubPeriodBreakdownChips(subSlots, strings)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubPeriodBreakdownChips(
    subSlots: List<Triple<Int, String, String>>,
    strings: AppStrings
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Text(
            text = strings.combinedBreakdown,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            subSlots.forEach { (period, start, end) ->
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f))
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Text(
                        text = "P${LocaleUtils.num(period, strings.lang)} • ${LocaleUtils.formatTimeRange(start, end, strings.lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.9f),
                        maxLines = 1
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
    val isDark = accent.isDark
    val blueAccent = if (isDark) GlassElectricBlueSoft else GlassElectricBlue
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .subtleGlassDepth(isDark, accent.isLiteMode, cornerRadius = 16.dp),
        shape = FrostedCardShape,
        color = frostedCardFill(isDark, accent.isLiteMode),
        border = BorderStroke(
            0.9.dp,
            frostedGlassBorderBrush(isDark, accent.isLiteMode, accentHint = blueAccent)
        ),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanelFinish(isDark, accent.isLiteMode)
                .padding(horizontal = 24.dp, vertical = 26.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = blueAccent,
                modifier = Modifier.size(28.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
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
 * Floating iOS 26 "Liquid Glass" pill navigation bar with interactive loupe/droplet lens.
 * - At rest: sleek 68dp translucent glass capsule with soft ambient shadow & subtle active lens.
 * - On press / horizontal drag: the glass lens lifts and inflates into a crystal-clear optical
 *   bubble that overflows above and below the bar borders with a crisp specular rim, tracks the
 *   finger smoothly with elastic stretch/squash, magnifies the icon & label passing beneath it,
 *   fires tick haptics across tab boundaries, and springs cleanly back down on release.
 */
@Composable
fun FloatingGlassBottomBar(
    items: List<FloatingGlassNavItem>,
    modifier: Modifier = Modifier
) {
    if (items.isEmpty()) return

    val accent = LocalAccentGradient.current
    val isDark = accent.isDark
    val isLite = accent.isLiteMode
    val reduceMotion = accent.reduceMotion || isLite

    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()
    val latestItems by rememberUpdatedState(items)

    val activeColor = if (isDark) Color(0xFF3B9BFF) else Color(0xFF007AFF)
    val lensGlowInk = if (isDark) Color(0xFFEAF4FF) else Color(0xFF007AFF)
    val inactiveColor = if (isDark) Color(0xFFB5BAC8) else Color(0xFF6B7280)

    val pillShape = CircleShape
    val barHeight = 68.dp
    val barInnerPadH = 5.dp
    val barInnerPadV = 5.dp

    val dockFill = when {
        isLite -> if (isDark) MaterialTheme.colorScheme.surface else Color.White.copy(alpha = 0.94f)
        isDark -> Color(0x78141820)
        else -> Color.White.copy(alpha = 0.45f)
    }

    val outerRimBrush = remember(isDark, isLite) {
        when {
            isLite -> Brush.verticalGradient(
                listOf(
                    if (isDark) Color(0xFF2B344D) else Color(0xFFD6DCE8),
                    if (isDark) Color(0xFF2B344D) else Color(0xFFD6DCE8)
                )
            )
            isDark -> Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.34f),
                    Color.White.copy(alpha = 0.14f),
                    Color.White.copy(alpha = 0.24f)
                )
            )
            else -> Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.80f),
                    Color.White.copy(alpha = 0.48f),
                    Color.White.copy(alpha = 0.66f)
                )
            )
        }
    }

    val selectedIndex = items.indexOfFirst { it.selected }.coerceAtLeast(0)
    val lensPosition = remember { Animatable(selectedIndex.toFloat()) }
    val lensLift = remember { Animatable(0f) } // 0 = resting sleek pill, 1 = inflated overflowing loupe bubble
    val dragStretch = remember { Animatable(0f) } // elastic horizontal velocity stretch (-1..1 magnitude)
    val bounceScales = remember(items.size) { List(items.size) { Animatable(1f) } }
    var isDragging by remember { mutableStateOf(false) }
    var settleJob by remember { mutableStateOf<Job?>(null) }
    var lastHapticTab by remember { mutableStateOf(selectedIndex) }

    fun fireLightHaptic(tickOnly: Boolean = false) {
        val flag = if (tickOnly) {
            HapticFeedbackConstants.CLOCK_TICK
        } else {
            HapticFeedbackConstants.KEYBOARD_TAP
        }
        val performed = runCatching { view.performHapticFeedback(flag) }.getOrDefault(false)
        if (!performed) {
            runCatching { haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove) }
        }
    }

    // Keep lens synced if active tab changes externally (e.g., programmatic navigation or back press)
    androidx.compose.runtime.LaunchedEffect(selectedIndex, isDragging, reduceMotion) {
        if (!isDragging && !lensPosition.isRunning) {
            if (reduceMotion) {
                lensPosition.snapTo(selectedIndex.toFloat())
            } else if (abs(lensPosition.value - selectedIndex.toFloat()) > 0.001f) {
                lensPosition.animateTo(
                    targetValue = selectedIndex.toFloat(),
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 320f)
                )
            }
        }
    }

    // Optical stretch / squash driven by active glide displacement + drag speed
    val travelDist = abs(lensPosition.value - selectedIndex.toFloat()).coerceAtMost(1.2f)
    val combinedStretch = if (reduceMotion) {
        0f
    } else {
        (dragStretch.value * 0.14f + (travelDist * 0.10f) * (1f - lensLift.value * 0.35f))
            .coerceIn(0f, 0.22f)
    }

    val lift = if (reduceMotion) 0f else lensLift.value.coerceIn(0f, 1.15f)
    val restingFillAlpha = if (isDark) 0.14f else 0.12f

    Box(
        modifier = modifier
            .fillMaxWidth()
            .navigationBarsPadding()
            .padding(horizontal = 14.dp, vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 540.dp)
                .height(barHeight)
                .pointerInput(items.size, reduceMotion) {
                    val tabCount = items.size
                    val innerPadHPx = barInnerPadH.toPx()
                    val innerWidth = (size.width - innerPadHPx * 2f).coerceAtLeast(1f)
                    val slotW = innerWidth / tabCount.toFloat()

                    fun xToTabFloat(x: Float): Float {
                        val raw = ((x - innerPadHPx) / slotW) - 0.5f
                        return raw.coerceIn(-0.16f, (tabCount - 1) + 0.16f)
                    }

                    fun xToClampedIndex(x: Float): Int {
                        return (((x - innerPadHPx) / slotW).toInt()).coerceIn(0, tabCount - 1)
                    }

                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val downX = down.position.x
                        val startTab = xToClampedIndex(downX)
                        var dragStarted = false
                        var lastX = downX
                        var lastTimeNs = down.uptimeMillis
                        lastHapticTab = startTab
                        settleJob?.cancel()
                        isDragging = true
                        fireLightHaptic(tickOnly = false)

                        if (!reduceMotion) {
                            scope.launch {
                                lensLift.animateTo(
                                    targetValue = 1f,
                                    animationSpec = spring(dampingRatio = 0.58f, stiffness = 420f)
                                )
                            }
                            scope.launch {
                                val targetStart = if (abs(lensPosition.value - startTab) > 0.35f) {
                                    startTab.toFloat()
                                } else {
                                    xToTabFloat(downX)
                                }
                                lensPosition.animateTo(
                                    targetValue = targetStart,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 440f)
                                )
                            }
                        } else {
                            scope.launch { lensPosition.snapTo(startTab.toFloat()) }
                        }

                        var currentPointerX = downX
                        while (true) {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull { it.id == down.id } ?: break
                            if (!change.pressed) {
                                change.consume()
                                break
                            }
                            val newX = change.position.x
                            val totalMoved = abs(newX - downX)
                            if (totalMoved > viewConfiguration.touchSlop * 0.45f) {
                                dragStarted = true
                            }
                            if (dragStarted) {
                                change.consume()
                                val dtMs = (change.uptimeMillis - lastTimeNs).coerceAtLeast(1L).toFloat()
                                val dx = newX - lastX
                                val velocityPxPerSec = (dx / dtMs) * 1000f
                                val stretchTarget = (abs(velocityPxPerSec) / 1600f).coerceIn(0f, 1f)
                                currentPointerX = newX
                                lastX = newX
                                lastTimeNs = change.uptimeMillis

                                val targetFloat = xToTabFloat(newX)
                                val nearest = targetFloat.roundToInt().coerceIn(0, tabCount - 1)
                                if (nearest != lastHapticTab) {
                                    lastHapticTab = nearest
                                    fireLightHaptic(tickOnly = true)
                                }

                                scope.launch {
                                    lensPosition.snapTo(targetFloat)
                                }
                                if (!reduceMotion) {
                                    scope.launch {
                                        dragStretch.snapTo(
                                            lerpFloat(dragStretch.value, stretchTarget, 0.38f)
                                        )
                                    }
                                }
                            }
                        }

                        isDragging = false
                        val finalTab = if (dragStarted) {
                            xToTabFloat(currentPointerX).roundToInt().coerceIn(0, tabCount - 1)
                        } else {
                            startTab
                        }

                        val currentItems = latestItems
                        if (finalTab in currentItems.indices) {
                            currentItems[finalTab].onClick()
                            if (!reduceMotion && finalTab in bounceScales.indices) {
                                scope.launch {
                                    bounceScales[finalTab].snapTo(0.90f)
                                    bounceScales[finalTab].animateTo(
                                        targetValue = 1f,
                                        animationSpec = spring(dampingRatio = 0.46f, stiffness = 460f)
                                    )
                                }
                            }
                        }

                        settleJob = scope.launch {
                            if (reduceMotion) {
                                lensPosition.snapTo(finalTab.toFloat())
                                lensLift.snapTo(0f)
                                dragStretch.snapTo(0f)
                            } else {
                                launch {
                                    lensPosition.animateTo(
                                        targetValue = finalTab.toFloat(),
                                        animationSpec = spring(dampingRatio = 0.64f, stiffness = 340f)
                                    )
                                }
                                launch {
                                    dragStretch.animateTo(
                                        targetValue = 0f,
                                        animationSpec = spring(dampingRatio = 0.65f, stiffness = 360f)
                                    )
                                }
                                // Brief hold so even a quick tap shows the blooming glass dome cleanly
                                delay(if (dragStarted) 45L else 120L)
                                lensLift.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 260f)
                                )
                            }
                        }
                    }
                }
                .drawWithCache {
                    val tabCount = items.size
                    val innerPadHPx = barInnerPadH.toPx()
                    val innerPadVPx = barInnerPadV.toPx()
                    val pillRadius = size.height / 2f
                    val corner = CornerRadius(pillRadius, pillRadius)
                    val innerWidth = size.width - innerPadHPx * 2f
                    val slotW = innerWidth / tabCount.toFloat()
                    val restingLensH = size.height - innerPadVPx * 2f

                    val shadowPasses = if (isDark) {
                        listOf(
                            Triple(12.dp.toPx(), 10.dp.toPx(), Color(0x32000000)),
                            Triple(6.dp.toPx(), 6.dp.toPx(), Color(0x2E000000)),
                            Triple(2.dp.toPx(), 3.dp.toPx(), Color(0x28000000))
                        )
                    } else {
                        listOf(
                            Triple(14.dp.toPx(), 10.dp.toPx(), Color(0x0B000000)),
                            Triple(8.dp.toPx(), 7.dp.toPx(), Color(0x0E000000)),
                            Triple(3.dp.toPx(), 4.dp.toPx(), Color(0x10000000)),
                            Triple(0.5.dp.toPx(), 1.5.dp.toPx(), Color(0x0C000000))
                        )
                    }

                    val glassSheen = Brush.verticalGradient(
                        colors = if (isDark) {
                            listOf(
                                Color.White.copy(alpha = 0.14f),
                                Color.White.copy(alpha = 0.02f),
                                Color(0xFF0A0E18).copy(alpha = 0.10f)
                            )
                        } else {
                            listOf(
                                Color.White.copy(alpha = 0.34f),
                                Color.White.copy(alpha = 0.06f),
                                Color.White.copy(alpha = 0.16f)
                            )
                        }
                    )

                    val topHighlightColor = if (isDark) {
                        Color.White.copy(alpha = 0.32f)
                    } else {
                        Color.White.copy(alpha = 0.80f)
                    }

                    val insetStrokeWidth = 1.dp.toPx()
                    val innerHighlightInset = 1.2.dp.toPx()
                    val borderStrokeWidth = 1.dp.toPx()
                    val extraHMax = 30.dp.toPx() // overflows ~10dp above AND ~10dp below the 68dp bar
                    val extraWFactor = 0.34f // expands ~34% wider than one tab when lifted

                    onDrawWithContent {
                        val pos = lensPosition.value
                        val l = lift.coerceIn(0f, 1.15f)
                        val stretch = combinedStretch

                        // Geometry of the Liquid Glass lens (shared by background body & foreground specular rim)
                        val lensCenterX = innerPadHPx + (pos + 0.5f) * slotW
                        val lensCenterY = size.height / 2f
                        val lensW = slotW * (1f + extraWFactor * l + stretch)
                        val lensH = restingLensH + extraHMax * l - (stretch * 10.dp.toPx())
                        val lensTopLeft = Offset(lensCenterX - lensW / 2f, lensCenterY - lensH / 2f)
                        val lensSize = Size(lensW, lensH)
                        val lensCorner = CornerRadius(lensH / 2f, lensH / 2f)

                        // 1. Soft layered ambient shadow behind the capsule
                        shadowPasses.forEach { (spread, yOffset, color) ->
                            val inflatedCorner = CornerRadius(pillRadius + spread, pillRadius + spread)
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(-spread, yOffset - spread * 0.45f),
                                size = Size(size.width + spread * 2f, size.height + spread * 1.45f),
                                cornerRadius = inflatedCorner
                            )
                        }

                        // 2. Translucent frosted glass capsule body
                        drawRoundRect(
                            color = dockFill,
                            cornerRadius = corner
                        )
                        if (!isLite) {
                            drawRoundRect(
                                brush = glassSheen,
                                cornerRadius = corner
                            )
                            drawLine(
                                color = topHighlightColor,
                                start = Offset(pillRadius * 0.85f, innerHighlightInset),
                                end = Offset(size.width - pillRadius * 0.85f, innerHighlightInset),
                                strokeWidth = insetStrokeWidth
                            )
                            drawLine(
                                color = Color.White.copy(alpha = if (isDark) 0.10f else 0.35f),
                                start = Offset(pillRadius * 0.95f, size.height - innerHighlightInset),
                                end = Offset(size.width - pillRadius * 0.95f, size.height - innerHighlightInset),
                                strokeWidth = 0.75.dp.toPx()
                            )
                        }

                        // Capsule 1dp border drawn BEFORE the lifted loupe dome so the dome visibly wraps OVER it!
                        val halfStroke = borderStrokeWidth / 2f
                        drawRoundRect(
                            brush = outerRimBrush,
                            topLeft = Offset(halfStroke, halfStroke),
                            size = Size(size.width - borderStrokeWidth, size.height - borderStrokeWidth),
                            cornerRadius = CornerRadius(
                                (pillRadius - halfStroke).coerceAtLeast(0f),
                                (pillRadius - halfStroke).coerceAtLeast(0f)
                            ),
                            style = Stroke(width = borderStrokeWidth)
                        )

                        // 3. Soft shadow + ultra-clear glass BODY of the lens (behind icons)
                        if (!isLite && l > 0.02f) {
                            val domeShadowAlpha = (if (isDark) 0.36f else 0.14f) * l.coerceAtMost(1f)
                            val spread = 6.dp.toPx() * l.coerceAtMost(1f)
                            drawRoundRect(
                                color = Color.Black.copy(alpha = domeShadowAlpha),
                                topLeft = Offset(lensTopLeft.x - spread * 0.5f, lensTopLeft.y + 4.dp.toPx() * l),
                                size = Size(lensSize.width + spread, lensSize.height + spread * 0.6f),
                                cornerRadius = CornerRadius(lensCorner.x + spread * 0.5f, lensCorner.y + spread * 0.5f)
                            )
                        }

                        val lensFillBrush = if (isDark) {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = lerpFloat(0.14f, 0.12f, l.coerceAtMost(1f))),
                                    Color(0xFF3B9BFF).copy(alpha = lerpFloat(restingFillAlpha + 0.06f, 0.08f, l.coerceAtMost(1f))),
                                    Color.Black.copy(alpha = lerpFloat(0.02f, 0.14f, l.coerceAtMost(1f)))
                                ),
                                startY = lensTopLeft.y,
                                endY = lensTopLeft.y + lensSize.height
                            )
                        } else {
                            Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = lerpFloat(0.54f, 0.36f, l.coerceAtMost(1f))),
                                    Color(0xFF007AFF).copy(alpha = lerpFloat(restingFillAlpha, 0.07f, l.coerceAtMost(1f))),
                                    Color.White.copy(alpha = lerpFloat(0.28f, 0.22f, l.coerceAtMost(1f)))
                                ),
                                startY = lensTopLeft.y,
                                endY = lensTopLeft.y + lensSize.height
                            )
                        }
                        drawRoundRect(
                            brush = lensFillBrush,
                            topLeft = lensTopLeft,
                            size = lensSize,
                            cornerRadius = lensCorner
                        )

                        // 4. Crisp Tab Icons + Labels (dynamically magnified under the lens)
                        drawContent()

                        // 5. Optical Liquid Glass SPECULAR RIM + inner refraction ring drawn ON TOP
                        //    (overflows above & below the bar borders identically to the reference video!)
                        val rimWidth = lerpFloat(0.9.dp.toPx(), 1.45.dp.toPx(), l.coerceAtMost(1f))
                        val halfRim = rimWidth / 2f
                        val rimTopAlpha = lerpFloat(if (isDark) 0.36f else 0.88f, if (isDark) 0.94f else 0.98f, l.coerceAtMost(1f))
                        val rimMidAlpha = lerpFloat(if (isDark) 0.18f else 0.38f, if (isDark) 0.42f else 0.62f, l.coerceAtMost(1f))
                        val rimBotAlpha = lerpFloat(if (isDark) 0.16f else 0.60f, if (isDark) 0.82f else 0.92f, l.coerceAtMost(1f))

                        val specularRimBrush = Brush.verticalGradient(
                            colors = listOf(
                                Color.White.copy(alpha = rimTopAlpha),
                                Color.White.copy(alpha = rimMidAlpha),
                                Color.White.copy(alpha = rimBotAlpha)
                            ),
                            startY = lensTopLeft.y,
                            endY = lensTopLeft.y + lensSize.height
                        )
                        drawRoundRect(
                            brush = specularRimBrush,
                            topLeft = Offset(lensTopLeft.x + halfRim, lensTopLeft.y + halfRim),
                            size = Size(
                                (lensSize.width - rimWidth).coerceAtLeast(1f),
                                (lensSize.height - rimWidth).coerceAtLeast(1f)
                            ),
                            cornerRadius = CornerRadius(
                                (lensCorner.x - halfRim).coerceAtLeast(0f),
                                (lensCorner.y - halfRim).coerceAtLeast(0f)
                            ),
                            style = Stroke(width = rimWidth)
                        )

                        if (!isLite && l > 0.04f) {
                            val clampedL = l.coerceAtMost(1f)
                            // Subtle secondary inner chromatic refraction ring (cool cyan-white sheen)
                            val inset = 1.9.dp.toPx()
                            drawRoundRect(
                                brush = Brush.horizontalGradient(
                                    colors = listOf(
                                        Color(0xFF93C5FD).copy(alpha = (if (isDark) 0.28f else 0.24f) * clampedL),
                                        Color.White.copy(alpha = 0.08f * clampedL),
                                        Color(0xFFBAE6FD).copy(alpha = (if (isDark) 0.24f else 0.22f) * clampedL)
                                    ),
                                    startX = lensTopLeft.x,
                                    endX = lensTopLeft.x + lensSize.width
                                ),
                                topLeft = Offset(lensTopLeft.x + inset, lensTopLeft.y + inset),
                                size = Size(
                                    (lensSize.width - inset * 2f).coerceAtLeast(1f),
                                    (lensSize.height - inset * 2f).coerceAtLeast(1f)
                                ),
                                cornerRadius = CornerRadius(
                                    (lensCorner.x - inset).coerceAtLeast(0f),
                                    (lensCorner.y - inset).coerceAtLeast(0f)
                                ),
                                style = Stroke(width = 0.85.dp.toPx())
                            )

                            // Delicate top glass dome reflection glint
                            val glintHalfW = (lensSize.width * 0.28f)
                            val glintY = lensTopLeft.y + 3.2.dp.toPx()
                            drawLine(
                                color = Color.White.copy(alpha = (if (isDark) 0.56f else 0.88f) * clampedL),
                                start = Offset(lensCenterX - glintHalfW, glintY),
                                end = Offset(lensCenterX + glintHalfW, glintY),
                                strokeWidth = 1.2.dp.toPx()
                            )
                        }
                    }
                }
                .testTag("floating_glass_bottom_bar")
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = barInnerPadH, vertical = barInnerPadV),
                verticalAlignment = Alignment.CenterVertically
            ) {
                items.forEachIndexed { idx, item ->
                    val dist = abs(lensPosition.value - idx.toFloat())
                    // Smoothstep proximity (1.0 directly under lens, 0.0 outside)
                    val rawProx = (1f - dist / 0.82f).coerceIn(0f, 1f)
                    val smoothProx = rawProx * rawProx * (3f - 2f * rawProx)

                    val magnifyScale = if (reduceMotion) {
                        1f
                    } else {
                        1f + (0.20f * smoothProx * lift.coerceAtMost(1f))
                    }
                    val totalScale = magnifyScale * bounceScales.getOrNull(idx)?.value.let { it ?: 1f }

                    val targetTintColor = if (isDragging || lift > 0.05f) {
                        val targetActive = lerpColor(activeColor, lensGlowInk, lift.coerceAtMost(1f) * 0.65f)
                        lerpColor(inactiveColor, targetActive, max(smoothProx, if (item.selected && lift < 0.2f) 1f else 0f))
                    } else {
                        if (item.selected) activeColor else inactiveColor
                    }
                    val contentColor = if (reduceMotion || isDragging) {
                        targetTintColor
                    } else {
                        animateColorAsState(
                            targetValue = targetTintColor,
                            animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
                            label = "nav_item_color"
                        ).value
                    }
                    val showSelectedIcon = item.selected || (smoothProx > 0.5f && (isDragging || lift > 0.25f))

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .semantics {
                                selected = item.selected
                                role = Role.Tab
                                onClick(label = item.label) {
                                    item.onClick()
                                    true
                                }
                            }
                            .testTag("nav_tab_${item.route}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .graphicsLayer {
                                    scaleX = totalScale
                                    scaleY = totalScale
                                }
                        ) {
                            Icon(
                                imageVector = if (showSelectedIcon) item.selectedIcon else item.unselectedIcon,
                                contentDescription = item.label,
                                tint = contentColor,
                                modifier = Modifier.size(23.dp)
                            )
                            Spacer(Modifier.height(2.5.dp))
                            Text(
                                text = item.label,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (showSelectedIcon) FontWeight.SemiBold else FontWeight.Medium,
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
    val barShape = RoundedCornerShape(22.dp)
    val blueGlow = if (isDark) GlassElectricBlueSoft else GlassElectricBlue
    val lavenderGlow = if (isDark) GlassLavenderSoft else GlassElectricBlue

    val barFill = when {
        isLite -> MaterialTheme.colorScheme.surface
        isDark -> Color(0xE00C0F18)
        else -> Color.White
    }

    val outerRimBrush = remember(isDark, isLite, blueGlow, lavenderGlow) {
        if (isLite) {
            Brush.verticalGradient(
                listOf(
                    if (isDark) Color(0xFF272E44) else LightOutlineVariant,
                    if (isDark) Color(0xFF272E44) else LightOutlineVariant
                )
            )
        } else if (isDark) {
            Brush.verticalGradient(
                colors = listOf(
                    Color.White.copy(alpha = 0.24f),
                    lavenderGlow.copy(alpha = 0.16f),
                    blueGlow.copy(alpha = 0.12f)
                )
            )
        } else {
            Brush.verticalGradient(
                colors = listOf(
                    LightOutlineVariant.copy(alpha = 0.72f),
                    LightOutlineVariant.copy(alpha = 0.90f)
                )
            )
        }
    }

    val pillFill = when {
        isLite -> MaterialTheme.colorScheme.surfaceVariant
        isDark -> Color.White.copy(alpha = 0.10f)
        else -> Color(0xFFF1F5F9)
    }
    val pillBorder = when {
        isLite -> Color.Transparent
        isDark -> lavenderGlow.copy(alpha = 0.26f)
        else -> Color(0xFFCBD5E1)
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .statusBarsPadding()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        val haloColor = if (isDark) Color(0x5C000000) else Color(0x180F172A)
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 720.dp)
                .height(64.dp)
                .then(
                    if (isLite) Modifier else Modifier.drawWithCache {
                        val cr = CornerRadius(22.dp.toPx(), 22.dp.toPx())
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
                .testTag("floating_glass_top_bar"),
            shape = barShape,
            color = barFill,
            contentColor = MaterialTheme.colorScheme.onSurface,
            shadowElevation = 0.dp,
            border = BorderStroke(if (isDark) 1.dp else 0.75.dp, outerRimBrush)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .then(
                        if (isLite || !isDark) Modifier else Modifier.drawWithCache {
                            val glassSheen = Brush.verticalGradient(
                                colors = listOf(
                                    Color.White.copy(alpha = 0.08f),
                                    Color.White.copy(alpha = 0.01f),
                                    lavenderGlow.copy(alpha = 0.05f)
                                )
                            )
                            val rimLineColor = Color.White.copy(alpha = 0.20f)
                            onDrawBehind {
                                drawRect(brush = glassSheen)
                                drawLine(
                                    color = rimLineColor,
                                    start = Offset(size.width * 0.06f, 1.dp.toPx()),
                                    end = Offset(size.width * 0.94f, 1.dp.toPx()),
                                    strokeWidth = 0.9.dp.toPx()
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
                        size = 36.dp,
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
                        modifier = Modifier.size(24.dp)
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


