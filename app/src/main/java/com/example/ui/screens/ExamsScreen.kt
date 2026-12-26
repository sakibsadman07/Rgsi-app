package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.example.data.AppLanguage
import com.example.data.DefaultScheduleData
import com.example.data.ExamEntry
import com.example.data.PerformanceMode
import com.example.data.SyncSnapshot
import com.example.data.UiState
import com.example.ui.components.CompactExamStatusLabel
import com.example.ui.components.CreditFooter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SyncStatusBanner
import com.example.ui.components.TimelineHighlightPill
import com.example.ui.components.TimelinePastelCardShell
import com.example.ui.components.glassPanelFinish
import com.example.ui.components.subtleGlassDepth
import com.example.ui.theme.FrostedCardShape
import com.example.ui.theme.GlassElectricBlue
import com.example.ui.theme.GlassElectricBlueSoft
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.frostedCardFill
import com.example.ui.theme.frostedGlassBorderBrush
import com.example.ui.theme.pastelSubjectMetaColor
import com.example.ui.theme.pastelSubjectTitleColor
import com.example.util.AppStrings
import com.example.util.LocaleUtils
import kotlinx.coroutines.delay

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
    val sharedTickState = remember { mutableLongStateOf(nowMillis) }

    // Single shared 1-second timer scoped strictly to the live countdown tiles:
    // - Never recomposes the LazyColumn, TimelinePastelCardShell, titles, or seasonal effects.
    // - Pauses automatically when backgrounded or while actively scrolling/flinging.
    LaunchedEffect(lifecycleOwner, useSecondTicker, nowMillis / 60_000L) {
        if (!useSecondTicker) {
            sharedTickState.longValue = nowMillis
            return@LaunchedEffect
        }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                if (!listState.isScrollInProgress) {
                    sharedTickState.longValue = System.currentTimeMillis()
                }
                delay(1_000L)
            }
        }
    }

    val minuteBucket = nowMillis / 60_000L
    val loadedExams = (examsState as? UiState.Success)?.data?.items.orEmpty()
    val statusByExamId = remember(loadedExams, minuteBucket) {
        loadedExams.associate { e ->
            e.id to LocaleUtils.computeExamCountdown(e, nowMillis)
        }
    }
    val hasLiveExam = remember(statusByExamId) {
        statusByExamId.values.any { it.isLive }
    }
    val nextExamId = remember(loadedExams, statusByExamId, hasLiveExam) {
        if (hasLiveExam) null
        else loadedExams.firstOrNull { e ->
            val cd = statusByExamId[e.id]
            cd != null && !cd.isCompleted && !cd.isLive
        }?.id
    }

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
                    itemsIndexed(
                        items = exams,
                        key = { _, e -> e.id },
                        contentType = { _, _ -> "exam_card" }
                    ) { idx, exam ->
                        val baseCd = statusByExamId[exam.id]
                        ExamTimelineCard(
                            index = idx + 1,
                            exam = exam,
                            isLive = baseCd?.isLive == true,
                            isCompleted = baseCd?.isCompleted == true,
                            isNextExam = exam.id == nextExamId,
                            fallbackNowMillis = nowMillis,
                            tickMillisProvider = if (useSecondTicker) ({ sharedTickState.longValue }) else null,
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
private fun ExamTimelineCard(
    index: Int,
    exam: ExamEntry,
    isLive: Boolean,
    isCompleted: Boolean,
    isNextExam: Boolean,
    fallbackNowMillis: Long,
    tickMillisProvider: (() -> Long)?,
    strings: AppStrings
) {
    val accent = LocalAccentGradient.current
    val subjectColor = remember(exam.subject, exam.subjectColorHex) {
        DefaultScheduleData.resolveSubjectColor(exam.subject, exam.subjectColorHex)
    }
    val titleColor = remember(subjectColor, accent.isDark) {
        pastelSubjectTitleColor(subjectColor, accent.isDark)
    }
    val metaColor = remember(accent.isDark) { pastelSubjectMetaColor(accent.isDark) }

    val startTimeShort = remember(exam.startTime, strings.lang) {
        LocaleUtils.formatTimeShort(exam.startTime, strings.lang)
    }
    val endTimeShort = remember(exam.endTime, strings.lang) {
        LocaleUtils.formatTimeShort(exam.endTime, strings.lang)
    }
    val endTimeRailLabel = remember(endTimeShort, strings.lang) {
        if (strings.lang == AppLanguage.BN) "– $endTimeShort" else "to $endTimeShort"
    }
    val timeRangeShort = remember(startTimeShort, endTimeShort, strings.lang) {
        if (strings.lang == AppLanguage.BN) "$startTimeShort – $endTimeShort" else "$startTimeShort to $endTimeShort"
    }
    val dateText = remember(exam.dateIso, strings.lang) {
        LocaleUtils.formatIsoDate(exam.dateIso, strings.lang, includeDay = true)
    }
    val codeText = remember(exam.subjectCode, strings.code, strings.lang) {
        exam.subjectCode.trim().takeIf { it.isNotEmpty() }?.let {
            "${strings.code} ${LocaleUtils.localizeDigits(it, strings.lang)}"
        }
    }
    val roomText = remember(exam.room, strings.room, strings.lang) {
        val clean = exam.room?.trim().orEmpty()
        if (clean.isNotEmpty() && clean != "—") {
            "${strings.room} ${LocaleUtils.localizeDigits(clean, strings.lang)}"
        } else null
    }
    val metaLine = remember(index, dateText, timeRangeShort, codeText, roomText, strings.lang) {
        listOfNotNull(
            dateText,
            timeRangeShort,
            "#${LocaleUtils.num(index, strings.lang)}",
            codeText,
            roomText
        ).joinToString(" · ")
    }

    val isHighlighted = isLive || isNextExam

    TimelinePastelCardShell(
        startTimeLabel = startTimeShort,
        endTimeLabel = endTimeRailLabel,
        subjectColor = subjectColor,
        isHighlighted = isHighlighted,
        isFinished = isCompleted,
        modifier = Modifier.testTag("exam_card_${exam.subjectCode}"),
        horizontalPadding = 19.dp,
        verticalPadding = 19.dp,
        verticalSpacing = 7.5.dp
    ) {
        // 1. Bold subject-colored title + inline solid pill badge (Live / Next exam / Completed)
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = exam.subject,
                style = MaterialTheme.typography.titleMedium.copy(fontSize = 18.5.sp),
                fontWeight = FontWeight.Bold,
                color = titleColor,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.align(Alignment.CenterVertically)
            )
            if (isLive) {
                TimelineHighlightPill(
                    label = strings.statusInProgress,
                    subjectColor = subjectColor,
                    isLive = true,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            } else if (isNextExam) {
                TimelineHighlightPill(
                    label = strings.nextExamBadge,
                    subjectColor = subjectColor,
                    isLive = false,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            } else if (isCompleted) {
                CompactExamStatusLabel(
                    isLive = false,
                    isCompleted = true,
                    strings = strings,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        }

        // 2. Clean readable meta line matching routine cards
        Text(
            text = metaLine,
            style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.5.sp),
            fontWeight = FontWeight.Medium,
            color = metaColor,
            maxLines = 3,
            overflow = TextOverflow.Ellipsis
        )

        // 3. Isolated live countdown row (only this tiny subtree recomposes per second)
        if (!isCompleted && !isLive) {
            ExamCountdownTilesRow(
                exam = exam,
                subjectColor = subjectColor,
                fallbackNowMillis = fallbackNowMillis,
                tickMillisProvider = tickMillisProvider,
                strings = strings
            )
        }
    }
}

@Composable
private fun ExamCountdownTilesRow(
    exam: ExamEntry,
    subjectColor: Color,
    fallbackNowMillis: Long,
    tickMillisProvider: (() -> Long)?,
    strings: AppStrings
) {
    val currentMillis = tickMillisProvider?.invoke() ?: fallbackNowMillis
    val countdown = LocaleUtils.computeExamCountdown(exam, currentMillis)
    if (countdown.isCompleted || countdown.isLive) return

    val showSeconds = tickMillisProvider != null
    val accent = LocalAccentGradient.current
    val isDark = accent.isDark
    val tileShape = RoundedCornerShape(10.dp)
    val tileFill = when {
        accent.isLiteMode -> MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
        isDark -> Color.White.copy(alpha = 0.08f)
        else -> Color.White.copy(alpha = 0.68f)
    }
    val tileBorder = when {
        accent.isLiteMode -> Color.Transparent
        isDark -> subjectColor.copy(alpha = 0.24f)
        else -> subjectColor.copy(alpha = 0.18f)
    }
    val valueColor = remember(subjectColor, isDark) { pastelSubjectTitleColor(subjectColor, isDark) }
    val unitColor = remember(isDark) { pastelSubjectMetaColor(isDark) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        CountdownTile(
            value = LocaleUtils.num(countdown.days, strings.lang),
            unit = strings.unitDays,
            tileShape = tileShape,
            tileFill = tileFill,
            tileBorder = tileBorder,
            valueColor = valueColor,
            unitColor = unitColor,
            modifier = Modifier.weight(1f)
        )
        CountdownTile(
            value = LocaleUtils.num(countdown.hours, strings.lang),
            unit = strings.unitHours,
            tileShape = tileShape,
            tileFill = tileFill,
            tileBorder = tileBorder,
            valueColor = valueColor,
            unitColor = unitColor,
            modifier = Modifier.weight(1f)
        )
        CountdownTile(
            value = LocaleUtils.num(countdown.minutes, strings.lang),
            unit = strings.unitMins,
            tileShape = tileShape,
            tileFill = tileFill,
            tileBorder = tileBorder,
            valueColor = valueColor,
            unitColor = unitColor,
            modifier = Modifier.weight(1f)
        )
        if (showSeconds) {
            CountdownTile(
                value = LocaleUtils.num(countdown.seconds, strings.lang),
                unit = strings.unitSecs,
                tileShape = tileShape,
                tileFill = tileFill,
                tileBorder = tileBorder,
                valueColor = valueColor,
                unitColor = unitColor,
                modifier = Modifier.weight(1f)
            )
        }
    }
}

@Composable
private fun CountdownTile(
    value: String,
    unit: String,
    tileShape: RoundedCornerShape,
    tileFill: Color,
    tileBorder: Color,
    valueColor: Color,
    unitColor: Color,
    modifier: Modifier = Modifier
) {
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
                color = valueColor,
                maxLines = 1
            )
            Text(
                text = unit,
                style = MaterialTheme.typography.labelSmall,
                color = unitColor,
                maxLines = 1
            )
        }
    }
}
