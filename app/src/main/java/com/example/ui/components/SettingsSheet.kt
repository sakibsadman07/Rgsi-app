package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.filled.AdminPanelSettings
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.LocalFlorist
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.ContextCompat
import kotlin.math.roundToInt
import com.example.data.AppLanguage
import com.example.data.DefaultScheduleData
import com.example.data.DepartmentEntry
import com.example.data.PerformanceMode
import com.example.data.TeacherEntry
import com.example.data.ThemeMode
import com.example.data.UserPreferences
import com.example.notifications.ClassReminderReceiver
import com.example.notifications.ReminderScheduleResult
import com.example.notifications.ReminderStatus
import com.example.ui.screens.openAppNotificationSettings
import com.example.util.AppStrings
import com.example.util.AppUpdateChecker
import com.example.util.LocaleUtils
import com.example.util.UpdateCheckState

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun SettingsSheet(
    preferences: UserPreferences,
    strings: AppStrings,
    userEmail: String?,
    isAdmin: Boolean,
    onDismiss: () -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetThemeMode: (ThemeMode) -> Unit,
    onSetWinterThemeEnabled: (Boolean) -> Unit = {},
    onSetPerformanceMode: (PerformanceMode) -> Unit,
    onSetUiScale: (Float) -> Unit = {},
    onSelectSwatch: (Int) -> Unit,
    onApplyCustomColor: (String?) -> Unit,
    onSetNotifications: (Boolean) -> Unit,
    reminderResult: ReminderScheduleResult? = null,
    onOpenAdmin: () -> Unit,
    onSignOut: () -> Unit,
    onSignInSuccess: (() -> Unit)? = null,
    updateState: UpdateCheckState = UpdateCheckState.Idle,
    onCheckForUpdate: () -> Unit = {},
    onOpenUpdateSheet: () -> Unit = {},
    departments: List<DepartmentEntry> = DefaultScheduleData.defaultDepartments,
    teachersInDepartment: List<TeacherEntry> = emptyList(),
    onSelectDepartment: (String) -> Unit = {},
    onSelectTeacher: (TeacherEntry?) -> Unit = {}
) {
    val context = LocalContext.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var hexInput by remember(preferences.customColorHex) {
        mutableStateOf(preferences.customColorHex ?: "#0F766E")
    }
    var hexError by remember { mutableStateOf(false) }
    var isSigningIn by remember { mutableStateOf(false) }
    var authError by remember { mutableStateOf<String?>(null) }
    var notifPermissionDenied by remember { mutableStateOf(false) }
    var notifPermissionGranted by remember {
        mutableStateOf(ClassReminderReceiver.hasNotificationPermission(context))
    }
    var systemNotifsEnabled by remember {
        mutableStateOf(ClassReminderReceiver.areSystemNotificationsEnabled(context))
    }
    val scope = androidx.compose.runtime.rememberCoroutineScope()
    val credentialManager = remember(context) { androidx.credentials.CredentialManager.create(context) }

    androidx.compose.runtime.DisposableEffect(lifecycleOwner, context) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) {
                notifPermissionGranted = ClassReminderReceiver.hasNotificationPermission(context)
                systemNotifsEnabled = ClassReminderReceiver.areSystemNotificationsEnabled(context)
                if (notifPermissionGranted && systemNotifsEnabled) {
                    notifPermissionDenied = false
                }
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val notificationLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        notifPermissionGranted = granted
        systemNotifsEnabled = ClassReminderReceiver.areSystemNotificationsEnabled(context)
        notifPermissionDenied = !granted
        onSetNotifications(granted)
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Text(
                text = strings.settingsTitle,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            // Teacher View (Optional — institute-wide searchable picker)
            var showTeacherPicker by remember { mutableStateOf(false) }
            val currentTeacher = remember(
                teachersInDepartment,
                preferences.selectedTeacherId,
                preferences.selectedTeacherName,
                preferences.selectedTeacherAbbr
            ) {
                TeacherEntry.findSaved(
                    teachers = teachersInDepartment,
                    savedId = preferences.selectedTeacherId,
                    savedName = preferences.selectedTeacherName,
                    savedAbbr = preferences.selectedTeacherAbbr
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.teacherViewLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { showTeacherPicker = true },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_choose_teacher_button")
                    ) {
                        Text(
                            text = currentTeacher?.displayLabel ?: strings.chooseTeacherBtn,
                            maxLines = 1
                        )
                    }
                    if (currentTeacher != null && !preferences.selectedDepartmentId.isNullOrBlank()) {
                        TextButton(
                            onClick = { onSelectTeacher(null) },
                            modifier = Modifier.testTag("settings_teacher_none")
                        ) {
                            Text(strings.clearSelection)
                        }
                    }
                }
            }

            if (showTeacherPicker) {
                TeacherPickerDialog(
                    teachers = teachersInDepartment,
                    selectedTeacherId = preferences.selectedTeacherId,
                    selectedTeacherName = preferences.selectedTeacherName,
                    selectedTeacherAbbr = preferences.selectedTeacherAbbr,
                    strings = strings,
                    onSelect = { picked ->
                        onSelectTeacher(picked)
                        onDismiss()
                    },
                    onClear = if (!preferences.selectedDepartmentId.isNullOrBlank()) {
                        { onSelectTeacher(null) }
                    } else null,
                    onDismiss = { showTeacherPicker = false }
                )
            }

            // Department selector (tapping switches to Student view for that department)
            val activeDepartments = remember(departments) {
                departments
                    .filter { it.active }
                    .sortedWith(compareBy<DepartmentEntry> { it.displayOrder }.thenBy { it.nameEn.lowercase() })
            }
            val currentDeptId = preferences.selectedDepartmentId
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = strings.departmentLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    activeDepartments.forEach { dept ->
                        FilterChip(
                            selected = currentTeacher == null && currentDeptId == dept.id,
                            onClick = { onSelectDepartment(dept.id) },
                            label = {
                                Text(dept.displayLabel(includeBengali = strings.lang == AppLanguage.BN))
                            },
                            colors = chipColors,
                            modifier = Modifier.testTag("settings_dept_${dept.id}")
                        )
                    }
                }
            }

            HorizontalDivider()

            // Language
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    strings.languageLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = preferences.language == AppLanguage.EN,
                        onClick = { onSetLanguage(AppLanguage.EN) },
                        label = { Text("English") },
                        colors = chipColors,
                        modifier = Modifier.testTag("settings_lang_en")
                    )
                    FilterChip(
                        selected = preferences.language == AppLanguage.BN,
                        onClick = { onSetLanguage(AppLanguage.BN) },
                        label = { Text("বাংলা") },
                        colors = chipColors,
                        modifier = Modifier.testTag("settings_lang_bn")
                    )
                }
            }

            // Theme Mode
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    strings.themeLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = preferences.themeMode == ThemeMode.SYSTEM,
                        onClick = { onSetThemeMode(ThemeMode.SYSTEM) },
                        label = { Text(strings.themeSystem) },
                        colors = chipColors,
                        modifier = Modifier.testTag("settings_theme_system")
                    )
                    FilterChip(
                        selected = preferences.themeMode == ThemeMode.LIGHT,
                        onClick = { onSetThemeMode(ThemeMode.LIGHT) },
                        label = { Text(strings.themeLight) },
                        colors = chipColors,
                        modifier = Modifier.testTag("settings_theme_light")
                    )
                    FilterChip(
                        selected = preferences.themeMode == ThemeMode.DARK,
                        onClick = { onSetThemeMode(ThemeMode.DARK) },
                        label = { Text(strings.themeDark) },
                        colors = chipColors,
                        modifier = Modifier.testTag("settings_theme_dark")
                    )
                }
            }

            // Optional Automatic Rajshahi Seasonal Theme
            val settingsAccent = com.example.ui.theme.LocalAccentGradient.current
            val activeSeasonPalette = if (preferences.winterThemeEnabled && !settingsAccent.isLiteMode) {
                com.example.ui.theme.seasonalPaletteFor(
                    com.example.ui.theme.resolveEffectiveSeason(
                        timeMillis = System.currentTimeMillis(),
                        seasonalEnabled = true,
                        isLiteMode = false,
                        ramadanConfig = preferences.ramadanConfig
                    ),
                    settingsAccent.isDark
                )
            } else null
            val seasonIcon = when (activeSeasonPalette?.season) {
                com.example.ui.theme.AppSeason.WINTER -> Icons.Outlined.AcUnit
                com.example.ui.theme.AppSeason.SPRING -> Icons.Outlined.LocalFlorist
                com.example.ui.theme.AppSeason.SUMMER -> Icons.Outlined.WbSunny
                com.example.ui.theme.AppSeason.MONSOON -> Icons.Outlined.WaterDrop
                com.example.ui.theme.AppSeason.AUTUMN -> Icons.Outlined.Cloud
                com.example.ui.theme.AppSeason.LATE_AUTUMN -> Icons.Outlined.WbTwilight
                com.example.ui.theme.AppSeason.RAMADAN -> Icons.Outlined.NightsStay
                else -> Icons.Outlined.AcUnit
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f))
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = seasonIcon,
                    contentDescription = strings.winterThemeLabel,
                    tint = activeSeasonPalette?.primary ?: MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(22.dp)
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    val activeBadge = activeSeasonPalette?.badgeLabel(strings.lang)?.takeIf { it.isNotBlank() }
                    Text(
                        text = if (activeBadge != null) "${strings.winterThemeLabel} • $activeBadge" else strings.winterThemeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.winterThemeHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Switch(
                    checked = preferences.winterThemeEnabled,
                    onCheckedChange = onSetWinterThemeEnabled,
                    modifier = Modifier.testTag("settings_winter_theme_switch")
                )
            }

            // Global Display & Text Size
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                val scalePercent = (preferences.uiScale * 100f).roundToInt()
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.displaySizeLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = MaterialTheme.colorScheme.primaryContainer
                        ) {
                            Text(
                                text = "${LocaleUtils.num(scalePercent, strings.lang)}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        if (scalePercent != 100) {
                            TextButton(
                                onClick = { onSetUiScale(1.0f) },
                                modifier = Modifier.testTag("settings_size_reset")
                            ) {
                                Text(strings.sizeReset, style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = "A",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Slider(
                        value = preferences.uiScale.coerceIn(0.80f, 1.25f),
                        onValueChange = { raw ->
                            val snapped = (raw * 20f).roundToInt() / 20f
                            onSetUiScale(snapped.coerceIn(0.80f, 1.25f))
                        },
                        valueRange = 0.80f..1.25f,
                        steps = 8,
                        modifier = Modifier
                            .weight(1f)
                            .testTag("settings_ui_scale_slider")
                    )
                    Text(
                        text = "A",
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    val presets = listOf(
                        Triple(0.85f, strings.sizeSmall, "small"),
                        Triple(1.00f, strings.sizeNormal, "normal"),
                        Triple(1.15f, strings.sizeLarge, "large"),
                        Triple(1.25f, strings.sizeXLarge, "xlarge")
                    )
                    presets.forEach { (value, label, tag) ->
                        val isSelected = kotlin.math.abs(preferences.uiScale - value) < 0.025f
                        FilterChip(
                            selected = isSelected,
                            onClick = { onSetUiScale(value) },
                            label = { Text(label) },
                            colors = chipColors,
                            modifier = Modifier.testTag("settings_size_$tag")
                        )
                    }
                }
                Text(
                    text = strings.displaySizeHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // Performance Mode
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    strings.performanceLabel,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = preferences.performanceMode == PerformanceMode.AUTO,
                        onClick = { onSetPerformanceMode(PerformanceMode.AUTO) },
                        label = { Text(strings.perfAuto) },
                        colors = chipColors
                    )
                    FilterChip(
                        selected = preferences.performanceMode == PerformanceMode.LITE,
                        onClick = { onSetPerformanceMode(PerformanceMode.LITE) },
                        label = { Text(strings.perfLite) },
                        colors = chipColors,
                        modifier = Modifier.testTag("settings_perf_lite")
                    )
                    FilterChip(
                        selected = preferences.performanceMode == PerformanceMode.FULL,
                        onClick = { onSetPerformanceMode(PerformanceMode.FULL) },
                        label = { Text(strings.perfFull) },
                        colors = chipColors
                    )
                }
                Text(
                    text = strings.perfHint,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            // 8 Preset Gradient Swatches
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(strings.accentSwatches, style = MaterialTheme.typography.labelLarge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    DefaultScheduleData.presetSwatches.forEachIndexed { idx, swatch ->
                        val selected = preferences.customColorHex == null && preferences.swatchIndex == idx
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .background(
                                    Brush.linearGradient(listOf(swatch.primaryColor, swatch.secondaryColor))
                                )
                                .then(
                                    if (selected) {
                                        Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                                    } else Modifier
                                )
                                .clickable { onSelectSwatch(idx) }
                                .testTag("theme_swatch_$idx"),
                            contentAlignment = Alignment.Center
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Filled.Check,
                                    contentDescription = swatch.nameEn,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Custom Hex Color Picker
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = hexInput,
                    onValueChange = {
                        hexInput = it.take(7)
                        hexError = false
                    },
                    label = { Text(strings.customColorLabel) },
                    isError = hexError,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val normalized = if (hexInput.startsWith("#")) hexInput else "#$hexInput"
                        if (LocaleUtils.isValidHexColor(normalized)) {
                            hexError = false
                            onApplyCustomColor(normalized.uppercase())
                        } else {
                            hexError = true
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.height(50.dp)
                ) {
                    Text(strings.apply)
                }
            }

            HorizontalDivider()

            // Notifications Toggle + Status
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(strings.remindersLabel, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                        Text(
                            text = strings.remindersDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Switch(
                        checked = preferences.notificationsEnabled,
                        onCheckedChange = { wantEnable ->
                            if (!wantEnable) {
                                notifPermissionDenied = false
                                onSetNotifications(false)
                            } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                val granted = ClassReminderReceiver.hasNotificationPermission(context)
                                notifPermissionGranted = granted
                                if (granted) {
                                    notifPermissionDenied = false
                                    onSetNotifications(true)
                                } else {
                                    notificationLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                                }
                            } else {
                                notifPermissionDenied = false
                                onSetNotifications(true)
                            }
                        },
                        modifier = Modifier.testTag("settings_notifications_switch")
                    )
                }

                val showDenied = notifPermissionDenied ||
                    (preferences.notificationsEnabled && (!notifPermissionGranted || reminderResult?.status == ReminderStatus.PERMISSION_DENIED))
                val showBlocked = !showDenied &&
                    preferences.notificationsEnabled &&
                    (!systemNotifsEnabled || reminderResult?.status == ReminderStatus.SYSTEM_BLOCKED)

                if (showDenied || showBlocked) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.10f),
                        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = if (showDenied) strings.notifDeniedMsg else strings.notifSystemBlockedMsg,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                            TextButton(
                                onClick = { openAppNotificationSettings(context) },
                                modifier = Modifier.testTag("settings_open_notif_settings_button")
                            ) {
                                Text(
                                    text = strings.notifOpenSettingsBtn,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                } else if (preferences.notificationsEnabled && reminderResult != null) {
                    val statusText = when (reminderResult.status) {
                        ReminderStatus.WEEKEND_OR_NO_CLASSES -> strings.notifWeekendNoClassesMsg
                        ReminderStatus.NO_REMAINING_TODAY -> strings.notifNoRemainingToday
                        ReminderStatus.ALARM_UNSUPPORTED -> strings.notifAlarmUnsupportedMsg
                        ReminderStatus.SCHEDULE_FAILED -> strings.notifScheduleFailedMsg
                        ReminderStatus.ACTIVE -> strings.notifScheduledSummary(
                            count = reminderResult.scheduledCount,
                            nextSubject = reminderResult.nextSubject,
                            nextTime = reminderResult.nextTriggerTimeLabel
                        )
                        ReminderStatus.PERMISSION_DENIED -> strings.notifDeniedMsg
                        ReminderStatus.SYSTEM_BLOCKED -> strings.notifSystemBlockedMsg
                        ReminderStatus.DISABLED -> strings.notifOffDesc
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                    ) {
                        Text(
                            text = statusText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp)
                        )
                    }
                }
            }

            HorizontalDivider()

            // Account section — Admin button strictly hidden for non-admin viewers!
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(strings.accountLabel, style = MaterialTheme.typography.labelLarge)
                    if (userEmail == null) {
                        Text(
                            text = strings.roleStudent,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (!authError.isNullOrBlank()) {
                            Text(
                                text = authError!!,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        Button(
                            onClick = {
                                authError = null
                                isSigningIn = true
                                com.example.auth.onGoogleSignInClicked(
                                    context = context,
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onAuthSuccess = {
                                        isSigningIn = false
                                        onSignInSuccess?.invoke()
                                    },
                                    onAuthError = { msg ->
                                        isSigningIn = false
                                        authError = msg
                                    },
                                    onAuthCancelled = {
                                        isSigningIn = false
                                    }
                                )
                            },
                            enabled = !isSigningIn,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("settings_google_sign_in_button")
                        ) {
                            if (isSigningIn) {
                                androidx.compose.material3.CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = MaterialTheme.colorScheme.onPrimary
                                )
                            } else {
                                Text(strings.signInWithGoogle)
                            }
                        }
                    } else {
                        Text(userEmail, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.Medium)
                        Text(
                            text = if (isAdmin) strings.roleAdmin else strings.roleStudent,
                            style = MaterialTheme.typography.labelMedium,
                            color = if (isAdmin) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (isAdmin) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenAdmin()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("open_admin_panel_button")
                            ) {
                                Icon(Icons.Filled.AdminPanelSettings, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(strings.openAdminPanel)
                            }
                        }

                        OutlinedButton(
                            onClick = {
                                onDismiss()
                                onSignOut()
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("sign_out_button")
                        ) {
                            Icon(Icons.AutoMirrored.Outlined.Logout, contentDescription = null, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(strings.signOut)
                        }
                    }
                }
            }

            // App Version & Manual Update Check
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text(
                        text = strings.updateSectionLabel,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.currentVersionText(AppUpdateChecker.currentVersionName),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    when (updateState) {
                        is UpdateCheckState.Checking -> {
                            Text(
                                text = strings.updateChecking,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        is UpdateCheckState.UpToDate -> {
                            Text(
                                text = strings.updateUpToDate,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        is UpdateCheckState.Available -> {
                            Text(
                                text = strings.updateBannerSubtitle(
                                    newVer = updateState.info.versionName,
                                    currentVer = AppUpdateChecker.currentVersionName
                                ),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        is UpdateCheckState.Failed -> {
                            Text(
                                text = strings.updateCheckFailed,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                        UpdateCheckState.Idle -> Unit
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = onCheckForUpdate,
                            enabled = updateState !is UpdateCheckState.Checking,
                            modifier = Modifier
                                .weight(1f)
                                .testTag("settings_check_update_button")
                        ) {
                            Text(
                                text = if (updateState is UpdateCheckState.Checking) {
                                    strings.updateChecking
                                } else {
                                    strings.updateCheckBtn
                                },
                                style = MaterialTheme.typography.labelMedium
                            )
                        }
                        if (updateState is UpdateCheckState.Available) {
                            Button(
                                onClick = {
                                    onDismiss()
                                    onOpenUpdateSheet()
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("settings_download_update_button")
                            ) {
                                Text(
                                    text = strings.updateDownloadBtn,
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }
            }

            CreditFooter(strings = strings, extraBottomPadding = 0.dp)
            Spacer(Modifier.height(16.dp))
        }
    }
}
