package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Campaign
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.ViewWeek
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SystemUpdate
import androidx.compose.material.icons.outlined.ViewWeek
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.auth.performSignOut
import com.example.data.AppLanguage
import com.example.data.AppTab
import com.example.data.DefaultScheduleData
import com.example.data.PreferencesRepository
import com.example.data.RgsiRepository
import com.example.data.SyncSnapshot
import com.example.data.TeacherEntry
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.notifications.ClassReminderScheduler
import com.example.notifications.ReminderScheduleResult
import com.example.ui.components.AppUpdateBottomSheet
import com.example.ui.components.FloatingGlassBottomBar
import com.example.ui.components.FloatingGlassNavItem
import com.example.ui.components.FloatingGlassTopBar
import com.example.ui.components.RgsiLogoBadge
import com.example.ui.components.RgsiPatternBackground
import com.example.ui.components.SettingsSheet
import com.example.ui.components.tabTransitionSpec
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ExamsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NoticesScreen
import com.example.ui.screens.RoutineScreen
import com.example.ui.screens.SetupScreen
import com.example.ui.screens.TeacherScheduleScreen
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.RgsiAppTheme
import com.example.util.AppStrings
import com.example.util.AppUpdateChecker
import com.example.util.AppUpdateInfo
import com.example.util.DownloadResult
import com.example.util.UpdateCheckState
import com.example.util.UpdateDownloadState
import com.example.viewmodel.RgsiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            AppRoot()
        }
    }
}

