package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClassDay
import com.example.data.DefaultScheduleData
import com.example.data.ExamEntry
import com.example.data.RoutineEntry
import com.example.data.SyncSnapshot
import com.example.data.TeacherEntry
import com.example.data.UiState
import com.example.ui.components.CompactScheduleCardShell
import com.example.ui.components.CreditFooter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoutinePeriodCard
import com.example.ui.components.RoutineReviewNoticeBanner
import com.example.ui.components.TeacherViewBanner
import com.example.ui.components.WeekendGlassCard
import com.example.ui.components.glassPanelFinish
import com.example.ui.components.subtleGlassDepth
import com.example.ui.theme.FrostedCardShape
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.frostedCardFill
import com.example.ui.theme.frostedGlassBorderBrush
import com.example.ui.theme.subjectBadgeFg
import com.example.util.AppStrings
import com.example.util.LocaleUtils
import java.util.Calendar

@Composable
fun CalendarScreen(
    routineState: UiState<SyncSnapshot<RoutineEntry>>,
    examsState: UiState<SyncSnapshot<ExamEntry>>,
    nowMillis: Long,
    strings: AppStrings,
    departmentHasAnyRoutine: Boolean = true,
    selectedTeacher: TeacherEntry? = null,
    onClearTeacherView: () -> Unit = {},
    selectedDepartmentName: String? = null,
    routineNeedsReview: Boolean = false,
    teachers: List<TeacherEntry> = DefaultScheduleData.defaultTeachers
) {
    val todayCal = remember(nowMillis / 60_000L) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val todayIso = LocaleUtils.toIsoDate(
        todayCal.get(Calendar.YEAR),
        todayCal.get(Calendar.MONTH),
        todayCal.get(Calendar.DAY_OF_MONTH)
    )

    var visibleYear by remember { mutableIntStateOf(todayCal.get(Calendar.YEAR)) }
    var visibleMonth by remember { mutableIntStateOf(todayCal.get(Calendar.MONTH)) }
    var selectedIso by remember { mutableStateOf(todayIso) }

    val allRoutine = (routineState as? UiState.Success)?.data?.items.orEmpty()
    val allExams = (examsState as? UiState.Success)?.data?.items.orEmpty()

    val examsByDate = remember(allExams) { allExams.groupBy { it.dateIso } }
    val examDotColorsByDate = remember(examsByDate) {
        examsByDate.mapValues { (_, list) ->
            list.take(3).map { DefaultScheduleData.resolveSubjectColor(it.subject, it.subjectColorHex) }
        }
    }
    val routineByDay = remember(allRoutine) {
        allRoutine.groupBy { it.dayOfWeek.uppercase() }
            .mapValues { (_, list) -> list.sortedBy { it.startPeriod } }
    }
    val weekdayDotColors = remember(routineByDay) {
        ClassDay.entries.associateWith { day ->
            if (day.isWeekend) {
                emptyList()
            } else {
                routineByDay[day.key].orEmpty()
                    .filter { !it.freePeriod }
                    .map { DefaultScheduleData.resolveSubjectColorHex(it.subject, it.subjectColorHex) }
                    .distinct()
                    .take(3)
                    .map { com.example.data.parseHexColor(it) }
            }
        }
    }

    // Calendar grid cells (Sunday-first week matching Bangladesh academic week)
    val firstDayCal = remember(visibleYear, visibleMonth) {
        Calendar.getInstance().apply {
            clear()
            set(visibleYear, visibleMonth, 1)
        }
    }
    val daysInMonth = firstDayCal.getActualMaximum(Calendar.DAY_OF_MONTH)
    val leadingBlanks = (firstDayCal.get(Calendar.DAY_OF_WEEK) - Calendar.SUNDAY + 7) % 7
    val totalCells = ((leadingBlanks + daysInMonth + 6) / 7) * 7

    val selectedCal = remember(selectedIso) {
        LocaleUtils.parseIsoDate(selectedIso) ?: todayCal
    }
    val selectedDayOfWeek = ClassDay.fromCalendarDay(selectedCal.get(Calendar.DAY_OF_WEEK))
    val selectedExams = examsByDate[selectedIso].orEmpty()
    val selectedClasses = remember(selectedDayOfWeek, routineByDay) {
        if (selectedDayOfWeek.isWeekend) emptyList() else routineByDay[selectedDayOfWeek.key].orEmpty()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("calendar_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        if (selectedTeacher != null) {
            item(key = "teacher_view_banner") {
                TeacherViewBanner(
                    teacherLabel = selectedTeacher.displayLabel,
                    strings = strings,
                    onClearTeacherView = onClearTeacherView
                )
            }
        }

        if (routineNeedsReview && departmentHasAnyRoutine) {
            item(key = "routine_review_banner") {
                RoutineReviewNoticeBanner(
                    departmentName = selectedDepartmentName,
                    strings = strings
                )
            }
        }

        // Month Calendar Card
        item(key = "calendar_card") {
            val accent = LocalAccentGradient.current
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .subtleGlassDepth(accent.isDark, accent.isLiteMode, cornerRadius = 16.dp),
                shape = FrostedCardShape,
                color = frostedCardFill(accent.isDark, accent.isLiteMode, strong = true),
                border = BorderStroke(0.9.dp, frostedGlassBorderBrush(accent.isDark, accent.isLiteMode)),
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassPanelFinish(accent.isDark, accent.isLiteMode)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    // Month navigation header
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        IconButton(
                            onClick = {
                                if (visibleMonth == 0) {
                                    visibleMonth = 11
                                    visibleYear -= 1
                                } else {
                                    visibleMonth -= 1
                                }
                            },
                            modifier = Modifier.testTag("calendar_prev_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowLeft,
                                contentDescription = "Previous month"
                            )
                        }

                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "${LocaleUtils.monthName(visibleMonth, strings.lang)} ${LocaleUtils.num(visibleYear, strings.lang)}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(
                                onClick = {
                                    visibleYear = todayCal.get(Calendar.YEAR)
                                    visibleMonth = todayCal.get(Calendar.MONTH)
                                    selectedIso = todayIso
                                },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp)
                            ) {
                                Text(strings.today, style = MaterialTheme.typography.labelSmall)
                            }
                        }

                        IconButton(
                            onClick = {
                                if (visibleMonth == 11) {
                                    visibleMonth = 0
                                    visibleYear += 1
                                } else {
                                    visibleMonth += 1
                                }
                            },
                            modifier = Modifier.testTag("calendar_next_month")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                                contentDescription = "Next month"
                            )
                        }
                    }

                    // Weekday header (Sun..Sat)
                    Row(modifier = Modifier.fillMaxWidth()) {
                        ClassDay.entries.forEach { day ->
                            Text(
                                text = LocaleUtils.dayName(day, strings.lang, short = true),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = if (day.isWeekend) {
                                    MaterialTheme.colorScheme.error.copy(alpha = 0.75f)
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                textAlign = TextAlign.Center,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Calendar weeks
                    val rows = totalCells / 7
                    for (r in 0 until rows) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            for (c in 0 until 7) {
                                val cellIndex = r * 7 + c
                                val dayNum = cellIndex - leadingBlanks + 1
                                if (dayNum !in 1..daysInMonth) {
                                    Spacer(modifier = Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val cellIso = LocaleUtils.toIsoDate(visibleYear, visibleMonth, dayNum)
                                    val cellDay = ClassDay.entries[c]
                                    val examDots = examDotColorsByDate[cellIso]
                                    val isSelected = cellIso == selectedIso
                                    val isToday = cellIso == todayIso
                                    val hasExam = !examDots.isNullOrEmpty()
                                    val dotColors: List<Color> = if (hasExam) {
                                        examDots!!
                                    } else {
                                        weekdayDotColors[cellDay].orEmpty()
                                    }

                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .aspectRatio(0.95f)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(
                                                when {
                                                    isSelected -> MaterialTheme.colorScheme.primary
                                                    hasExam -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
                                                    isToday -> MaterialTheme.colorScheme.surfaceVariant
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .then(
                                                if (isToday && !isSelected) {
                                                    Modifier.border(
                                                        1.dp,
                                                        MaterialTheme.colorScheme.primary,
                                                        RoundedCornerShape(10.dp)
                                                    )
                                                } else Modifier
                                            )
                                            .clickable { selectedIso = cellIso }
                                            .testTag("calendar_cell_$cellIso"),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(2.dp)
                                        ) {
                                            Text(
                                                text = LocaleUtils.num(dayNum, strings.lang),
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = if (isSelected || isToday || hasExam) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    isSelected -> MaterialTheme.colorScheme.onPrimary
                                                    cellDay.isWeekend -> MaterialTheme.colorScheme.error.copy(alpha = 0.8f)
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                            if (dotColors.isNotEmpty()) {
                                                Row(
                                                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    dotColors.forEach { dot ->
                                                        Box(
                                                            modifier = Modifier
                                                                .size(if (hasExam) 5.5.dp else 4.dp)
                                                                .clip(CircleShape)
                                                                .background(
                                                                    if (isSelected) MaterialTheme.colorScheme.onPrimary else dot
                                                                )
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Selected Date Heading
        item(key = "selected_header") {
            val accent = LocalAccentGradient.current
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .subtleGlassDepth(accent.isDark, accent.isLiteMode, cornerRadius = 14.dp),
                shape = RoundedCornerShape(14.dp),
                color = frostedCardFill(accent.isDark, accent.isLiteMode),
                border = BorderStroke(0.9.dp, frostedGlassBorderBrush(accent.isDark, accent.isLiteMode)),
                shadowElevation = 0.dp
            ) {
                Text(
                    text = LocaleUtils.formatIsoDate(selectedIso, strings.lang, includeDay = true),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .glassPanelFinish(accent.isDark, accent.isLiteMode)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )
            }
        }

        // Exams on selected date
        if (selectedExams.isNotEmpty()) {
            item(key = "exams_sub") {
                val accent = LocalAccentGradient.current
                Surface(
                    shape = RoundedCornerShape(999.dp),
                    color = frostedCardFill(accent.isDark, accent.isLiteMode)
                ) {
                    Text(
                        text = strings.examsOnDay,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )
                }
            }
            items(selectedExams, key = { "cal_exam_${it.id}" }, contentType = { "cal_exam_card" }) { exam ->
                val accent = LocalAccentGradient.current
                val isDark = accent.isDark
                val color = remember(exam.subject, exam.subjectColorHex) {
                    DefaultScheduleData.resolveSubjectColor(exam.subject, exam.subjectColorHex)
                }
                val timeText = remember(exam.startTime, exam.endTime, strings.lang) {
                    LocaleUtils.formatTimeRange(exam.startTime, exam.endTime, strings.lang)
                }
                val metaLine = remember(exam.subjectCode, exam.room, strings.code, strings.room, strings.lang) {
                    buildList {
                        if (exam.subjectCode.isNotBlank()) {
                            add("${strings.code}: ${LocaleUtils.localizeDigits(exam.subjectCode, strings.lang)}")
                        }
                        if (!exam.room.isNullOrBlank()) {
                            add("${strings.room}: ${LocaleUtils.localizeDigits(exam.room, strings.lang)}")
                        }
                    }.joinToString("  •  ")
                }

                CompactScheduleCardShell(
                    accentColor = color,
                    horizontalPadding = 16.dp,
                    verticalPadding = 13.dp,
                    verticalSpacing = 6.dp
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.Top,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.School,
                            contentDescription = exam.subject,
                            tint = subjectBadgeFg(color, isDark),
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .size(18.dp)
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            // 1. Subject name
                            Text(
                                text = exam.subject,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            // 2. Time
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(15.dp)
                                )
                                Text(
                                    text = timeText,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1
                                )
                            }
                            // 3. Code & room
                            if (metaLine.isNotEmpty()) {
                                Text(
                                    text = metaLine,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Regular classes on selected date
        if (!departmentHasAnyRoutine && routineState is UiState.Success) {
            item(key = "cal_dept_empty") {
                EmptyStateCard(
                    title = strings.deptRoutineEmptyTitle,
                    subtitle = strings.deptRoutineEmptyDesc,
                    icon = Icons.Outlined.EventBusy
                )
            }
        } else if (selectedDayOfWeek.isWeekend) {
            item(key = "cal_weekend") {
                WeekendGlassCard(
                    title = strings.weekendTitle,
                    dateLine = LocaleUtils.formatIsoDate(selectedIso, strings.lang, includeDay = true),
                    description = strings.weekendDesc,
                    badgeLabel = strings.noClassesLabel
                )
            }
        } else if (selectedClasses.isNotEmpty()) {
            item(key = "classes_sub") {
                Text(
                    text = strings.classesOnDay,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            items(selectedClasses, key = { "cal_cls_${it.id}" }, contentType = { "routine_card" }) { entry ->
                val isSelectedToday = selectedIso == todayIso
                RoutinePeriodCard(
                    entry = entry,
                    strings = strings,
                    status = if (isSelectedToday) LocaleUtils.computeClassStatus(entry, nowMillis) else null,
                    nowMillis = if (isSelectedToday) nowMillis else null,
                    teachers = teachers
                )
            }
        } else if (selectedTeacher != null && routineState is UiState.Success) {
            item(key = "cal_teacher_empty") {
                EmptyStateCard(
                    title = strings.teacherNoClassesTitle,
                    subtitle = strings.teacherNoClassesDesc,
                    icon = Icons.Outlined.EventBusy
                )
            }
        }

        item(key = "footer") {
            CreditFooter(strings = strings)
        }
    }
}
