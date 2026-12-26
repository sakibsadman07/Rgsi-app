package com.example.ui.screens

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.CalendarToday
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.EventAvailable
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.ClassDay
import com.example.data.ClassStatus
import com.example.data.DefaultScheduleData
import com.example.data.ExamEntry
import com.example.data.RoutineEntry
import com.example.data.SyncSnapshot
import com.example.data.TeacherEntry
import com.example.data.UiState
import com.example.notifications.ClassReminderReceiver
import com.example.notifications.ReminderScheduleResult
import com.example.notifications.ReminderStatus
import com.example.ui.components.CompactCountdownLabel
import com.example.ui.components.CompactScheduleCardShell
import com.example.ui.components.CompactStatusLabel
import com.example.ui.components.CreditFooter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RgsiLogoBadge
import com.example.ui.components.RoutinePeriodCard
import com.example.ui.components.RoutineReviewNoticeBanner
import com.example.ui.components.SyncStatusBanner
import com.example.ui.components.TeacherViewBanner
import com.example.ui.components.WeekendGlassCard
import com.example.ui.components.frostedGlassSheen
import com.example.ui.components.glassPanelFinish
import com.example.ui.components.subtleGlassDepth
import com.example.ui.theme.FrostedCardShape
import com.example.ui.theme.GlassCyan
import com.example.ui.theme.GlassElectricBlue
import com.example.ui.theme.GlassElectricBlueSoft
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.StatusLiveFg
import com.example.ui.theme.StatusLiveFgDark
import com.example.ui.theme.frostedCardFill
import com.example.ui.theme.frostedGlassBorder
import com.example.ui.theme.frostedGlassBorderBrush
import com.example.ui.theme.subjectBadgeBg
import com.example.ui.theme.subjectBadgeFg
import com.example.util.AppStrings
import com.example.util.AppUpdateChecker
import com.example.util.AppUpdateInfo
import com.example.util.LocaleUtils
import java.util.Calendar

