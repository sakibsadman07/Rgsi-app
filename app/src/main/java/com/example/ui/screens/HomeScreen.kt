package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClassDay
import com.example.data.ClassStatus
import com.example.data.ExamEntry
import com.example.data.RoutineEntry
import com.example.data.SyncSnapshot
import com.example.data.UiState
import com.example.data.parseHexColor
import com.example.ui.components.CreditFooter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoutinePeriodCard
import com.example.ui.components.SyncStatusBanner
import com.example.ui.theme.LocalAccentGradient
import com.example.util.AppStrings
import com.example.util.LocaleUtils
import java.util.Calendar

@Composable
fun HomeScreen(
    routineState: UiState<SyncSnapshot<RoutineEntry>>,
    examsState: UiState<SyncSnapshot<ExamEntry>>,
    nowMillis: Long,
    strings: AppStrings,
    onOpenExams: () -> Unit,
    onOpenRoutine: () -> Unit
) {
    val accent = LocalAccentGradient.current
    val todayCal = remember(nowMillis / 60_000L) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val todayDay = ClassDay.fromCalendarDay(todayCal.get(Calendar.DAY_OF_WEEK))
    val dateText = LocaleUtils.formatCalendarDate(todayCal, strings.lang)
    val weekdayText = LocaleUtils.dayName(todayDay, strings.lang)

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Hero Date & Institute Banner
        item(key = "hero") {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(22.dp))
                    .background(accent.start)
            ) {
                if (!accent.isLiteMode) {
                    Image(
                        painter = painterResource(id = R.drawable.img_rgsi_hero_1796654017056),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.matchParentSize()
                    )
                    Box(
                        modifier = Modifier
                            .matchParentSize()
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        accent.start.copy(alpha = 0.84f),
                                        accent.end.copy(alpha = 0.56f)
                                    )
                                )
                            )
                    )
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.2f)
                        ) {
                            Text(
                                text = strings.semesterLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Text(
                            text = weekdayText,
                            style = MaterialTheme.typography.labelLarge,
                            color = Color.White.copy(alpha = 0.95f)
                        )
                    }

                    Text(
                        text = dateText,
                        style = MaterialTheme.typography.headlineMedium,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = strings.instituteName,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White.copy(alpha = 0.9f)
                    )
                    Text(
                        text = strings.classStartInfo,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }
            }
        }

        // Sync/offline indicator
        if (routineState is UiState.Success) {
            val snap = routineState.data
            if (snap.isFromCache || !snap.isFromCloud) {
                item(key = "sync_banner") {
                    SyncStatusBanner(
                        isFromCache = snap.isFromCache,
                        isFromCloud = snap.isFromCloud,
                        strings = strings
                    )
                }
            }
        }

        // Main Today Section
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
                    EmptyStateCard(
                        title = "Error",
                        subtitle = routineState.message
                    )
                }
            }

            is UiState.Success -> {
                val allRoutine = routineState.data.items
                val todayEntries = allRoutine
                    .filter { it.dayOfWeek.equals(todayDay.key, ignoreCase = true) }
                    .sortedBy { it.startPeriod }

                if (todayDay.isWeekend || todayEntries.isEmpty()) {
                    item(key = "weekend") {
                        EmptyStateCard(
                            title = strings.weekendTitle,
                            subtitle = strings.weekendDesc,
                            icon = Icons.Outlined.Weekend,
                            modifier = Modifier.testTag("home_weekend_card")
                        )
                    }
                } else {
                    val statuses = todayEntries.associate { it.id to LocaleUtils.computeClassStatus(it, nowMillis) }
                    val liveClass = todayEntries.firstOrNull { !it.freePeriod && statuses[it.id] == ClassStatus.LIVE }
                    val nextClass = todayEntries.firstOrNull { !it.freePeriod && statuses[it.id] == ClassStatus.UPCOMING }
                    val spotlight = liveClass ?: nextClass

                    if (spotlight != null) {
                        item(key = "spotlight") {
                            SpotlightClassCard(
                                entry = spotlight,
                                isLive = liveClass != null,
                                strings = strings
                            )
                        }
                    } else {
                        item(key = "all_done") {
                            EmptyStateCard(
                                title = strings.allFinishedTitle,
                                subtitle = strings.allFinishedDesc,
                                icon = Icons.Outlined.CheckCircle
                            )
                        }
                    }

                    item(key = "today_header") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = strings.todaysClasses,
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onBackground
                            )
                            Text(
                                text = strings.tabRoutine,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable { onOpenRoutine() }
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }

                    items(todayEntries, key = { it.id }) { entry ->
                        RoutinePeriodCard(
                            entry = entry,
                            strings = strings,
                            status = statuses[entry.id]
                        )
                    }
                }
            }
        }

        // Next Upcoming Exam Mini Card
        if (examsState is UiState.Success) {
            val upcomingExam = examsState.data.items.firstOrNull {
                !LocaleUtils.computeExamCountdown(it, nowMillis).isCompleted
            }
            if (upcomingExam != null) {
                item(key = "next_exam_preview") {
                    val cd = LocaleUtils.computeExamCountdown(upcomingExam, nowMillis)
                    val color = parseHexColor(upcomingExam.subjectColorHex)
                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenExams() }
                            .testTag("home_next_exam_card"),
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(CircleShape)
                                    .background(color.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.School,
                                    contentDescription = strings.upcomingExamSpotlight,
                                    tint = color,
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.upcomingExamSpotlight,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "${upcomingExam.subject} (${LocaleUtils.localizeDigits(upcomingExam.subjectCode, strings.lang)})",
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = LocaleUtils.formatIsoDate(upcomingExam.dateIso, strings.lang, includeDay = true),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                val badgeText = if (cd.isLive) {
                                    strings.statusInProgress
                                } else {
                                    "${LocaleUtils.num(cd.days, strings.lang)}${strings.unitDays} ${LocaleUtils.num(cd.hours, strings.lang)}${strings.unitHours}"
                                }
                                Text(
                                    text = badgeText,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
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

@Composable
private fun SpotlightClassCard(
    entry: RoutineEntry,
    isLive: Boolean,
    strings: AppStrings
) {
    val subjectColor = parseHexColor(entry.subjectColorHex)
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("home_spotlight_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
        border = BorderStroke(1.dp, subjectColor.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.EventAvailable,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isLive) strings.currentClass else strings.nextClass,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
                Spacer(Modifier.weight(1f))
                Text(
                    text = LocaleUtils.periodLabel(entry, strings.lang),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
            Text(
                text = entry.subject,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Schedule,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = LocaleUtils.formatTimeRange(entry.startTime, entry.endTime, strings.lang),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                if (entry.room.isNotBlank()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Outlined.MeetingRoom,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${strings.room} ${LocaleUtils.localizeDigits(entry.room, strings.lang)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
            if (entry.teacher.isNotBlank()) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Outlined.Person,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "${entry.teacher} (${entry.teacherCode})",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
