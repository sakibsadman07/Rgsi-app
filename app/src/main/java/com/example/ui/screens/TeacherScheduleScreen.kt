package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material.icons.outlined.SwapHoriz
import androidx.compose.material.icons.outlined.ViewWeek
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.ClassDay
import com.example.data.ClassStatus
import com.example.data.DefaultScheduleData
import com.example.data.DepartmentEntry
import com.example.data.RoutineEntry
import com.example.data.SyncSnapshot
import com.example.data.TeacherEntry
import com.example.data.UiState
import com.example.ui.components.AdminReviewNeededPill
import com.example.ui.components.ClassCountdownPill
import com.example.ui.components.CreditFooter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.MetaIconText
import com.example.ui.components.StatusBadge
import com.example.ui.components.SyncStatusBanner
import com.example.ui.components.TeacherPickerDialog
import com.example.ui.components.frostedGlassSheen
import com.example.ui.theme.FrostedCardShape
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.StatusLiveFg
import com.example.ui.theme.StatusLiveFgDark
import com.example.ui.theme.frostedCardFill
import com.example.ui.theme.frostedGlassBorder
import com.example.ui.theme.subjectBadgeBg
import com.example.ui.theme.subjectBadgeFg
import com.example.util.AppStrings
import com.example.util.LocaleUtils
import java.util.Calendar

private enum class TeacherViewMode {
    TODAY,
    FULL_WEEK
}

/**
 * Dedicated cross-department Teacher Schedule screen.
 * Searches ALL departments' real routine entries for the selected teacher (full name & abbreviation).
 * Never fabricates classes, departments, rooms, or semesters — shows "তথ্য যোগ করা হয়নি" if missing.
 */