@Composable
fun HomeScreen(
    routineState: UiState<SyncSnapshot<RoutineEntry>>,
    examsState: UiState<SyncSnapshot<ExamEntry>>,
    nowMillis: Long,
    strings: AppStrings,
    notificationsEnabled: Boolean,
    reminderResult: ReminderScheduleResult?,
    onSetNotifications: (Boolean) -> Unit,
    onOpenExams: () -> Unit,
    onOpenRoutine: () -> Unit,
    availableUpdate: AppUpdateInfo? = null,
    onDismissUpdate: () -> Unit = {},
    onOpenUpdateSheet: () -> Unit = {},
    departmentHasAnyRoutine: Boolean = true,
    selectedTeacher: TeacherEntry? = null,
    onClearTeacherView: () -> Unit = {},
    selectedDepartmentName: String? = null,
    routineNeedsReview: Boolean = false
) {
    val accent = LocalAccentGradient.current
    val currentMinuteBucket = nowMillis / 60_000L
    val todayCal = remember(currentMinuteBucket) {
        Calendar.getInstance().apply { timeInMillis = nowMillis }
    }
    val todayDay = remember(todayCal) { ClassDay.fromCalendarDay(todayCal.get(Calendar.DAY_OF_WEEK)) }
    val todayDateText = remember(todayCal, strings.lang) { LocaleUtils.formatCalendarDate(todayCal, strings.lang) }
    val todayWeekdayText = remember(todayDay, strings.lang) { LocaleUtils.dayName(todayDay, strings.lang) }

    // Allows user to peek back at today's finished classes after 1:15 PM
    var showTodayFinishedOverride by remember(todayDateText) { mutableStateOf(false) }

    val loadedRoutine = (routineState as? UiState.Success)?.data?.items
    val scheduleResolution = remember(currentMinuteBucket, loadedRoutine) {
        loadedRoutine?.let { LocaleUtils.resolveHomeSchedule(nowMillis, it) }
    }
    val todayStatuses = remember(scheduleResolution, currentMinuteBucket) {
        if (scheduleResolution != null && scheduleResolution.isShowingToday) {
            scheduleResolution.todayEntries.associate { it.id to LocaleUtils.computeClassStatus(it, nowMillis) }
        } else emptyMap()
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("home_screen_list"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Hero Date, Logo & Institute Banner (always shows TODAY's current date)
        item(key = "hero", contentType = "hero") {
            val heroBg = if (accent.isDark) Color(0xFF0A193A) else accent.start
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .subtleGlassDepth(accent.isDark, accent.isLiteMode, cornerRadius = 18.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(heroBg)
            ) {
                val seasonPalette = if (!accent.isLiteMode && accent.activeSeason != com.example.ui.theme.AppSeason.NONE) {
                    com.example.ui.theme.seasonalPaletteFor(accent.activeSeason, accent.isDark)
                } else null
                if (!accent.isLiteMode) {
                    val heroColors = if (seasonPalette != null) {
                        listOf(seasonPalette.heroStart, seasonPalette.heroMid, seasonPalette.heroEnd)
                    } else {
                        val heroStart = if (accent.isDark) Color(0xE00A193E) else accent.start.copy(alpha = 0.86f)
                        val heroEnd = if (accent.isDark) Color(0x9A0D3B73) else accent.end.copy(alpha = 0.58f)
                        listOf(heroStart, heroEnd)
                    }
                    Image(
                        painter = painterResource(id = R.drawable.img_rgsi_hero_1796654017056),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .matchParentSize()
                            .drawWithCache {
                                val overlay = Brush.linearGradient(heroColors)
                                onDrawWithContent {
                                    drawContent()
                                    drawRect(brush = overlay)
                                }
                            }
                    )
                    if ((seasonPalette?.season == com.example.ui.theme.AppSeason.WINTER ||
                            seasonPalette?.season == com.example.ui.theme.AppSeason.RAMADAN) && !accent.reduceMotion
                    ) {
                        com.example.ui.components.SeasonalBackdropEffect(
                            season = seasonPalette.season,
                            isDark = true,
                            isLiteMode = accent.isLiteMode,
                            reduceMotion = accent.reduceMotion,
                            modifier = Modifier.matchParentSize(),
                            maxParticles = if (seasonPalette.season == com.example.ui.theme.AppSeason.RAMADAN) 10 else 12
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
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
                                text = if (!selectedDepartmentName.isNullOrBlank()) {
                                    "$selectedDepartmentName • ${strings.semesterLabel}"
                                } else {
                                    strings.semesterLabel
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(999.dp),
                            color = Color.White.copy(alpha = 0.16f)
                        ) {
                            Text(
                                text = "${strings.todayLabel}: $todayWeekdayText",
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        RgsiLogoBadge(
                            size = 52.dp,
                            contentDescription = strings.appTitle
                        )
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = todayDateText,
                                style = MaterialTheme.typography.headlineSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = strings.instituteName,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.92f)
                            )
                            Text(
                                text = strings.classStartInfo,
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White.copy(alpha = 0.78f)
                            )
                        }
                    }

                    if (seasonPalette != null) {
                        val seasonIcon = when (seasonPalette.season) {
                            com.example.ui.theme.AppSeason.WINTER -> Icons.Outlined.AcUnit
                            com.example.ui.theme.AppSeason.SPRING -> Icons.Outlined.LocalFlorist
                            com.example.ui.theme.AppSeason.SUMMER -> Icons.Outlined.WbSunny
                            com.example.ui.theme.AppSeason.MONSOON -> Icons.Outlined.WaterDrop
                            com.example.ui.theme.AppSeason.AUTUMN -> Icons.Outlined.Cloud
                            com.example.ui.theme.AppSeason.LATE_AUTUMN -> Icons.Outlined.WbTwilight
                            com.example.ui.theme.AppSeason.RAMADAN -> Icons.Outlined.NightsStay
                            com.example.ui.theme.AppSeason.NONE -> Icons.Outlined.AcUnit
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.White.copy(alpha = 0.14f))
                                .padding(horizontal = 10.dp, vertical = 5.dp)
                                .testTag("home_seasonal_greeting"),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(7.dp)
                        ) {
                            Icon(
                                imageVector = seasonIcon,
                                contentDescription = seasonPalette.badgeLabel(strings.lang),
                                tint = seasonPalette.warmHighlight,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = seasonPalette.greeting(strings.lang),
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.Medium,
                                color = seasonPalette.warmHighlight,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // New App Update Banner (when a newer GitHub Release APK is published)
        if (availableUpdate != null) {
            item(key = "app_update_banner") {
                val context = LocalContext.current
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("home_update_banner"),
                    shape = FrostedCardShape,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = if (accent.isLiteMode) 1f else 0.90f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    border = BorderStroke(1.1.dp, frostedGlassBorder(accent.isDark, accent.isLiteMode, MaterialTheme.colorScheme.primary))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .frostedGlassSheen(accent.isDark, accent.isLiteMode)
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primary),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.SystemUpdate,
                                    contentDescription = strings.updateBannerTitle,
                                    tint = MaterialTheme.colorScheme.onPrimary,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = strings.updateBannerTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                                Text(
                                    text = strings.updateBannerSubtitle(
                                        newVer = availableUpdate.versionName,
                                        currentVer = AppUpdateChecker.currentVersionName
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                                )
                            }
                            IconButton(
                                onClick = onDismissUpdate,
                                modifier = Modifier
                                    .size(36.dp)
                                    .testTag("home_update_dismiss_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.updateDismissDesc,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.End,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TextButton(
                                onClick = {
                                    AppUpdateChecker.openReleaseInBrowser(context, availableUpdate.releasePageUrl)
                                }
                            ) {
                                Text(
                                    text = strings.updateOpenPageBtn,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Spacer(Modifier.width(6.dp))
                            Button(
                                onClick = onOpenUpdateSheet,
                                shape = RoundedCornerShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.testTag("home_update_download_button")
                            ) {
                                Text(
                                    text = strings.updateDownloadBtn,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Teacher View filter indicator
        if (selectedTeacher != null) {
            item(key = "teacher_view_banner") {
                TeacherViewBanner(
                    teacherLabel = selectedTeacher.displayLabel,
                    strings = strings,
                    onClearTeacherView = onClearTeacherView
                )
            }
        }

        // Unverified initial copy notice ("Admin review needed") — never misrepresent as official routine
        if (routineNeedsReview && departmentHasAnyRoutine) {
            item(key = "routine_review_banner") {
                RoutineReviewNoticeBanner(
                    departmentName = selectedDepartmentName,
                    strings = strings
                )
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

        // Main Smart Routine Section (Today before 1:15 PM, Next Working Day after 1:15 PM / Weekend)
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
                val resolution = scheduleResolution ?: LocaleUtils.resolveHomeSchedule(nowMillis, routineState.data.items)

                if (!departmentHasAnyRoutine) {
                    // Strict per-department empty state — NEVER fall back to another department's routine
                    item(key = "dept_routine_empty") {
                        EmptyStateCard(
                            title = strings.deptRoutineEmptyTitle,
                            subtitle = strings.deptRoutineEmptyDesc,
                            icon = Icons.Outlined.EventBusy,
                            modifier = Modifier.testTag("home_dept_empty_card")
                        )
                    }
                } else if (resolution.targetDay == null || resolution.targetCal == null) {
                    // Honest empty state when selected teacher or week has no scheduled classes
                    item(key = "no_routine_anywhere") {
                        if (todayDay.isWeekend && selectedTeacher == null) {
                            WeekendGlassCard(
                                title = strings.weekendTitle,
                                dateLine = "$todayDateText ($todayWeekdayText)",
                                description = strings.weekendDesc,
                                modifier = Modifier.testTag("home_weekend_card")
                            )
                        } else {
                            val emptyTitle = if (selectedTeacher != null) strings.teacherNoClassesTitle else strings.noClassesLabel
                            val emptySubtitle = if (selectedTeacher != null) strings.teacherNoClassesDesc else strings.freePeriodDesc
                            EmptyStateCard(
                                title = emptyTitle,
                                subtitle = emptySubtitle,
                                icon = Icons.Outlined.EventBusy,
                                modifier = Modifier.testTag("home_weekend_card")
                            )
                        }
                    }
                } else if (resolution.isShowingToday) {
                    // Active class day before 1:15 PM
                    val todayEntries = resolution.todayEntries
                    val hasLiveToday = todayStatuses.values.any { it == ClassStatus.LIVE }
                    val nextClassId = if (!hasLiveToday) {
                        todayEntries.firstOrNull { !it.freePeriod && todayStatuses[it.id] == ClassStatus.UPCOMING }?.id
                    } else null

                    items(todayEntries, key = { it.id }, contentType = { "routine_card" }) { entry ->
                        RoutinePeriodCard(
                            entry = entry,
                            strings = strings,
                            status = todayStatuses[entry.id],
                            nowMillis = nowMillis,
                            isNextClass = entry.id == nextClassId
                        )
                    }
                } else {
                    // Rolled over after 1:15 PM (todayFinished) OR Fri/Sat weekend -> show next working day
                    val targetDay = resolution.targetDay
                    val targetCal = resolution.targetCal
                    val targetDateText = LocaleUtils.formatCalendarDate(targetCal, strings.lang)
                    val targetWeekdayText = LocaleUtils.dayName(targetDay, strings.lang)
                    val rolloverBadge = if (resolution.isTomorrow) {
                        strings.tomorrowLabel
                    } else {
                        strings.nextClassDayLabel
                    }

                    // Rollover explanation card keeping today's date distinct from routine's date
                    item(key = "rollover_notice", contentType = "rollover_notice") {
                        RolloverNoticeCard(
                            isWeekend = todayDay.isWeekend,
                            todayDateLine = "${strings.todayLabel}: $todayDateText ($todayWeekdayText)",
                            targetDateLine = "${strings.showingRoutineFor}: $targetDateText ($targetWeekdayText)",
                            badgeLabel = rolloverBadge,
                            canToggleTodayFinished = resolution.todayFinished && resolution.todayEntries.isNotEmpty(),
                            showingTodayFinished = showTodayFinishedOverride,
                            onToggleTodayFinished = { showTodayFinishedOverride = !showTodayFinishedOverride },
                            strings = strings
                        )
                    }

                    if (showTodayFinishedOverride && resolution.todayFinished) {
                        val todayEntries = resolution.todayEntries

                        items(todayEntries, key = { "today_${it.id}" }, contentType = { "routine_card" }) { entry ->
                            RoutinePeriodCard(
                                entry = entry,
                                strings = strings,
                                status = ClassStatus.FINISHED
                            )
                        }
                    } else {
                        val nextEntries = resolution.targetEntries
                        val firstNextClassId = nextEntries.firstOrNull { !it.freePeriod }?.id

                        items(nextEntries, key = { "next_${it.id}" }, contentType = { "routine_card" }) { entry ->
                            RoutinePeriodCard(
                                entry = entry,
                                strings = strings,
                                status = null,
                                isNextClass = entry.id == firstNextClassId
                            )
                        }
                    }
                }
            }
        }

        // Visible Home "Class-end notifications" Card (permission requested ONLY on button tap)
        item(key = "home_notifications") {
            HomeClassEndNotificationCard(
                notificationsEnabled = notificationsEnabled,
                reminderResult = reminderResult,
                strings = strings,
                onSetNotifications = onSetNotifications
            )
        }

        // Next Upcoming Exam Mini Card
        if (examsState is UiState.Success) {
            val upcomingExam = examsState.data.items.firstOrNull {
                !LocaleUtils.computeExamCountdown(it, nowMillis).isCompleted
            }
            if (upcomingExam != null) {
                item(key = "next_exam_preview") {
                    val cd = LocaleUtils.computeExamCountdown(upcomingExam, nowMillis)
                    val color = DefaultScheduleData.resolveSubjectColor(upcomingExam.subject, upcomingExam.subjectColorHex)
                    CompactScheduleCardShell(
                        accentColor = color,
                        isLive = cd.isLive,
                        onClick = onOpenExams,
                        modifier = Modifier.testTag("home_next_exam_card"),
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
                                contentDescription = strings.upcomingExamSpotlight,
                                tint = subjectBadgeFg(color, accent.isDark),
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(18.dp)
                            )
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Text(
                                    text = strings.upcomingExamSpotlight,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                                Text(
                                    text = upcomingExam.subject,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = "${LocaleUtils.formatIsoDate(upcomingExam.dateIso, strings.lang, includeDay = true)}  •  ${LocaleUtils.localizeDigits(upcomingExam.subjectCode, strings.lang)}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(
                                        if (accent.isDark) GlassElectricBlue.copy(alpha = 0.20f)
                                        else Color(0xFFDBEAFE)
                                    )
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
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
                                    color = if (accent.isDark) GlassElectricBlueSoft else Color(0xFF1D4ED8),
                                    maxLines = 1,
                                    softWrap = false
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
private fun RoutineSectionHeader(
    title: String,
    badgeLabel: String,
    dateLine: String,
    actionText: String,
    onAction: () -> Unit
) {
    val accent = LocalAccentGradient.current
    val blueAccent = if (accent.isDark) GlassElectricBlueSoft else GlassElectricBlue
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp)
            .subtleGlassDepth(accent.isDark, accent.isLiteMode, cornerRadius = 16.dp),
        shape = FrostedCardShape,
        color = frostedCardFill(accent.isDark, accent.isLiteMode, strong = false),
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(0.9.dp, frostedGlassBorderBrush(accent.isDark, accent.isLiteMode)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanelFinish(accent.isDark, accent.isLiteMode)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .background(blueAccent.copy(alpha = if (accent.isDark) 0.16f else 0.12f))
                            .padding(horizontal = 7.dp, vertical = 2.dp)
                    ) {
                        Text(
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (accent.isDark) blueAccent else Color(0xFF1D4ED8)
                        )
                    }
                }
                Text(
                    text = actionText,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                    color = if (accent.isDark) blueAccent else Color(0xFF1D4ED8),
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onAction() }
                        .padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CalendarToday,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = dateLine,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RolloverNoticeCard(
    isWeekend: Boolean,
    todayDateLine: String,
    targetDateLine: String,
    badgeLabel: String,
    canToggleTodayFinished: Boolean,
    showingTodayFinished: Boolean,
    onToggleTodayFinished: () -> Unit,
    strings: AppStrings
) {
    if (isWeekend) {
        WeekendGlassCard(
            title = strings.weekendTitle,
            description = strings.weekendShowingNextNotice,
            dateLine = todayDateLine,
            secondaryLine = targetDateLine,
            badgeLabel = badgeLabel,
            modifier = Modifier.testTag("home_rollover_notice_card")
        )
        return
    }
    val accent = LocalAccentGradient.current
    val blueAccent = if (accent.isDark) GlassElectricBlueSoft else GlassElectricBlue
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .subtleGlassDepth(accent.isDark, accent.isLiteMode, cornerRadius = 16.dp)
            .testTag("home_rollover_notice_card"),
        shape = FrostedCardShape,
        color = frostedCardFill(accent.isDark, accent.isLiteMode),
        border = BorderStroke(0.9.dp, frostedGlassBorderBrush(accent.isDark, accent.isLiteMode, accentHint = blueAccent)),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanelFinish(accent.isDark, accent.isLiteMode)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = null,
                    tint = blueAccent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = strings.allFinishedTitle,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f)
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(blueAccent.copy(alpha = if (accent.isDark) 0.18f else 0.12f))
                        .padding(horizontal = 7.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = badgeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = blueAccent
                    )
                }
            }
            Text(
                text = strings.afterLastClassNotice,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (accent.isDark) Color.White.copy(alpha = 0.05f)
                        else Color(0xFFF1F5F9)
                    )
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                Text(
                    text = todayDateLine,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = targetDateLine,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = blueAccent
                )
            }
            if (canToggleTodayFinished) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    TextButton(
                        onClick = onToggleTodayFinished,
                        modifier = Modifier.testTag("toggle_today_finished_button")
                    ) {
                        Text(
                            text = if (showingTodayFinished) strings.viewNextDayRoutine else strings.viewTodayFinished,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeClassEndNotificationCard(
    notificationsEnabled: Boolean,
    reminderResult: ReminderScheduleResult?,
    strings: AppStrings,
    onSetNotifications: (Boolean) -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var permissionDenied by remember { mutableStateOf(false) }
    var permissionGranted by remember {
        mutableStateOf(ClassReminderReceiver.hasNotificationPermission(context))
    }
    var systemNotifsEnabled by remember {
        mutableStateOf(ClassReminderReceiver.areSystemNotificationsEnabled(context))
    }

    androidx.compose.runtime.DisposableEffect(lifecycleOwner, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                permissionGranted = ClassReminderReceiver.hasNotificationPermission(context)
                systemNotifsEnabled = ClassReminderReceiver.areSystemNotificationsEnabled(context)
                if (permissionGranted && systemNotifsEnabled) {
                    permissionDenied = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        permissionGranted = granted
        systemNotifsEnabled = ClassReminderReceiver.areSystemNotificationsEnabled(context)
        if (granted) {
            permissionDenied = false
            onSetNotifications(true)
        } else {
            permissionDenied = true
            onSetNotifications(false)
        }
    }

    val openNotificationSettings: () -> Unit = {
        openAppNotificationSettings(context)
    }

    val accent = LocalAccentGradient.current
    val blueAccent = if (accent.isDark) GlassElectricBlueSoft else GlassElectricBlue
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .subtleGlassDepth(accent.isDark, accent.isLiteMode, cornerRadius = 16.dp)
            .testTag("home_notifications_card"),
        shape = FrostedCardShape,
        color = frostedCardFill(accent.isDark, accent.isLiteMode),
        border = BorderStroke(
            width = 0.9.dp,
            brush = frostedGlassBorderBrush(
                isDark = accent.isDark,
                isLiteMode = accent.isLiteMode,
                accentHint = if (notificationsEnabled) blueAccent else null
            )
        ),
        shadowElevation = 0.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .glassPanelFinish(accent.isDark, accent.isLiteMode)
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = if (notificationsEnabled) {
                        Icons.Outlined.NotificationsActive
                    } else {
                        Icons.Outlined.NotificationsOff
                    },
                    contentDescription = strings.notifCardTitle,
                    tint = if (notificationsEnabled) blueAccent else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = strings.notifCardTitle,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = if (notificationsEnabled) strings.notifEnabledStatus else strings.notifOffDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = if (notificationsEnabled) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        }
                    )
                }

                if (notificationsEnabled) {
                    OutlinedButton(
                        onClick = {
                            permissionDenied = false
                            onSetNotifications(false)
                        },
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("home_notifications_toggle_button")
                    ) {
                        Text(
                            text = strings.notifDisableBtn,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                } else {
                    Button(
                        onClick = {
                            val currentlyGranted = ClassReminderReceiver.hasNotificationPermission(context)
                            permissionGranted = currentlyGranted
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !currentlyGranted) {
                                permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            } else {
                                permissionDenied = false
                                onSetNotifications(true)
                            }
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("home_notifications_toggle_button")
                    ) {
                        Text(
                            text = strings.notifEnableBtn,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            val showDeniedBanner = permissionDenied ||
                (notificationsEnabled && (!permissionGranted || reminderResult?.status == ReminderStatus.PERMISSION_DENIED))
            val showSystemBlockedBanner = !showDeniedBanner &&
                notificationsEnabled &&
                (!systemNotifsEnabled || reminderResult?.status == ReminderStatus.SYSTEM_BLOCKED)

            if (showDeniedBanner) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("home_notifications_denied_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.notifDeniedMsg,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        TextButton(
                            onClick = openNotificationSettings,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("home_open_notif_settings_button")
                        ) {
                            Text(
                                text = strings.notifOpenSettingsBtn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else if (showSystemBlockedBanner) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f)),
                    modifier = Modifier.testTag("home_notifications_blocked_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = strings.notifSystemBlockedMsg,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.error
                        )
                        TextButton(
                            onClick = openNotificationSettings,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp),
                            modifier = Modifier.testTag("home_open_notif_settings_button")
                        ) {
                            Text(
                                text = strings.notifOpenSettingsBtn,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            } else if (notificationsEnabled && reminderResult != null) {
                val (statusMsg, isWarning) = when (reminderResult.status) {
                    ReminderStatus.WEEKEND_OR_NO_CLASSES -> strings.notifWeekendNoClassesMsg to false
                    ReminderStatus.NO_REMAINING_TODAY -> strings.notifNoRemainingToday to false
                    ReminderStatus.ALARM_UNSUPPORTED -> strings.notifAlarmUnsupportedMsg to true
                    ReminderStatus.SCHEDULE_FAILED -> strings.notifScheduleFailedMsg to true
                    ReminderStatus.ACTIVE -> strings.notifScheduledSummary(
                        count = reminderResult.scheduledCount,
                        nextSubject = reminderResult.nextSubject,
                        nextTime = reminderResult.nextTriggerTimeLabel
                    ) to false
                    ReminderStatus.PERMISSION_DENIED -> strings.notifDeniedMsg to true
                    ReminderStatus.SYSTEM_BLOCKED -> strings.notifSystemBlockedMsg to true
                    ReminderStatus.DISABLED -> strings.notifOffDesc to false
                }
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isWarning) {
                        MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.65f)
                    } else {
                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    },
                    modifier = Modifier.testTag("home_notifications_status_banner")
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = statusMsg,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isWarning) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onPrimaryContainer
                            }
                        )
                        if (reminderResult.status == ReminderStatus.ACTIVE && !reminderResult.exactBackgroundAlarmAvailable) {
                            Text(
                                text = strings.notifBgInexactHint,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                            )
                        }
                    }
                }
            }

            // Honest OS/background limitation note
            Row(
                verticalAlignment = Alignment.Top,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                    modifier = Modifier
                        .padding(top = 1.dp)
                        .size(14.dp)
                )
                Text(
                    text = strings.notifLimitationNote,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

internal fun openAppNotificationSettings(context: Context) {
    val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).apply {
            putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
        }
    } else {
        Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.fromParts("package", context.packageName, null)
        }
    }
    try {
        context.startActivity(intent)
    } catch (_: ActivityNotFoundException) {
        try {
            val fallback = Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
                data = Uri.fromParts("package", context.packageName, null)
            }
            context.startActivity(fallback)
        } catch (_: ActivityNotFoundException) {
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SpotlightClassCard(
    entry: RoutineEntry,
    isLive: Boolean,
    strings: AppStrings,
    nowMillis: Long? = null,
    headerOverride: String? = null
) {
    val accent = LocalAccentGradient.current
    val subjectColor = remember(entry.subject, entry.subjectColorHex) {
        DefaultScheduleData.resolveSubjectColor(entry.subject, entry.subjectColorHex)
    }
    val minuteBucket = nowMillis?.div(60_000L)
    val countdown = remember(entry.id, entry.startTime, entry.endTime, minuteBucket) {
        if (nowMillis != null && !entry.freePeriod) {
            LocaleUtils.computeClassCountdown(entry, nowMillis)
        } else null
    }
    val periodText = remember(entry.startPeriod, entry.endPeriod, strings.lang) {
        LocaleUtils.periodLabel(entry, strings.lang)
    }
    val roomText = remember(entry.room, strings.room, strings.lang) {
        val clean = entry.room.trim()
        if (clean.isNotEmpty() && clean != "—") {
            "${strings.room}: ${LocaleUtils.localizeDigits(clean, strings.lang)}"
        } else null
    }
    val teacherText = remember(entry.teacher, entry.teacherCode) {
        if (entry.teacher.isNotBlank()) {
            if (entry.teacherCode.isNotBlank()) "${entry.teacher} (${entry.teacherCode})" else entry.teacher
        } else null
    }

    CompactScheduleCardShell(
        accentColor = subjectColor,
        isLive = isLive,
        elevated = true,
        modifier = Modifier.testTag("home_spotlight_card"),
        horizontalPadding = 16.dp,
        verticalPadding = 13.dp,
        verticalSpacing = 6.dp
    ) {
        // Subtle header eyebrow + compact status
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                modifier = Modifier.weight(1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(7.dp)
                        .clip(CircleShape)
                        .background(subjectColor)
                )
                Text(
                    text = headerOverride ?: if (isLive) strings.currentClass else strings.nextClass,
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            CompactStatusLabel(
                status = if (isLive) ClassStatus.LIVE else ClassStatus.UPCOMING,
                strings = strings
            )
        }

        // 1. Subject name (clearest)
        Text(
            text = entry.subject,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        // 2. Time + inline countdown
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier.align(Alignment.CenterVertically),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Schedule,
                    contentDescription = null,
                    tint = if (isLive) {
                        if (accent.isDark) StatusLiveFgDark else StatusLiveFg
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = LocaleUtils.formatTimeRange(entry.startTime, entry.endTime, strings.lang),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
            if (countdown != null) {
                CompactCountdownLabel(
                    countdown = countdown,
                    subjectColor = subjectColor,
                    strings = strings,
                    modifier = Modifier.align(Alignment.CenterVertically)
                )
            }
        }

        // 3. Teacher
        if (teacherText != null) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = teacherText,
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        // 4. Room & period range — clean outline icons at the bottom
        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (roomText != null) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MeetingRoom,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(15.dp)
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
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Layers,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(15.dp)
                )
                Text(
                    text = periodText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
