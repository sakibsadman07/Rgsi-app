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
import androidx.compose.foundation.border
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Layers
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import androidx.compose.ui.graphics.Color
import com.example.ui.components.CompactExamStatusLabel
import com.example.ui.components.CompactScheduleCardShell
import com.example.ui.components.CreditFooter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SyncStatusBanner
import com.example.ui.components.glassPanelFinish
import com.example.ui.components.subtleGlassDepth
import com.example.ui.theme.FrostedCardShape
import com.example.ui.theme.GlassElectricBlue
import com.example.ui.theme.GlassElectricBlueSoft
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.StatusLiveFg
import com.example.ui.theme.StatusLiveFgDark
import com.example.ui.theme.frostedCardFill
import com.example.ui.theme.frostedGlassBorderBrush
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
        verticalArrangement = Arrangement.spacedBy(10.dp)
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
                    val blueAccent = if (accent.isDark) GlassElectricBlueSoft else GlassElectricBlue
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .subtleGlassDepth(accent.isDark, accent.isLiteMode, cornerRadius = 16.dp),
                        shape = FrostedCardShape,
                        color = frostedCardFill(accent.isDark, accent.isLiteMode, strong = true),
                        border = BorderStroke(
                            0.9.dp,
                            frostedGlassBorderBrush(accent.isDark, accent.isLiteMode, accentHint = blueAccent)
                        ),
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPanelFinish(accent.isDark, accent.isLiteMode)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = "${strings.totalExamsLabel}: ${LocaleUtils.num(exams.size, strings.lang)}",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = strings.examTimeSummary,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(Modifier.width(12.dp))
                            Icon(
                                imageVector = Icons.Outlined.School,
                                contentDescription = null,
                                tint = blueAccent,
                                modifier = Modifier.size(26.dp)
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
    val dateText = remember(exam.dateIso, strings.lang) {
        LocaleUtils.formatIsoDate(exam.dateIso, strings.lang, includeDay = true)
    }
    val timeText = remember(exam.startTime, exam.endTime, strings.lang) {
        LocaleUtils.formatTimeRange(exam.startTime, exam.endTime, strings.lang)
    }
    val indexAndCodeText = remember(index, exam.subjectCode, strings.code, strings.lang) {
        buildList {
            add("#${LocaleUtils.num(index, strings.lang)}")
            if (exam.subjectCode.isNotBlank()) {
                add("${strings.code}: ${LocaleUtils.localizeDigits(exam.subjectCode, strings.lang)}")
            }
        }.joinToString("  •  ")
    }
    val roomText = remember(exam.room, strings.room, strings.lang) {
        val clean = exam.room?.trim().orEmpty()
        if (clean.isNotEmpty() && clean != "—") {
            "${strings.room}: ${LocaleUtils.localizeDigits(clean, strings.lang)}"
        } else null
    }
    val countdown = LocaleUtils.computeExamCountdown(exam, nowMillis)

    CompactScheduleCardShell(
        accentColor = subjectColor,
        isLive = countdown.isLive,
        isMuted = countdown.isCompleted,
        modifier = Modifier.testTag("exam_card_${exam.subjectCode}"),
        horizontalPadding = 14.dp,
        verticalPadding = 10.dp,
        verticalSpacing = 4.dp
    ) {
        // 1. Subject name (clearest) + compact status label
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(subjectColor)
                )
                Text(
                    text = exam.subject,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CompactExamStatusLabel(
                isLive = countdown.isLive,
                isCompleted = countdown.isCompleted,
                strings = strings
            )
        }

        // 2. Date & Time (easily scannable)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(
                modifier = Modifier.align(Alignment.CenterVertically),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = dateText,
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
            Row(
                modifier = Modifier.align(Alignment.CenterVertically),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = if (countdown.isLive) {
                        if (accent.isDark) StatusLiveFgDark else StatusLiveFg
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = timeText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                    maxLines = 1
                )
            }
        }

        // 3. Index / Code & Room — consistent outline icons
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.align(Alignment.CenterVertically),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Text(
                    text = indexAndCodeText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (roomText != null) {
                Row(
                    modifier = Modifier.align(Alignment.CenterVertically),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MeetingRoom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(13.dp)
                    )
                    Text(
                        text = roomText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }

        // 4. Compact Countdown Boxes
        if (!countdown.isCompleted && !countdown.isLive) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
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

@Composable
private fun CountdownTile(
    value: String,
    unit: String,
    modifier: Modifier = Modifier
) {
    val accent = LocalAccentGradient.current
    val isDark = accent.isDark
    val tileShape = RoundedCornerShape(10.dp)
    val tileFill = when {
        accent.isLiteMode -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
        isDark -> Color.White.copy(alpha = 0.055f)
        else -> Color(0xFFDBEAFE).copy(alpha = 0.42f)
    }
    val tileBorder = when {
        accent.isLiteMode -> Color.Transparent
        isDark -> Color.White.copy(alpha = 0.09f)
        else -> Color(0xFFBFDBFE).copy(alpha = 0.65f)
    }
    Box(
        modifier = modifier
            .clip(tileShape)
            .background(tileFill)
            .border(0.8.dp, tileBorder, tileShape)
            .padding(vertical = 5.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