@Composable
private fun AppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val prefsRepo = remember(context) { PreferencesRepository(context.applicationContext) }
    val loadedPreferences by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = null)
    val preferences = loadedPreferences ?: UserPreferences()

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var updateState by remember { mutableStateOf<UpdateCheckState>(UpdateCheckState.Idle) }
    var downloadState by remember { mutableStateOf<UpdateDownloadState>(UpdateDownloadState.Idle) }
    var downloadJob by remember { mutableStateOf<Job?>(null) }
    var pendingAutoInstall by remember { mutableStateOf(false) }
    var dismissedUpdateBuild by remember { mutableStateOf<Int?>(null) }
    var dismissedDialogBuild by remember { mutableStateOf<Int?>(null) }
    val rootLifecycleOwner = LocalLifecycleOwner.current

    fun syncCachedApk(info: AppUpdateInfo) {
        if (downloadState is UpdateDownloadState.Downloading) return
        val cached = AppUpdateChecker.cachedApkFor(context, info)
        downloadState = if (cached != null) {
            UpdateDownloadState.ReadyToInstall(cached)
        } else {
            UpdateDownloadState.Idle
        }
    }

    // Check once immediately on cold app launch, then gently on foreground resume if >= 10 min elapsed
    LaunchedEffect(rootLifecycleOwner) {
        var isColdStart = true
        rootLifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            val now = System.currentTimeMillis()
            if (isColdStart || prefsRepo.shouldAutoCheckUpdate(now)) {
                isColdStart = false
                val result = AppUpdateChecker.checkForUpdate()
                if (result !is UpdateCheckState.Failed) {
                    prefsRepo.recordUpdateCheck(System.currentTimeMillis())
                }
                if (result is UpdateCheckState.Available) {
                    updateState = result
                    syncCachedApk(result.info)
                }
            }
        }
    }

    // If the user returned from system "Install unknown apps" settings after tapping Install,
    // immediately continue installing right from the same update bottom sheet.
    DisposableEffect(rootLifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                val current = downloadState
                if (current is UpdateDownloadState.NeedsInstallPermission &&
                    AppUpdateChecker.canInstallPackages(context)
                ) {
                    downloadState = UpdateDownloadState.ReadyToInstall(current.apkFile)
                    if (pendingAutoInstall) {
                        pendingAutoInstall = false
                        val ok = AppUpdateChecker.launchApkInstaller(context, current.apkFile)
                        if (!ok) {
                            downloadState = UpdateDownloadState.Error(isInstallError = true)
                        }
                    }
                }
            }
        }
        rootLifecycleOwner.lifecycle.addObserver(observer)
        onDispose { rootLifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val checkForUpdateNow: () -> Unit = {
        scope.launch {
            updateState = UpdateCheckState.Checking
            val result = AppUpdateChecker.checkForUpdate()
            if (result !is UpdateCheckState.Failed) {
                prefsRepo.recordUpdateCheck(System.currentTimeMillis())
            }
            updateState = result
            if (result is UpdateCheckState.Available) {
                syncCachedApk(result.info)
                dismissedUpdateBuild = null
                dismissedDialogBuild = null
            }
        }
    }

    val openUpdateSheet: () -> Unit = {
        val avail = (updateState as? UpdateCheckState.Available)?.info
        if (avail != null) {
            syncCachedApk(avail)
            dismissedDialogBuild = null
        }
    }

    val startApkDownload: (AppUpdateInfo) -> Unit = { info ->
        downloadJob?.cancel()
        downloadState = UpdateDownloadState.Downloading()
        downloadJob = scope.launch {
            try {
                downloadState = when (
                    val result = AppUpdateChecker.downloadApk(
                        context = context.applicationContext,
                        info = info
                    ) { bytes, total ->
                        downloadState = UpdateDownloadState.Downloading(
                            bytesDownloaded = bytes,
                            totalBytes = total
                        )
                    }
                ) {
                    is DownloadResult.Success -> UpdateDownloadState.ReadyToInstall(result.apkFile)
                    is DownloadResult.Failure -> UpdateDownloadState.Error(
                        isInstallError = false,
                        detail = result.reason
                    )
                }
            } catch (_: CancellationException) {
                downloadState = UpdateDownloadState.Idle
            }
        }
    }

    val cancelApkDownload: () -> Unit = {
        downloadJob?.cancel()
        downloadJob = null
        downloadState = UpdateDownloadState.Idle
    }

    val installDownloadedApk: () -> Unit = {
        val current = downloadState
        val apkFile = when (current) {
            is UpdateDownloadState.ReadyToInstall -> current.apkFile
            is UpdateDownloadState.NeedsInstallPermission -> current.apkFile
            else -> null
        }
        if (apkFile != null) {
            if (!AppUpdateChecker.canInstallPackages(context)) {
                pendingAutoInstall = true
                downloadState = UpdateDownloadState.NeedsInstallPermission(apkFile)
            } else {
                val launched = AppUpdateChecker.launchApkInstaller(context, apkFile)
                if (!launched) {
                    downloadState = UpdateDownloadState.Error(isInstallError = true)
                }
            }
        }
    }

    val visibleBannerUpdate: AppUpdateInfo? = (updateState as? UpdateCheckState.Available)?.info?.takeIf {
        it.buildNumber != dismissedUpdateBuild
    }
    val visibleDialogUpdate: AppUpdateInfo? = (updateState as? UpdateCheckState.Available)?.info?.takeIf {
        it.buildNumber != dismissedDialogBuild
    }
    val rootStrings = remember(preferences.language) { AppStrings(preferences.language) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    RgsiAppTheme(preferences = preferences) {
        if (loadedPreferences == null) {
            // Brief blank themed surface while DataStore loads so SetupScreen never flickers on reopen
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.background)
            )
            return@RgsiAppTheme
        }

        val user = currentUser
        if (user == null) {
            GuestAppShell(
                preferences = preferences,
                prefsRepo = prefsRepo,
                availableUpdate = visibleBannerUpdate,
                updateState = updateState,
                onDismissUpdate = { dismissedUpdateBuild = visibleBannerUpdate?.buildNumber },
                onCheckForUpdate = checkForUpdateNow,
                onOpenUpdateSheet = openUpdateSheet,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        } else {
            val uid = user.uid
            key(uid) {
                AuthenticatedAppShell(
                    uid = uid,
                    userEmail = user.email,
                    initialPreferences = preferences,
                    prefsRepo = prefsRepo,
                    availableUpdate = visibleBannerUpdate,
                    updateState = updateState,
                    onDismissUpdate = { dismissedUpdateBuild = visibleBannerUpdate?.buildNumber },
                    onCheckForUpdate = checkForUpdateNow,
                    onOpenUpdateSheet = openUpdateSheet,
                    onSignedOut = { currentUser = null }
                )
            }
        }

        // Modern rounded bottom-sheet updater with inline download progress & direct Install
        if (visibleDialogUpdate != null) {
            AppUpdateBottomSheet(
                info = visibleDialogUpdate,
                downloadState = downloadState,
                strings = rootStrings,
                onDismiss = {
                    pendingAutoInstall = false
                    dismissedDialogBuild = visibleDialogUpdate.buildNumber
                },
                onStartDownload = { startApkDownload(visibleDialogUpdate) },
                onCancelDownload = cancelApkDownload,
                onInstallClick = installDownloadedApk,
                onOpenInstallSettings = {
                    pendingAutoInstall = true
                    AppUpdateChecker.openInstallPermissionSettings(context)
                },
                onOpenReleasesFallback = {
                    AppUpdateChecker.openReleaseInBrowser(context, visibleDialogUpdate.releasePageUrl)
                }
            )
        }
    }
}