@Composable
fun TeacherScheduleScreen(
    selectedTeacher: TeacherEntry,
    allTeachers: List<TeacherEntry>,
    departments: List<DepartmentEntry>,
    allRoutineState: UiState<SyncSnapshot<RoutineEntry>>,
    savedDepartmentId: String?,
    nowMillis: Long,
    strings: AppStrings,
    onChangeTeacher: (TeacherEntry) -> Unit,
    onSwitchToStudentView: (departmentId: String) -> Unit
) {
    val accent = LocalAccentGradient.current
    val minuteBucket = nowMillis / 60_000L
    val todayCal = remember(minuteBucket) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val todayDay = remember(todayCal) { ClassDay.fromCalendarDay(todayCal.get(Calendar.DAY_OF_WEEK)) }
    val todayDateText = remember(todayCal, strings.lang) { LocaleUtils.formatCalendarDate(todayCal, strings.lang) }

    var viewMode by remember { mutableStateOf(TeacherViewMode.FULL_WEEK) }
    var selectedDayFilter by remember { mutableStateOf<ClassDay?>(null) } // null = All days in Full Week
    var showTeacherPicker by remember { mutableStateOf(false) }
    var showDepartmentPicker by remember { mutableStateOf(false) }

    val departmentNameById = remember(departments) {
        departments.associate { it.id to it.nameEn.trim() }
    }
    val departmentNeedsReviewById = remember(departments) {
        departments.associate { it.id to !it.effectiveRoutineReviewed }
    }
    val activeDepartments = remember(departments) {
        departments
            .filter { it.active }
            .sortedWith(compareBy<DepartmentEntry> { it.displayOrder }.thenBy { it.nameEn.lowercase() })
    }

    val allMatchedEntries = remember(allRoutineState, selectedTeacher) {
        val raw = (allRoutineState as? UiState.Success)?.data?.items.orEmpty()
        raw.filter { it.matchesTeacher(selectedTeacher) }
            .sortedWith(
                compareBy<RoutineEntry> { ClassDay.fromKey(it.dayOfWeek).ordinal }
                    .thenBy { it.startPeriod }
                    .thenBy { it.startTime }
                    .thenBy { it.departmentId }
            )
    }

    val totalPeriods = remember(allMatchedEntries) {
        allMatchedEntries.sumOf { it.periodCount }
    }
    val distinctDeptCount = remember(allMatchedEntries) {
        allMatchedEntries.mapNotNull { it.departmentId.takeIf(String::isNotBlank) }.distinct().size
    }

    val chipFill = frostedCardFill(accent.isDark, accent.isLiteMode)
    val chipBorder = frostedGlassBorder(accent.isDark, accent.isLiteMode)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("teacher_schedule_screen"),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Teacher profile header + quick switch actions
        item(key = "teacher_header") {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FrostedCardShape,
                color = frostedCardFill(accent.isDark, accent.isLiteMode, strong = true),
                border = BorderStroke(1.2.dp, frostedGlassBorder(accent.isDark, accent.isLiteMode, MaterialTheme.colorScheme.primary)),
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlassSheen(accent.isDark, accent.isLiteMode)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(46.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Person,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(24.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.teacherScheduleTitle,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = selectedTeacher.displayLabel,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.ExtraBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (allMatchedEntries.isNotEmpty()) {
                                Text(
                                    text = strings.teacherStatsSummary(
                                        classCount = allMatchedEntries.size,
                                        periodCount = totalPeriods,
                                        deptCount = distinctDeptCount
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { showTeacherPicker = true },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("teacher_change_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.SwapHoriz,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = strings.changeTeacherBtn,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        OutlinedButton(
                            onClick = {
                                if (!savedDepartmentId.isNullOrBlank() && activeDepartments.any { it.id == savedDepartmentId }) {
                                    onSwitchToStudentView(savedDepartmentId)
                                } else {
                                    showDepartmentPicker = true
                                }
                            },
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("teacher_switch_student_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.School,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(5.dp))
                            Text(
                                text = strings.studentDeptViewBtn,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Today / Full Week toggle
        item(key = "view_mode_toggle") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = viewMode == TeacherViewMode.TODAY,
                    onClick = {
                        viewMode = TeacherViewMode.TODAY
                        selectedDayFilter = todayDay
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.CalendarToday,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = "${strings.viewModeToday} (${LocaleUtils.dayName(todayDay, strings.lang, short = true)})",
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = chipFill,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = viewMode == TeacherViewMode.TODAY,
                        borderColor = chipBorder,
                        selectedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("teacher_mode_today")
                )

                FilterChip(
                    selected = viewMode == TeacherViewMode.FULL_WEEK,
                    onClick = {
                        viewMode = TeacherViewMode.FULL_WEEK
                        selectedDayFilter = null
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.ViewWeek,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = strings.viewModeFullWeek,
                            fontWeight = FontWeight.SemiBold
                        )
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = chipFill,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = viewMode == TeacherViewMode.FULL_WEEK,
                        borderColor = chipBorder,
                        selectedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("teacher_mode_full_week")
                )
            }
        }

        // Day filter pills
        item(key = "day_filter_row") {
            LazyRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                item(key = "filter_all") {
                    val isAll = viewMode == TeacherViewMode.FULL_WEEK && selectedDayFilter == null
                    FilterChip(
                        selected = isAll,
                        onClick = {
                            viewMode = TeacherViewMode.FULL_WEEK
                            selectedDayFilter = null
                        },
                        label = { Text(strings.filterAllDays, fontWeight = if (isAll) FontWeight.Bold else FontWeight.Medium) },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = chipFill,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isAll,
                            borderColor = chipBorder,
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("teacher_day_filter_all")
                    )
                }
                items(ClassDay.classDays, key = { it.key }) { day ->
                    val isSelected = selectedDayFilter == day
                    val isToday = day == todayDay
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedDayFilter = day
                            viewMode = if (day == todayDay) TeacherViewMode.TODAY else TeacherViewMode.FULL_WEEK
                        },
                        label = {
                            Text(
                                text = LocaleUtils.dayName(day, strings.lang, short = true) + if (isToday) " •" else "",
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                            )
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = FilterChipDefaults.filterChipColors(
                            containerColor = chipFill,
                            selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ),
                        border = FilterChipDefaults.filterChipBorder(
                            enabled = true,
                            selected = isSelected,
                            borderColor = chipBorder,
                            selectedBorderColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier.testTag("teacher_day_filter_${day.key.lowercase()}")
                    )
                }
            }
        }

        // Main Schedule Content
        when (allRoutineState) {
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
                    EmptyStateCard(title = "Error", subtitle = allRoutineState.message)
                }
            }

            is UiState.Success -> {
                val snap = allRoutineState.data
                if (snap.isFromCache || !snap.isFromCloud) {
                    item(key = "sync_banner") {
                        SyncStatusBanner(snap.isFromCache, snap.isFromCloud, strings)
                    }
                }

                if (allMatchedEntries.isEmpty()) {
                    item(key = "no_schedule_anywhere") {
                        EmptyStateCard(
                            title = strings.teacherNoScheduleFound,
                            subtitle = strings.teacherNoScheduleDesc,
                            icon = Icons.Outlined.EventBusy,
                            modifier = Modifier.testTag("teacher_no_schedule_card")
                        )
                    }
                } else {
                    val activeDay = when {
                        viewMode == TeacherViewMode.TODAY -> todayDay
                        selectedDayFilter != null -> selectedDayFilter
                        else -> null
                    }

                    if (activeDay != null) {
                        val dayEntries = allMatchedEntries.filter {
                            it.dayOfWeek.equals(activeDay.key, ignoreCase = true)
                        }
                        item(key = "single_day_header") {
                            WeekdayHeaderPill(
                                day = activeDay,
                                subtitle = if (activeDay == todayDay) todayDateText else null,
                                count = dayEntries.size,
                                isToday = activeDay == todayDay,
                                strings = strings
                            )
                        }
                        if (dayEntries.isEmpty()) {
                            item(key = "single_day_empty") {
                                EmptyStateCard(
                                    title = strings.teacherNoClassesTitle,
                                    subtitle = strings.teacherNoClassesDesc,
                                    icon = Icons.Outlined.EventBusy
                                )
                            }
                        } else {
                            items(dayEntries, key = { "ts_${it.id}" }) { entry ->
                                val status = if (activeDay == todayDay) {
                                    LocaleUtils.computeClassStatus(entry, nowMillis)
                                } else null
                                TeacherClassCard(
                                    entry = entry,
                                    departmentName = departmentNameById[entry.departmentId]
                                        ?.takeIf(String::isNotBlank)
                                        ?: strings.infoNotAdded,
                                    needsAdminReview = departmentNeedsReviewById[entry.departmentId] == true,
                                    strings = strings,
                                    status = status,
                                    nowMillis = if (activeDay == todayDay) nowMillis else null
                                )
                            }
                        }
                    } else {
                        // Full week grouped by weekday (Sun–Thu)
                        ClassDay.classDays.forEach { day ->
                            val dayEntries = allMatchedEntries.filter {
                                it.dayOfWeek.equals(day.key, ignoreCase = true)
                            }
                            if (dayEntries.isNotEmpty()) {
                                item(key = "hdr_${day.key}") {
                                    WeekdayHeaderPill(
                                        day = day,
                                        subtitle = if (day == todayDay) todayDateText else null,
                                        count = dayEntries.size,
                                        isToday = day == todayDay,
                                        strings = strings
                                    )
                                }
                                items(dayEntries, key = { "fw_${it.id}" }) { entry ->
                                    val status = if (day == todayDay) {
                                        LocaleUtils.computeClassStatus(entry, nowMillis)
                                    } else null
                                    TeacherClassCard(
                                        entry = entry,
                                        departmentName = departmentNameById[entry.departmentId]
                                            ?.takeIf(String::isNotBlank)
                                            ?: strings.infoNotAdded,
                                        needsAdminReview = departmentNeedsReviewById[entry.departmentId] == true,
                                        strings = strings,
                                        status = status,
                                        nowMillis = if (day == todayDay) nowMillis else null
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "footer") {
            CreditFooter(strings = strings, extraBottomPadding = 12.dp)
        }
    }

    if (showTeacherPicker) {
        TeacherPickerDialog(
            teachers = allTeachers,
            selectedTeacherId = selectedTeacher.id,
            selectedTeacherName = selectedTeacher.name,
            selectedTeacherAbbr = selectedTeacher.abbreviation,
            strings = strings,
            onSelect = { picked -> onChangeTeacher(picked) },
            onDismiss = { showTeacherPicker = false }
        )
    }

    if (showDepartmentPicker) {
        AlertDialog(
            onDismissRequest = { showDepartmentPicker = false },
            title = {
                Text(
                    text = strings.departmentLabel,
                    fontWeight = FontWeight.Bold
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = strings.selectDeptToContinue,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    activeDepartments.forEach { dept ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable {
                                    showDepartmentPicker = false
                                    onSwitchToStudentView(dept.id)
                                }
                                .testTag("switch_dept_dialog_${dept.id}")
                        ) {
                            Text(
                                text = dept.displayLabel(includeBengali = strings.lang == AppLanguage.BN),
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
                            )
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showDepartmentPicker = false }) {
                    Text(strings.cancel)
                }
            }
        )
    }
}

@Composable
private fun WeekdayHeaderPill(
    day: ClassDay,
    subtitle: String?,
    count: Int,
    isToday: Boolean,
    strings: AppStrings
) {
    val accent = LocalAccentGradient.current
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = frostedCardFill(accent.isDark, accent.isLiteMode),
        border = BorderStroke(
            width = if (isToday) 1.3.dp else 1.dp,
            color = if (isToday) MaterialTheme.colorScheme.primary else frostedGlassBorder(accent.isDark, accent.isLiteMode)
        ),
        shadowElevation = 0.dp,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = LocaleUtils.dayName(day, strings.lang),
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (isToday) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer
                    ) {
                        Text(
                            text = strings.todayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                        )
                    }
                }
                if (!subtitle.isNullOrBlank()) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            Text(
                text = if (strings.lang == AppLanguage.BN) {
                    "${LocaleUtils.num(count, strings.lang)}টি ক্লাস"
                } else {
                    "$count class${if (count == 1) "" else "es"}"
                },
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun TeacherClassCard(
    entry: RoutineEntry,
    departmentName: String,
    needsAdminReview: Boolean,
    strings: AppStrings,
    status: ClassStatus?,
    nowMillis: Long?
) {
    val accent = LocalAccentGradient.current
    val subjectColor = remember(entry.subject, entry.subjectColorHex) {
        DefaultScheduleData.resolveSubjectColor(entry.subject, entry.subjectColorHex)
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
    val weekdayText = remember(entry.dayOfWeek, strings.lang) {
        LocaleUtils.dayName(ClassDay.fromKey(entry.dayOfWeek), strings.lang, short = true)
    }
    val roomDisplay = remember(entry.room, strings.room, strings.infoNotAdded, strings.lang) {
        val clean = entry.room.trim()
        if (clean.isNotEmpty() && clean != "—") {
            "${strings.room}: ${LocaleUtils.localizeDigits(clean, strings.lang)}"
        } else {
            "${strings.room}: ${strings.infoNotAdded}"
        }
    }
    val semesterDisplay = entry.semester.trim().ifEmpty { strings.infoNotAdded }
    val minuteBucket = nowMillis?.div(60_000L)
    val countdown = remember(entry.id, entry.startTime, entry.endTime, minuteBucket, status) {
        if (nowMillis != null && status != null && status != ClassStatus.FINISHED) {
            LocaleUtils.computeClassCountdown(entry, nowMillis)
        } else null
    }

    val isLive = status == ClassStatus.LIVE
    val borderColor = if (isLive) {
        if (accent.isDark) StatusLiveFgDark.copy(alpha = 0.85f) else StatusLiveFg.copy(alpha = 0.75f)
    } else {
        frostedGlassBorder(accent.isDark, accent.isLiteMode, subjectColor)
    }
    val badgeBg = remember(subjectColor, accent.isDark) { subjectBadgeBg(subjectColor, accent.isDark) }
    val badgeFg = remember(subjectColor, accent.isDark) { subjectBadgeFg(subjectColor, accent.isDark) }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("teacher_class_card_${entry.id}"),
        shape = FrostedCardShape,
        color = frostedCardFill(accent.isDark, accent.isLiteMode),
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = 0.dp,
        border = BorderStroke(if (isLive) 1.5.dp else 1.1.dp, borderColor)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .frostedGlassSheen(accent.isDark, accent.isLiteMode)
                .drawWithCache {
                    val stripeSize = Size(6.dp.toPx(), size.height)
                    onDrawBehind {
                        drawRect(color = subjectColor, topLeft = Offset.Zero, size = stripeSize)
                    }
                }
                .padding(start = 20.dp, end = 14.dp, top = 12.dp, bottom = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            // Top row: explicit Department badge + Weekday + Live status
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(0.7.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.School,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(13.dp)
                            )
                            Text(
                                text = departmentName,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    Text(
                        text = weekdayText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1
                    )
                }
                if (status != null) {
                    StatusBadge(status = status, strings = strings)
                }
            }

            // Period range + exact duration badge row
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = badgeBg,
                    border = BorderStroke(0.6.dp, subjectColor.copy(alpha = if (accent.isDark) 0.4f else 0.25f))
                ) {
                    Text(
                        text = periodText,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = badgeFg,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = "• $durationText",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                if (needsAdminReview) {
                    AdminReviewNeededPill(label = strings.adminReviewNeededBadge)
                }
            }

            // Subject + optional subject code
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
                    text = entry.subject.ifBlank { strings.infoNotAdded },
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
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }

            if (countdown != null) {
                ClassCountdownPill(
                    countdown = countdown,
                    subjectColor = subjectColor,
                    strings = strings
                )
            }

            // Time + Room
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                MetaIconText(
                    icon = Icons.Outlined.Schedule,
                    text = timeRangeText
                )
                MetaIconText(
                    icon = Icons.Outlined.MeetingRoom,
                    text = roomDisplay,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }

            // Semester + optional note
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = semesterDisplay,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (!entry.note.isNullOrBlank()) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.StickyNote2,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = entry.note,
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
