package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ClassDay
import com.example.data.ClassStatus
import com.example.data.DefaultScheduleData
import com.example.data.RoutineEntry
import com.example.data.SyncSnapshot
import com.example.data.TeacherEntry
import com.example.data.UiState
import com.example.ui.components.CreditFooter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoutinePeriodCard
import com.example.ui.components.RoutineReviewNoticeBanner
import com.example.ui.components.SyncStatusBanner
import com.example.ui.components.TeacherViewBanner
import com.example.ui.components.WeekendGlassCard
import com.example.ui.components.glassPanelFinish
import com.example.ui.components.subtleGlassDepth
import com.example.ui.theme.FrostedCardShape
import com.example.ui.theme.GlassElectricBlue
import com.example.ui.theme.GlassElectricBlueSoft
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.frostedCardFill
import com.example.ui.theme.frostedGlassBorder
import com.example.ui.theme.frostedGlassBorderBrush
import com.example.util.AppStrings
import com.example.util.LocaleUtils

@Composable
fun RoutineScreen(
    routineState: UiState<SyncSnapshot<RoutineEntry>>,
    nowMillis: Long,
    strings: AppStrings,
    departmentHasAnyRoutine: Boolean = true,
    selectedTeacher: TeacherEntry? = null,
    onClearTeacherView: () -> Unit = {},
    selectedDepartmentName: String? = null,
    routineNeedsReview: Boolean = false,
    teachers: List<TeacherEntry> = DefaultScheduleData.defaultTeachers
) {
    val allEntriesForRollover = remember(routineState) {
        (routineState as? UiState.Success)?.data?.items.orEmpty()
    }

    val scheduleResolution = remember(nowMillis / 60_000L, allEntriesForRollover) {
        LocaleUtils.resolveHomeSchedule(nowMillis, allEntriesForRollover)
    }

    val todayDay = scheduleResolution.todayDay
    val autoTargetDay = scheduleResolution.targetDay ?: todayDay
    val isRolledOver = !scheduleResolution.isShowingToday && scheduleResolution.targetDay != null

    var userPickedDay by remember { mutableStateOf(false) }
    var selectedDay by remember { mutableStateOf(autoTargetDay) }
    val chipRowState = rememberLazyListState()

    // Keep automatically synced to next class day after 1:15 PM or weekend unless user manually picks a day
    LaunchedEffect(autoTargetDay, userPickedDay) {
        if (!userPickedDay) {
            selectedDay = autoTargetDay
        }
    }

    // Smoothly bring the initial/selected day chip into view
    LaunchedEffect(selectedDay) {
        val idx = ClassDay.entries.indexOf(selectedDay).coerceAtLeast(0)
        chipRowState.animateScrollToItem((idx - 1).coerceAtLeast(0))
    }

    val accent = LocalAccentGradient.current
    val loadedItems = (routineState as? UiState.Success)?.data?.items
    val selectedDayEntries = remember(loadedItems, selectedDay) {
        loadedItems
            ?.filter { it.dayOfWeek.equals(selectedDay.key, ignoreCase = true) }
            ?.sortedBy { it.startPeriod }
            .orEmpty()
    }
    val isViewingToday = selectedDay == todayDay
    val minuteBucket = nowMillis / 60_000L
    val liveStatuses = remember(selectedDayEntries, isViewingToday, minuteBucket) {
        if (isViewingToday) {
            selectedDayEntries.associate { it.id to LocaleUtils.computeClassStatus(it, nowMillis) }
        } else emptyMap()
    }
    val chipFill = frostedCardFill(accent.isDark, accent.isLiteMode)
    val chipBorderColor = frostedGlassBorder(accent.isDark, accent.isLiteMode)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("routine_screen")
    ) {
        // Horizontal Sunday–Saturday selector pills
        LazyRow(
            state = chipRowState,
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ClassDay.entries, key = { it.key }, contentType = { "day_chip" }) { day ->
                val isSelected = day == selectedDay
                val isToday = day == todayDay
                FilterChip(
                    selected = isSelected,
                    onClick = {
                        selectedDay = day
                        userPickedDay = (day != autoTargetDay)
                    },
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = LocaleUtils.dayName(day, strings.lang, short = true),
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                            )
                            if (isToday) {
                                Text("•", fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                    shape = RoundedCornerShape(14.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = chipFill,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = chipBorderColor,
                        selectedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("routine_day_chip_${day.key.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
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

            // Subtle rollover notice when automatically showing next working day after 1:15 PM or weekend
            if (isRolledOver && selectedDay == autoTargetDay) {
                item(key = "rollover_notice") {
                    val accent = LocalAccentGradient.current
                    val blueAccent = if (accent.isDark) GlassElectricBlueSoft else GlassElectricBlue
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .subtleGlassDepth(accent.isDark, accent.isLiteMode, cornerRadius = 16.dp),
                        shape = FrostedCardShape,
                        color = frostedCardFill(accent.isDark, accent.isLiteMode, strong = true),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        border = BorderStroke(0.9.dp, frostedGlassBorderBrush(accent.isDark, accent.isLiteMode, blueAccent)),
                        shadowElevation = 0.dp
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .glassPanelFinish(accent.isDark, accent.isLiteMode)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Schedule,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = if (todayDay.isWeekend) {
                                        strings.weekendShowingNextNotice
                                    } else {
                                        strings.afterLastClassNotice
                                    },
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                            if (scheduleResolution.todayFinished) {
                                TextButton(
                                    onClick = {
                                        selectedDay = todayDay
                                        userPickedDay = true
                                    },
                                    contentPadding = PaddingValues(horizontal = 4.dp, vertical = 0.dp),
                                    modifier = Modifier.testTag("routine_view_today_finished")
                                ) {
                                    Text(
                                        text = strings.viewTodayFinished,
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                }
                            }
                        }
                    }
                }
            }

            item(key = "day_header") {
                val contextBadge = when {
                    selectedDay == todayDay -> strings.todayLabel
                    isRolledOver && selectedDay == autoTargetDay && scheduleResolution.isTomorrow -> strings.tomorrowLabel
                    isRolledOver && selectedDay == autoTargetDay -> strings.nextClassDayLabel
                    else -> null
                }
                val accent = LocalAccentGradient.current
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .subtleGlassDepth(accent.isDark, accent.isLiteMode, cornerRadius = 16.dp),
                    shape = FrostedCardShape,
                    color = frostedCardFill(accent.isDark, accent.isLiteMode),
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(0.9.dp, frostedGlassBorderBrush(accent.isDark, accent.isLiteMode)),
                    shadowElevation = 0.dp
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .glassPanelFinish(accent.isDark, accent.isLiteMode)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = LocaleUtils.dayName(selectedDay, strings.lang),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (contextBadge != null) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer
                                ) {
                                    Text(
                                        text = contextBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.SemiBold,
                                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                        Text(
                            text = if (selectedDay.isWeekend) {
                                strings.noClassesLabel
                            } else {
                                LocaleUtils.formatTimeRange("08:00", "13:15", strings.lang)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (routineState) {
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
                        EmptyStateCard(title = "Error", subtitle = routineState.message)
                    }
                }

                is UiState.Success -> {
                    val snap = routineState.data
                    if (snap.isFromCache || !snap.isFromCloud) {
                        item(key = "sync_banner") {
                            SyncStatusBanner(snap.isFromCache, snap.isFromCloud, strings)
                        }
                    }

                    if (!departmentHasAnyRoutine) {
                        item(key = "dept_empty", contentType = "empty") {
                            EmptyStateCard(
                                title = strings.deptRoutineEmptyTitle,
                                subtitle = strings.deptRoutineEmptyDesc,
                                icon = Icons.Outlined.EventBusy,
                                modifier = Modifier.testTag("routine_dept_empty_card")
                            )
                        }
                    } else if (selectedDay.isWeekend) {
                        item(key = "weekend_empty", contentType = "empty") {
                            WeekendGlassCard(
                                title = strings.weekendTitle,
                                dateLine = LocaleUtils.dayName(selectedDay, strings.lang),
                                description = strings.weekendDesc,
                                badgeLabel = strings.noClassesLabel,
                                modifier = Modifier.testTag("routine_weekend_card")
                            )
                        }
                    } else if (selectedDayEntries.isEmpty()) {
                        item(key = "day_empty", contentType = "empty") {
                            EmptyStateCard(
                                title = if (selectedTeacher != null) strings.teacherNoClassesTitle else strings.noClassesLabel,
                                subtitle = if (selectedTeacher != null) strings.teacherNoClassesDesc else strings.freePeriodDesc,
                                icon = Icons.Outlined.EventBusy,
                                modifier = Modifier.testTag("routine_day_empty_card")
                            )
                        }
                    } else {
                        val hasLiveNow = isViewingToday && liveStatuses.values.any { it == ClassStatus.LIVE }
                        val nextClassId = if (isViewingToday && !hasLiveNow) {
                            selectedDayEntries.firstOrNull { !it.freePeriod && liveStatuses[it.id] == ClassStatus.UPCOMING }?.id
                        } else null
                        items(selectedDayEntries, key = { it.id }, contentType = { "routine_card" }) { entry ->
                            RoutinePeriodCard(
                                entry = entry,
                                strings = strings,
                                status = if (isViewingToday) liveStatuses[entry.id] else null,
                                nowMillis = if (isViewingToday) nowMillis else null,
                                showBreakdownDefault = entry.isCombined,
                                isNextClass = entry.id == nextClassId,
                                teachers = teachers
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
}