/**
 * Instant read-only student experience using bundled 1st Semester 2026 schedule data.
 * Makes ZERO Firestore calls until the user signs in with Google.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun GuestAppShell(
    preferences: UserPreferences,
    prefsRepo: PreferencesRepository,
    availableUpdate: AppUpdateInfo?,
    updateState: UpdateCheckState,
    onDismissUpdate: () -> Unit,
    onCheckForUpdate: () -> Unit,
    onOpenUpdateSheet: () -> Unit,
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = remember(preferences.language) { AppStrings(preferences.language) }

    val storageError by prefsRepo.storageError.collectAsStateWithLifecycle()
    val allTeachers = DefaultScheduleData.defaultTeachers
    val selectedTeacher = remember(
        preferences.setupCompleted,
        preferences.selectedTeacherId,
        preferences.selectedTeacherName,
        preferences.selectedTeacherAbbr
    ) {
        TeacherEntry.findSaved(
            teachers = allTeachers,
            savedId = preferences.selectedTeacherId,
            savedName = preferences.selectedTeacherName,
            savedAbbr = preferences.selectedTeacherAbbr
        ) ?: if (
            preferences.setupCompleted &&
            (!preferences.selectedTeacherId.isNullOrBlank() || !preferences.selectedTeacherName.isNullOrBlank())
        ) {
            TeacherEntry(
                id = preferences.selectedTeacherId.orEmpty(),
                name = preferences.selectedTeacherName.orEmpty(),
                abbreviation = preferences.selectedTeacherAbbr.orEmpty(),
                active = true
            )
        } else null
    }

    // First-time setup screen until the user completes setup with EITHER a Teacher OR a Department
    if (!preferences.setupCompleted || (selectedTeacher == null && preferences.selectedDepartmentId.isNullOrBlank())) {
        SetupScreen(
            departments = DefaultScheduleData.defaultDepartments,
            teachers = allTeachers,
            strings = strings,
            onToggleLanguage = {
                scope.launch {
                    val next = if (preferences.language == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
                    prefsRepo.setLanguage(next)
                }
            },
            onComplete = { deptId, teacher ->
                scope.launch { prefsRepo.completeSetup(deptId, teacher) }
            },
            initialSelectedDepartmentId = preferences.selectedDepartmentId,
            initialSelectedTeacherId = preferences.selectedTeacherId,
            initialSelectedTeacherName = preferences.selectedTeacherName,
            initialSelectedTeacherAbbr = preferences.selectedTeacherAbbr,
            storageError = storageError,
            onClearStorageError = { prefsRepo.clearStorageError() },
            onTeacherDraftChanged = { teacher ->
                scope.launch { prefsRepo.saveSetupTeacherDraft(teacher) }
            },
            onDepartmentDraftChanged = { deptId ->
                scope.launch { prefsRepo.saveSetupDepartmentDraft(deptId) }
            }
        )
        return
    }

    val isTeacherMode = selectedTeacher != null
    val selectedDeptId = preferences.selectedDepartmentId ?: DefaultScheduleData.DEFAULT_DEPARTMENT_ID
    val selectedDept = remember(preferences.selectedDepartmentId) {
        preferences.selectedDepartmentId?.let { id ->
            DefaultScheduleData.defaultDepartments.firstOrNull { it.id == id }
        }
    }
    val deptRoutineAll = remember(selectedDeptId) {
        DefaultScheduleData.bundledRoutineForDepartment(selectedDeptId)
    }
    val departmentHasAnyRoutine = deptRoutineAll.isNotEmpty()
    val filteredRoutine = remember(deptRoutineAll, selectedTeacher) {
        if (selectedTeacher != null) {
            DefaultScheduleData.allBundledRoutineEntries.filter { it.matchesTeacher(selectedTeacher) }
        } else {
            deptRoutineAll
        }
    }
    val allRoutineState = remember {
        UiState.Success(
            SyncSnapshot(
                items = DefaultScheduleData.allBundledRoutineEntries,
                isFromCache = false,
                isFromCloud = false
            )
        )
    }

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var showSettings by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var nowMinuteMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var isForeground by remember { mutableStateOf(true) }
    var resumeVersion by remember { mutableStateOf(0) }
    var lastReminderResult by remember { mutableStateOf<ReminderScheduleResult?>(null) }
    val guestSnackbarHostState = remember { SnackbarHostState() }
    val reduceMotion = LocalAccentGradient.current.reduceMotion

    LaunchedEffect(storageError) {
        val err = storageError ?: return@LaunchedEffect
        guestSnackbarHostState.showSnackbar("${strings.storageErrorTitle}: $err")
        prefsRepo.clearStorageError()
    }

    // Recalculate timers from current local device time on resume; pause foreground timer on stop
    DisposableEffect(lifecycleOwner) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> {
                    isForeground = true
                    nowMinuteMillis = System.currentTimeMillis()
                    resumeVersion++
                }
                Lifecycle.Event.ON_STOP -> {
                    isForeground = false
                    ClassReminderScheduler.pauseForegroundTimer()
                }
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Single shared lifecycle-aware minute clock for live UI countdowns (automatically pauses when backgrounded)
    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (true) {
                val now = System.currentTimeMillis()
                nowMinuteMillis = now
                val msIntoMinute = now % 60_000L
                kotlinx.coroutines.delay((60_000L - msIntoMinute).coerceIn(1_000L, 60_000L))
            }
        }
    }

    val currentDateIso = remember(nowMinuteMillis / 60_000L) {
        ClassReminderScheduler.currentLocalDateIso(nowMinuteMillis)
    }
    val deptNameById = remember {
        DefaultScheduleData.defaultDepartments.associate { it.id to it.nameEn.trim() }
    }

    LaunchedEffect(
        preferences.notificationsEnabled,
        preferences.language,
        filteredRoutine,
        isTeacherMode,
        currentDateIso,
        resumeVersion,
        isForeground
    ) {
        if (preferences.notificationsEnabled) {
            lastReminderResult = ClassReminderScheduler.syncSchedule(
                context = context.applicationContext,
                routine = filteredRoutine,
                language = preferences.language,
                prefsRepo = prefsRepo,
                enabled = true,
                isForeground = isForeground,
                isTeacherMode = isTeacherMode,
                departmentNameById = deptNameById
            )
        } else {
            ClassReminderScheduler.cancelAll(context.applicationContext, prefsRepo)
            lastReminderResult = null
        }
    }

    val routineState = remember(filteredRoutine) {
        UiState.Success(
            SyncSnapshot(
                items = filteredRoutine,
                isFromCache = false,
                isFromCloud = false
            )
        )
    }
    val examsState = remember(selectedDeptId) {
        UiState.Success(
            SyncSnapshot(
                items = DefaultScheduleData.bundledExamsForDepartment(selectedDeptId),
                isFromCache = false,
                isFromCloud = false
            )
        )
    }
    val noticesState = remember(selectedDeptId) {
        UiState.Success(
            SyncSnapshot(
                items = DefaultScheduleData.bundledNoticesForDepartment(selectedDeptId),
                isFromCache = false,
                isFromCloud = false
            )
        )
    }

    val navItems = remember(strings) {
        listOf(
            NavDestination(AppTab.HOME, strings.tabHome, Icons.Outlined.Home, Icons.Outlined.Home),
            NavDestination(AppTab.ROUTINE, strings.tabRoutine, Icons.Outlined.ViewWeek, Icons.Outlined.ViewWeek),
            NavDestination(AppTab.CALENDAR, strings.tabCalendar, Icons.Outlined.CalendarMonth, Icons.Outlined.CalendarMonth),
            NavDestination(AppTab.EXAMS, strings.tabExams, Icons.Outlined.School, Icons.Outlined.School),
            NavDestination(AppTab.NOTICES, strings.tabNotices, Icons.Outlined.Campaign, Icons.Outlined.Campaign)
        )
    }

    RgsiPatternBackground(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                snackbarHost = { SnackbarHost(guestSnackbarHostState) },
                topBar = {
                    FloatingGlassTopBar(
                        title = if (isTeacherMode) strings.teacherScheduleTitle else strings.appTitle,
                        subtitle = if (isTeacherMode) {
                            selectedTeacher!!.displayLabel
                        } else {
                            selectedDept?.nameEn?.let { "$it • ${strings.semesterLabel}" } ?: strings.semesterLabel
                        },
                        logoContentDescription = strings.appTitle,
                        languageToggleLabel = if (preferences.language == AppLanguage.EN) "বাং" else "EN",
                        settingsContentDescription = strings.settingsTitle,
                        onToggleLanguage = {
                            scope.launch {
                                val next = if (preferences.language == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
                                prefsRepo.setLanguage(next)
                            }
                        },
                        onOpenSettings = { showSettings = true }
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                    ) {
                    if (useRail && !isTeacherMode) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = if (com.example.ui.theme.LocalAccentGradient.current.isDark) MaterialTheme.colorScheme.surface.copy(alpha = 0.90f) else MaterialTheme.colorScheme.surface
                        ) {
                            navItems.forEach { dest ->
                                val selected = currentTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = dest.tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) }
                                )
                            }
                        }
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                    ) {
                        if (isTeacherMode) {
                            TeacherScheduleScreen(
                                selectedTeacher = selectedTeacher!!,
                                allTeachers = allTeachers,
                                departments = DefaultScheduleData.defaultDepartments,
                                allRoutineState = allRoutineState,
                                savedDepartmentId = preferences.selectedDepartmentId,
                                nowMillis = nowMinuteMillis,
                                strings = strings,
                                onChangeTeacher = { newTeacher ->
                                    scope.launch { prefsRepo.setSelectedTeacher(newTeacher) }
                                },
                                onSwitchToStudentView = { deptId ->
                                    scope.launch { prefsRepo.setSelectedDepartment(deptId, clearTeacher = true) }
                                }
                            )
                        } else {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = { tabTransitionSpec(reduceMotion) },
                                label = "guest_tab_transition"
                            ) { tab ->
                                when (tab) {
                                    AppTab.HOME -> HomeScreen(
                                        routineState = routineState,
                                        examsState = examsState,
                                        nowMillis = nowMinuteMillis,
                                        strings = strings,
                                        notificationsEnabled = preferences.notificationsEnabled,
                                        reminderResult = lastReminderResult,
                                        onSetNotifications = { enabled ->
                                            scope.launch { prefsRepo.setNotificationsEnabled(enabled) }
                                        },
                                        onOpenExams = { currentTab = AppTab.EXAMS },
                                        onOpenRoutine = { currentTab = AppTab.ROUTINE },
                                        availableUpdate = availableUpdate,
                                        onDismissUpdate = onDismissUpdate,
                                        onOpenUpdateSheet = onOpenUpdateSheet,
                                        departmentHasAnyRoutine = departmentHasAnyRoutine,
                                        selectedTeacher = null,
                                        onClearTeacherView = { scope.launch { prefsRepo.setSelectedTeacher(null) } },
                                        selectedDepartmentName = selectedDept?.nameEn,
                                        routineNeedsReview = selectedDept?.effectiveRoutineReviewed == false,
                                        teachers = allTeachers
                                    )
                                    AppTab.ROUTINE -> RoutineScreen(
                                        routineState = routineState,
                                        nowMillis = nowMinuteMillis,
                                        strings = strings,
                                        departmentHasAnyRoutine = departmentHasAnyRoutine,
                                        selectedTeacher = null,
                                        onClearTeacherView = { scope.launch { prefsRepo.setSelectedTeacher(null) } },
                                        selectedDepartmentName = selectedDept?.nameEn,
                                        routineNeedsReview = selectedDept?.effectiveRoutineReviewed == false,
                                        teachers = allTeachers
                                    )
                                    AppTab.CALENDAR -> CalendarScreen(
                                        routineState = routineState,
                                        examsState = examsState,
                                        nowMillis = nowMinuteMillis,
                                        strings = strings,
                                        departmentHasAnyRoutine = departmentHasAnyRoutine,
                                        selectedTeacher = null,
                                        onClearTeacherView = { scope.launch { prefsRepo.setSelectedTeacher(null) } },
                                        selectedDepartmentName = selectedDept?.nameEn,
                                        routineNeedsReview = selectedDept?.effectiveRoutineReviewed == false,
                                        teachers = allTeachers
                                    )
                                    AppTab.EXAMS -> ExamsScreen(
                                        examsState = examsState,
                                        nowMillis = nowMinuteMillis,
                                        performanceMode = preferences.performanceMode,
                                        strings = strings
                                    )
                                    AppTab.NOTICES, AppTab.ADMIN -> NoticesScreen(
                                        noticesState = noticesState,
                                        strings = strings
                                    )
                                }
                            }
                        }
                    }
                }
                }
                if (!useRail && !isTeacherMode) {
                    val glassNavItems = remember(navItems, currentTab) {
                        navItems.map { dest ->
                            FloatingGlassNavItem(
                                route = dest.tab.route,
                                label = dest.label,
                                selectedIcon = dest.selectedIcon,
                                unselectedIcon = dest.unselectedIcon,
                                selected = currentTab == dest.tab,
                                onClick = { currentTab = dest.tab }
                            )
                        }
                    }
                    FloatingGlassBottomBar(
                        items = glassNavItems,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            preferences = preferences,
            strings = strings,
            userEmail = null,
            isAdmin = false,
            onDismiss = { showSettings = false },
            onSetLanguage = { lang -> scope.launch { prefsRepo.setLanguage(lang) } },
            onSetThemeMode = { mode -> scope.launch { prefsRepo.setThemeMode(mode) } },
            onSetWinterThemeEnabled = { enabled -> scope.launch { prefsRepo.setWinterThemeEnabled(enabled) } },
            onSetPerformanceMode = { mode -> scope.launch { prefsRepo.setPerformanceMode(mode) } },
            onSetUiScale = { scale -> scope.launch { prefsRepo.setUiScale(scale) } },
            onSelectSwatch = { idx -> scope.launch { prefsRepo.setSwatchIndex(idx) } },
            onApplyCustomColor = { hex -> scope.launch { prefsRepo.setCustomColorHex(hex) } },
            onSetNotifications = { enabled -> scope.launch { prefsRepo.setNotificationsEnabled(enabled) } },
            reminderResult = lastReminderResult,
            onOpenAdmin = {},
            onSignOut = {},
            onSignInSuccess = {
                showSettings = false
                onAuthSuccess()
            },
            updateState = updateState,
            onCheckForUpdate = onCheckForUpdate,
            onOpenUpdateSheet = onOpenUpdateSheet,
            departments = DefaultScheduleData.defaultDepartments,
            teachersInDepartment = allTeachers,
            onSelectDepartment = { newDeptId ->
                scope.launch {
                    prefsRepo.setSelectedDepartment(newDeptId, clearTeacher = true)
                }
            },
            onSelectTeacher = { teacher -> scope.launch { prefsRepo.setSelectedTeacher(teacher) } }
        )
    }
}

private data class NavDestination(
    val tab: AppTab,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AuthenticatedAppShell(
    uid: String,
    userEmail: String?,
    initialPreferences: UserPreferences,
    prefsRepo: PreferencesRepository,
    availableUpdate: AppUpdateInfo?,
    updateState: UpdateCheckState,
    onDismissUpdate: () -> Unit,
    onCheckForUpdate: () -> Unit,
    onOpenUpdateSheet: () -> Unit,
    onSignedOut: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val vm: RgsiViewModel = viewModel(
        key = uid,
        factory = viewModelFactory {
            initializer {
                RgsiViewModel(
                    appContext = context.applicationContext,
                    repository = RgsiRepository(context.applicationContext),
                    prefsRepo = prefsRepo
                )
            }
        }
    )

    val preferences = initialPreferences
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val nowMillis by vm.nowMillis.collectAsStateWithLifecycle()
    val departmentsState by vm.departmentsState.collectAsStateWithLifecycle()
    val teachersState by vm.teachersState.collectAsStateWithLifecycle()
    val rawRoutineState by vm.rawRoutineState.collectAsStateWithLifecycle()
    val rawExamsState by vm.rawExamsState.collectAsStateWithLifecycle()
    val rawNoticesState by vm.rawNoticesState.collectAsStateWithLifecycle()
    val routineState by vm.routineState.collectAsStateWithLifecycle()
    val departmentHasAnyRoutine by vm.departmentHasAnyRoutine.collectAsStateWithLifecycle()
    val examsState by vm.examsState.collectAsStateWithLifecycle()
    val noticesState by vm.noticesState.collectAsStateWithLifecycle()
    val isMutating by vm.isMutating.collectAsStateWithLifecycle()
    val feedback by vm.feedback.collectAsStateWithLifecycle()
    val lastReminderResult by vm.lastReminderResult.collectAsStateWithLifecycle()

    val allDepartments = remember(departmentsState) {
        (departmentsState as? UiState.Success)?.data?.items?.takeIf { it.isNotEmpty() }
            ?: DefaultScheduleData.defaultDepartments
    }
    val allTeachers = remember(teachersState) {
        (teachersState as? UiState.Success)?.data?.items.orEmpty()
    }

    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = remember(preferences.language) { AppStrings(preferences.language) }

    val storageError by vm.storageError.collectAsStateWithLifecycle()
    val selectedTeacher = remember(
        allTeachers,
        preferences.setupCompleted,
        preferences.selectedTeacherId,
        preferences.selectedTeacherName,
        preferences.selectedTeacherAbbr
    ) {
        TeacherEntry.findSaved(
            teachers = allTeachers,
            savedId = preferences.selectedTeacherId,
            savedName = preferences.selectedTeacherName,
            savedAbbr = preferences.selectedTeacherAbbr
        ) ?: if (
            preferences.setupCompleted &&
            (!preferences.selectedTeacherId.isNullOrBlank() || !preferences.selectedTeacherName.isNullOrBlank())
        ) {
            TeacherEntry(
                id = preferences.selectedTeacherId.orEmpty(),
                name = preferences.selectedTeacherName.orEmpty(),
                abbreviation = preferences.selectedTeacherAbbr.orEmpty(),
                active = true
            )
        } else null
    }

    // First-time setup screen backed by live cloud departments & teachers (shows newly added admin entries!)
    if (!preferences.setupCompleted || (selectedTeacher == null && preferences.selectedDepartmentId.isNullOrBlank())) {
        SetupScreen(
            departments = allDepartments,
            teachers = allTeachers,
            strings = strings,
            onToggleLanguage = { vm.toggleLanguage() },
            onComplete = { deptId, teacher -> vm.completeSetup(deptId, teacher) },
            initialSelectedDepartmentId = preferences.selectedDepartmentId,
            initialSelectedTeacherId = preferences.selectedTeacherId,
            initialSelectedTeacherName = preferences.selectedTeacherName,
            initialSelectedTeacherAbbr = preferences.selectedTeacherAbbr,
            storageError = storageError,
            onClearStorageError = { vm.clearStorageError() },
            onTeacherDraftChanged = { teacher -> vm.saveSetupTeacherDraft(teacher) },
            onDepartmentDraftChanged = { deptId -> vm.saveSetupDepartmentDraft(deptId) }
        )
        return
    }

    val isTeacherMode = selectedTeacher != null
    val selectedDeptId = preferences.selectedDepartmentId ?: DefaultScheduleData.DEFAULT_DEPARTMENT_ID
    val selectedDept = remember(allDepartments, preferences.selectedDepartmentId) {
        preferences.selectedDepartmentId?.let { id -> allDepartments.firstOrNull { it.id == id } }
    }

    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var showSettings by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }
    val reduceMotion = LocalAccentGradient.current.reduceMotion

    // Pause background clock ticks and resync immediately from current device time on return
    DisposableEffect(lifecycleOwner, vm) {
        val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_START -> vm.setForegroundActive(true)
                Lifecycle.Event.ON_STOP -> vm.setForegroundActive(false)
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    // Redirect out of Admin tab if admin status revokes
    LaunchedEffect(isAdmin, currentTab) {
        if (!isAdmin && currentTab == AppTab.ADMIN) {
            currentTab = AppTab.HOME
        }
    }

    // Schedule today's one-shot class-end notifications when enabled, language, or routine changes
    LaunchedEffect(preferences.notificationsEnabled, preferences.language, routineState, allDepartments) {
        val loaded = (routineState as? UiState.Success)?.data?.items ?: return@LaunchedEffect
        vm.syncRemindersIfEnabled(
            routine = loaded,
            enabled = preferences.notificationsEnabled,
            language = preferences.language
        )
    }

    LaunchedEffect(feedback) {
        val msg = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg.text)
        vm.clearFeedback()
    }

    LaunchedEffect(storageError) {
        val err = storageError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar("${strings.storageErrorTitle}: $err")
        vm.clearStorageError()
    }

    val navItems = remember(strings) {
        listOf(
            NavDestination(AppTab.HOME, strings.tabHome, Icons.Outlined.Home, Icons.Outlined.Home),
            NavDestination(AppTab.ROUTINE, strings.tabRoutine, Icons.Outlined.ViewWeek, Icons.Outlined.ViewWeek),
            NavDestination(AppTab.CALENDAR, strings.tabCalendar, Icons.Outlined.CalendarMonth, Icons.Outlined.CalendarMonth),
            NavDestination(AppTab.EXAMS, strings.tabExams, Icons.Outlined.School, Icons.Outlined.School),
            NavDestination(AppTab.NOTICES, strings.tabNotices, Icons.Outlined.Campaign, Icons.Outlined.Campaign)
        )
    }

    RgsiPatternBackground(modifier = Modifier.fillMaxSize()) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 680.dp

            Scaffold(
                modifier = Modifier.fillMaxSize(),
                containerColor = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.onBackground,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    FloatingGlassTopBar(
                        title = when {
                            currentTab == AppTab.ADMIN -> strings.adminTitle
                            isTeacherMode -> strings.teacherScheduleTitle
                            else -> strings.appTitle
                        },
                        subtitle = when {
                            currentTab == AppTab.ADMIN -> strings.semesterLabel
                            isTeacherMode -> selectedTeacher!!.displayLabel
                            else -> selectedDept?.nameEn?.let { "$it • ${strings.semesterLabel}" } ?: strings.semesterLabel
                        },
                        logoContentDescription = strings.appTitle,
                        languageToggleLabel = if (preferences.language == AppLanguage.EN) "বাং" else "EN",
                        settingsContentDescription = strings.settingsTitle,
                        onToggleLanguage = { vm.toggleLanguage() },
                        onOpenSettings = { showSettings = true },
                        showBackButton = currentTab == AppTab.ADMIN,
                        onBackClick = { currentTab = AppTab.HOME }
                    )
                }
            ) { innerPadding ->
                Box(modifier = Modifier.fillMaxSize()) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(top = innerPadding.calculateTopPadding())
                    ) {
                    if (useRail && currentTab != AppTab.ADMIN && !isTeacherMode) {
                        NavigationRail(
                            modifier = Modifier.fillMaxHeight(),
                            containerColor = if (com.example.ui.theme.LocalAccentGradient.current.isDark) MaterialTheme.colorScheme.surface.copy(alpha = 0.90f) else MaterialTheme.colorScheme.surface
                        ) {
                            navItems.forEach { dest ->
                                val selected = currentTab == dest.tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { currentTab = dest.tab },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                            contentDescription = dest.label
                                        )
                                    },
                                    label = { Text(dest.label) }
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight(),
                        contentAlignment = Alignment.TopCenter
                    ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 720.dp)
                    ) {
                        if (isTeacherMode && currentTab != AppTab.ADMIN) {
                            TeacherScheduleScreen(
                                selectedTeacher = selectedTeacher!!,
                                allTeachers = allTeachers,
                                departments = allDepartments,
                                allRoutineState = rawRoutineState,
                                savedDepartmentId = preferences.selectedDepartmentId,
                                nowMillis = nowMillis,
                                strings = strings,
                                onChangeTeacher = { newTeacher -> vm.selectTeacher(newTeacher) },
                                onSwitchToStudentView = { deptId -> vm.selectDepartment(deptId, clearTeacher = true) }
                            )
                        } else {
                            AnimatedContent(
                                targetState = currentTab,
                                transitionSpec = { tabTransitionSpec(reduceMotion) },
                                label = "auth_tab_transition"
                            ) { tab ->
                                when (tab) {
                                    AppTab.HOME -> HomeScreen(
                                        routineState = routineState,
                                        examsState = examsState,
                                        nowMillis = nowMillis,
                                        strings = strings,
                                        notificationsEnabled = preferences.notificationsEnabled,
                                        reminderResult = lastReminderResult,
                                        onSetNotifications = { vm.setNotificationsEnabled(it) },
                                        onOpenExams = { currentTab = AppTab.EXAMS },
                                        onOpenRoutine = { currentTab = AppTab.ROUTINE },
                                        availableUpdate = availableUpdate,
                                        onDismissUpdate = onDismissUpdate,
                                        onOpenUpdateSheet = onOpenUpdateSheet,
                                        departmentHasAnyRoutine = departmentHasAnyRoutine,
                                        selectedTeacher = null,
                                        onClearTeacherView = { vm.selectTeacher(null) },
                                        selectedDepartmentName = selectedDept?.nameEn,
                                        routineNeedsReview = selectedDept?.effectiveRoutineReviewed == false,
                                        teachers = allTeachers
                                    )

                                    AppTab.ROUTINE -> RoutineScreen(
                                        routineState = routineState,
                                        nowMillis = nowMillis,
                                        strings = strings,
                                        departmentHasAnyRoutine = departmentHasAnyRoutine,
                                        selectedTeacher = null,
                                        onClearTeacherView = { vm.selectTeacher(null) },
                                        selectedDepartmentName = selectedDept?.nameEn,
                                        routineNeedsReview = selectedDept?.effectiveRoutineReviewed == false,
                                        teachers = allTeachers
                                    )

                                    AppTab.CALENDAR -> CalendarScreen(
                                        routineState = routineState,
                                        examsState = examsState,
                                        nowMillis = nowMillis,
                                        strings = strings,
                                        departmentHasAnyRoutine = departmentHasAnyRoutine,
                                        selectedTeacher = null,
                                        onClearTeacherView = { vm.selectTeacher(null) },
                                        selectedDepartmentName = selectedDept?.nameEn,
                                        routineNeedsReview = selectedDept?.effectiveRoutineReviewed == false,
                                        teachers = allTeachers
                                    )

                                    AppTab.EXAMS -> ExamsScreen(
                                        examsState = examsState,
                                        nowMillis = nowMillis,
                                        performanceMode = preferences.performanceMode,
                                        strings = strings
                                    )

                                    AppTab.NOTICES -> NoticesScreen(
                                        noticesState = noticesState,
                                        strings = strings
                                    )

                                    AppTab.ADMIN -> if (isAdmin) {
                                        AdminScreen(
                                            departmentsState = departmentsState,
                                            teachersState = teachersState,
                                            routineState = rawRoutineState,
                                            examsState = rawExamsState,
                                            noticesState = rawNoticesState,
                                            initialDepartmentId = selectedDeptId,
                                            isMutating = isMutating,
                                            strings = strings,
                                            onBack = { currentTab = AppTab.HOME },
                                            onSeedDefaults = { vm.seedDefault2026Data() },
                                            onSaveDepartment = { d, isCloud, done -> vm.saveDepartment(d, isCloud, done) },
                                            onToggleDepartmentActive = { id, active -> vm.toggleDepartmentActive(id, active) },
                                            onSetDepartmentRoutineReviewed = { d, reviewed, isCloud ->
                                                vm.setDepartmentRoutineReviewed(d, reviewed, isCloud)
                                            },
                                            onUpdateDepartmentOrder = { id, order -> vm.updateDepartmentOrder(id, order) },
                                            onDeleteDepartment = { id -> vm.deleteDepartment(id) },
                                            onSaveTeacher = { t, isCloud, done -> vm.saveTeacher(t, isCloud, done) },
                                            onDeleteTeacher = { id -> vm.deleteTeacher(id) },
                                            onSaveRoutine = { e, isCloud, done -> vm.saveRoutine(e, isCloud, done) },
                                            onDeleteRoutine = { id -> vm.deleteRoutine(id) },
                                            onSaveSharedLpgRoutine = { e, existing, slotKey, done ->
                                                vm.saveSharedLpgRoutine(e, existing, slotKey, done)
                                            },
                                            onDeleteSharedLpgRoutine = { ids -> vm.deleteSharedLpgRoutine(ids) },
                                            onSetLpgDepartmentsRoutineReviewed = { depts, reviewed, cloudIds ->
                                                vm.setLpgDepartmentsRoutineReviewed(depts, reviewed, cloudIds)
                                            },
                                            onSaveExam = { e, isCloud, done -> vm.saveExam(e, isCloud, done) },
                                            onDeleteExam = { id -> vm.deleteExam(id) },
                                            onSaveNotice = { e, isCloud, done -> vm.saveNotice(e, isCloud, done) },
                                            onToggleNoticePin = { id, pin -> vm.toggleNoticePin(id, pin) },
                                            onDeleteNotice = { id -> vm.deleteNotice(id) },
                                            ramadanConfig = preferences.ramadanConfig,
                                            onSaveRamadanConfig = { vm.setRamadanConfig(it) }
                                        )
                                    } else {
                                        HomeScreen(
                                            routineState = routineState,
                                            examsState = examsState,
                                            nowMillis = nowMillis,
                                            strings = strings,
                                            notificationsEnabled = preferences.notificationsEnabled,
                                            reminderResult = lastReminderResult,
                                            onSetNotifications = { vm.setNotificationsEnabled(it) },
                                            onOpenExams = { currentTab = AppTab.EXAMS },
                                            onOpenRoutine = { currentTab = AppTab.ROUTINE },
                                            departmentHasAnyRoutine = departmentHasAnyRoutine,
                                            selectedTeacher = null,
                                            onClearTeacherView = { vm.selectTeacher(null) },
                                            selectedDepartmentName = selectedDept?.nameEn
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                }
                if (!useRail && currentTab != AppTab.ADMIN && !isTeacherMode) {
                    val glassNavItems = remember(navItems, currentTab) {
                        navItems.map { dest ->
                            FloatingGlassNavItem(
                                route = dest.tab.route,
                                label = dest.label,
                                selectedIcon = dest.selectedIcon,
                                unselectedIcon = dest.unselectedIcon,
                                selected = currentTab == dest.tab,
                                onClick = { currentTab = dest.tab }
                            )
                        }
                    }
                    FloatingGlassBottomBar(
                        items = glassNavItems,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    )
                }
                }
            }
        }
    }

    if (showSettings) {
        SettingsSheet(
            preferences = preferences,
            strings = strings,
            userEmail = userEmail,
            isAdmin = isAdmin,
            onDismiss = { showSettings = false },
            onSetLanguage = { vm.setLanguage(it) },
            onSetThemeMode = { vm.setThemeMode(it) },
            onSetWinterThemeEnabled = { vm.setWinterThemeEnabled(it) },
            onSetPerformanceMode = { vm.setPerformanceMode(it) },
            onSetUiScale = { vm.setUiScale(it) },
            onSelectSwatch = { vm.setSwatchIndex(it) },
            onApplyCustomColor = { vm.setCustomColorHex(it) },
            onSetNotifications = { vm.setNotificationsEnabled(it) },
            reminderResult = lastReminderResult,
            onOpenAdmin = { if (isAdmin) currentTab = AppTab.ADMIN },
            onSignOut = {
                performSignOut(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = onSignedOut
                )
            },
            updateState = updateState,
            onCheckForUpdate = onCheckForUpdate,
            onOpenUpdateSheet = onOpenUpdateSheet,
            departments = allDepartments,
            teachersInDepartment = allTeachers,
            onSelectDepartment = { vm.selectDepartment(it, clearTeacher = true) },
            onSelectTeacher = { vm.selectTeacher(it) }
        )
    }
}
