package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import kotlinx.coroutines.delay
import com.example.data.DefaultScheduleData
import com.example.data.ExamEntry
import com.example.data.PerformanceMode
import com.example.data.SyncSnapshot
import com.example.data.UiState
import com.example.ui.components.CreditFooter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetaIconText
import com.example.ui.components.SyncStatusBanner
import com.example.ui.components.frostedGlassSheen
import com.example.ui.components.subtleCardEntrance
import com.example.ui.theme.FrostedCardShape
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.StatusLiveBg
import com.example.ui.theme.StatusLiveBgDark
import com.example.ui.theme.StatusLiveFg
import com.example.ui.theme.StatusLiveFgDark
import com.example.ui.theme.frostedCardFill
import com.example.ui.theme.frostedGlassBorder
import com.example.ui.theme.subjectBadgeBg
import com.example.ui.theme.subjectBadgeFg
import com.example.ui.theme.subjectCardBorder
import com.example.util.AppStrings
import com.example.util.LocaleUtils

@Composable
fun ExamsScreen(
    examsState: UiState<SyncSnapshot<ExamEntry>>,
    nowMillis: Long,
    performanceMode: PerformanceMode,
    strings: AppStrings
) {
    val accent = LocalAccentGradient.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val listState = rememberLazyListState()
    val useSecondTicker = performanceMode != PerformanceMode.LITE && !accent.isLiteMode
    var sharedTickMillis by remember { mutableLongStateOf(nowMillis) }

    // Single shared 1-second timer scoped strictly to ExamsScreen:
    // - Automatically stops when navigating away from Exams tab (no leaked timers)
    // - Pauses when app is backgrounded via repeatOnLifecycle(STARTED)
    // - Skips UI ticks during active scroll/fling so scrolling stays silky smooth
    LaunchedEffect(lifecycleOwner, useSecondTicker) {
        if (!useSecondTicker) {
            sharedTickMillis = nowMillis
            return@LaunchedEffect
        }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                if (!listState.isScrollInProgress) {
                    sharedTickMillis = System.currentTimeMillis()
                }
                delay(1_000L)
            }
        }
    }

    val effectiveNowMillis = if (useSecondTicker) sharedTickMillis else nowMillis

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .testTag("exams_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        when (examsState) {
            is UiState.Loading -> {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item(key = "error") {
                    EmptyStateCard(title = "Error", subtitle = examsState.message)
                }
            }

            is UiState.Success -> {
                val snap = examsState.data
                val exams = snap.items

                item(key = "summary") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${strings.totalExamsLabel}: ${LocaleUtils.num(exams.size, strings.lang)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = strings.examTimeSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(30.dp)
                            )
                        }
                    }
                }

                if (snap.isFromCache || !snap.isFromCloud) {
                    item(key = "sync") {
                        SyncStatusBanner(snap.isFromCache, snap.isFromCloud, strings)
                    }
                }

                if (exams.isEmpty()) {
                    item(key = "empty") {
                        EmptyStateCard(
                            title = strings.deptExamsEmptyTitle,
                            subtitle = strings.semesterLabel,
                            icon = Icons.Outlined.School
                        )
                    }
                } else {
                    itemsIndexed(exams, key = { _, e -> e.id }, contentType = { _, _ -> "exam_card" }) { idx, exam ->
                        Box(
                            modifier = Modifier.subtleCardEntrance(
                                reduceMotion = accent.reduceMotion,
                                enabled = idx < 4,
                                delayMs = idx * 25
                            )
                        ) {
                            ExamCard(
                                index = idx + 1,
                                exam = exam,
                                nowMillis = effectiveNowMillis,
                                showSeconds = useSecondTicker,
                                strings = strings
                            )
                        }
                    }
                }
            }
        }

        item(key = "footer") {
            CreditFooter(strings = strings)
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ExamCard(
    index: Int,
    exam: ExamEntry,
    nowMillis: Long,
    showSeconds: Boolean,
    strings: AppStrings
) {
    val accent = LocalAccentGradient.current
    val subjectColor = remember(exam.subject, exam.subjectColorHex) {
        DefaultScheduleData.resolveSubjectColor(exam.subject, exam.subjectColorHex)
    }
    val badgeBg = remember(subjectColor, accent.isDark) { subjectBadgeBg(subjectColor, accent.isDark) }
    val badgeFg = remember(subjectColor, accent.isDark) { subjectBadgeFg(subjectColor, accent.isDark) }
    val cardBorderColor = frostedGlassBorder(accent.isDark, accent.isLiteMode, subjectColor)
    val cardBorder = remember(cardBorderColor) { BorderStroke(1.1.dp, cardBorderColor) }
    val badgeBorder = remember(subjectColor, accent.isDark) {
        BorderStroke(0.6.dp, subjectColor.copy(alpha = if (accent.isDark) 0.4f else 0.25f))
    }
    val codeHeaderText = remember(index, exam.subjectCode, strings.code, strings.lang) {
        "#${LocaleUtils.num(index, strings.lang)} • ${strings.code}: ${LocaleUtils.localizeDigits(exam.subjectCode, strings.lang)}"
    }
    val countdown = LocaleUtils.computeExamCountdown(exam, nowMillis)

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("exam_card_${exam.subjectCode}"),
        shape = FrostedCardShape,
        color = frostedCardFill(accent.isDark, accent.isLiteMode),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 0.dp,
        border = cardBorder
    ) {
        val stripeColor = if (countdown.isCompleted) subjectColor.copy(alpha = 0.45f) else subjectColor
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlassSheen(accent.isDark, accent.isLiteMode)
                .drawWithCache {
                    val stripeSize = Size(6.dp.toPx(), size.height)
                    onDrawBehind {
                        drawRect(
                            color = stripeColor,
                            topLeft = Offset.Zero,
                            size = stripeSize
                        )
                    }
                }
                .padding(start = 20.dp, end = 14.dp, top = 14.dp, bottom = 14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeBg,
                            border = badgeBorder
                        ) {
                            Text(
                                text = codeHeaderText,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeFg,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }

                    if (countdown.isCompleted) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = strings.statusCompleted,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = strings.statusCompleted,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    } else if (countdown.isLive) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = if (accent.isDark) StatusLiveBgDark else StatusLiveBg
                        ) {
                            Text(
                                text = strings.statusInProgress,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (accent.isDark) StatusLiveFgDark else StatusLiveFg,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                    }
                }

                Text(
                    text = exam.subject,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    MetaIconText(
                        icon = Icons.Outlined.CalendarToday,
                        text = LocaleUtils.formatIsoDate(exam.dateIso, strings.lang, includeDay = true)
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        MetaIconText(
                            icon = Icons.Outlined.Schedule,
                            text = LocaleUtils.formatTimeRange(exam.startTime, exam.endTime, strings.lang)
                        )
                        if (!exam.room.isNullOrBlank()) {
                            MetaIconText(
                                icon = Icons.Outlined.MeetingRoom,
                                text = "${strings.room}: ${LocaleUtils.localizeDigits(exam.room, strings.lang)}"
                            )
                        }
                    }
                }

                // Live Countdown Boxes
                if (!countdown.isCompleted && !countdown.isLive) {
                    Spacer(Modifier.height(2.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        CountdownTile(
                            value = LocaleUtils.num(countdown.days, strings.lang),
                            unit = strings.unitDays,
                            modifier = Modifier.weight(1f)
                        )
                        CountdownTile(
                            value = LocaleUtils.num(countdown.hours, strings.lang),
                            unit = strings.unitHours,
                            modifier = Modifier.weight(1f)
                        )
                        CountdownTile(
                            value = LocaleUtils.num(countdown.minutes, strings.lang),
                            unit = strings.unitMins,
                            modifier = Modifier.weight(1f)
                        )
                        if (showSeconds) {
                            CountdownTile(
                                value = LocaleUtils.num(countdown.seconds, strings.lang),
                                unit = strings.unitSecs,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
        }
    }
}

@Composable
private fun CountdownTile(
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(10.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 6.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
