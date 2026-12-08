package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import com.example.data.PreferencesRepository
import com.example.data.RgsiRepository
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.notifications.ReminderScheduleResult
import com.example.ui.components.RgsiLogoBadge
import com.example.ui.components.RgsiPatternBackground
import com.example.ui.components.SettingsSheet
import com.example.ui.screens.AdminScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CalendarScreen
import com.example.ui.screens.ExamsScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.NoticesScreen
import com.example.ui.screens.RoutineScreen
import com.example.ui.theme.RgsiAppTheme
import com.example.util.AppStrings
import com.example.util.AppUpdateChecker
import com.example.util.AppUpdateInfo
import com.example.util.UpdateCheckState
import com.example.viewmodel.RgsiViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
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
    val preferences by prefsRepo.preferencesFlow.collectAsStateWithLifecycle(initialValue = UserPreferences())

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
    var updateState by remember { mutableStateOf<UpdateCheckState>(UpdateCheckState.Idle) }
    var dismissedUpdateBuild by remember { mutableStateOf<Int?>(null) }
    var dismissedDialogBuild by remember { mutableStateOf<Int?>(null) }
    val rootLifecycleOwner = LocalLifecycleOwner.current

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
                }
            }
        }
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
                dismissedUpdateBuild = null
                dismissedDialogBuild = null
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
        val user = currentUser
        if (user == null) {
            GuestAppShell(
                preferences = preferences,
                prefsRepo = prefsRepo,
                availableUpdate = visibleBannerUpdate,
                updateState = updateState,
                onDismissUpdate = { dismissedUpdateBuild = visibleBannerUpdate?.buildNumber },
                onCheckForUpdate = checkForUpdateNow,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser }
            )
        } else {
            val uid = user.uid
            key(uid) {
                AuthenticatedAppShell(
                    uid = uid,
                    userEmail = user.email,
                    prefsRepo = prefsRepo,
                    availableUpdate = visibleBannerUpdate,
                    updateState = updateState,
                    onDismissUpdate = { dismissedUpdateBuild = visibleBannerUpdate?.buildNumber },
                    onCheckForUpdate = checkForUpdateNow,
                    onSignedOut = { currentUser = null }
                )
            }
        }

        // Front-page automatic pop-up when a newer release APK is available
        if (visibleDialogUpdate != null) {
            AlertDialog(
                onDismissRequest = { dismissedDialogBuild = visibleDialogUpdate.buildNumber },
                icon = {
                    Icon(
                        imageVector = Icons.Outlined.SystemUpdate,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(28.dp)
                    )
                },
                title = {
                    Text(
                        text = rootStrings.updateBannerTitle,
                        fontWeight = FontWeight.Bold
                    )
                },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = rootStrings.updateBannerSubtitle(
                                newVer = visibleDialogUpdate.versionName,
                                currentVer = AppUpdateChecker.currentVersionName
                            ),
                            style = MaterialTheme.typography.bodyMedium
                        )
                        if (visibleDialogUpdate.notes.isNotBlank()) {
                            Text(
                                text = visibleDialogUpdate.notes,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        onClick = {
                            dismissedDialogBuild = visibleDialogUpdate.buildNumber
                            AppUpdateChecker.openReleaseInBrowser(context, visibleDialogUpdate.downloadUrl)
                        },
                        modifier = Modifier.testTag("update_dialog_download_btn")
                    ) {
                        Text(rootStrings.updateDownloadBtn)
                    }
                },
                dismissButton = {
                    TextButton(
                        onClick = { dismissedDialogBuild = visibleDialogUpdate.buildNumber },
                        modifier = Modifier.testTag("update_dialog_later_btn")
                    ) {
                        Text(rootStrings.updateLaterBtn)
                    }
                },
                containerColor = MaterialTheme.colorScheme.surface,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurface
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
    onAuthSuccess: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val strings = remember(preferences.language) { AppStrings(preferences.language) }
    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var showSettings by remember { mutableStateOf(false) }
    val lifecycleOwner = LocalLifecycleOwner.current
    var nowMinuteMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var examTickMillis by remember { mutableStateOf(System.currentTimeMillis()) }
    var lastReminderResult by remember { mutableStateOf<ReminderScheduleResult?>(null) }

    // Single shared lifecycle-aware minute clock (automatically pauses when app is backgrounded)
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

    // 1-second timer runs ONLY while viewing Exams tab in foreground (never in Lite mode)
    LaunchedEffect(lifecycleOwner, currentTab, preferences.performanceMode) {
        if (currentTab == AppTab.EXAMS && preferences.performanceMode != com.example.data.PerformanceMode.LITE) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    examTickMillis = System.currentTimeMillis()
                    kotlinx.coroutines.delay(1_000L)
                }
            }
        } else {
            examTickMillis = nowMinuteMillis
        }
    }

    LaunchedEffect(nowMinuteMillis / 60_000L, preferences.notificationsEnabled, preferences.language) {
        if (preferences.notificationsEnabled) {
            com.example.notifications.ClassReminderScheduler.notifyIfClassJustEndedInForeground(
                context = context.applicationContext,
                routine = com.example.data.DefaultScheduleData.routineEntries,
                language = preferences.language,
                prefsRepo = prefsRepo,
                nowMillis = nowMinuteMillis
            )
        }
    }

    LaunchedEffect(preferences.notificationsEnabled, preferences.language) {
        if (preferences.notificationsEnabled) {
            lastReminderResult = com.example.notifications.ClassReminderScheduler.scheduleTodayReminders(
                context = context.applicationContext,
                routine = com.example.data.DefaultScheduleData.routineEntries,
                language = preferences.language,
                prefsRepo = prefsRepo
            )
        } else {
            lastReminderResult = null
        }
    }

    val routineState = remember {
        UiState.Success(
            com.example.data.SyncSnapshot(
                items = com.example.data.DefaultScheduleData.routineEntries,
                isFromCache = false,
                isFromCloud = false
            )
        )
    }
    val examsState = remember {
        UiState.Success(
            com.example.data.SyncSnapshot(
                items = com.example.data.DefaultScheduleData.examEntries,
                isFromCache = false,
                isFromCloud = false
            )
        )
    }
    val noticesState = remember {
        UiState.Success(
            com.example.data.SyncSnapshot(
                items = com.example.data.DefaultScheduleData.initialNotices,
                isFromCache = false,
                isFromCloud = false
            )
        )
    }

    val navItems = remember(strings) {
        listOf(
            NavDestination(AppTab.HOME, strings.tabHome, Icons.Filled.Home, Icons.Outlined.Home),
            NavDestination(AppTab.ROUTINE, strings.tabRoutine, Icons.Filled.ViewWeek, Icons.Outlined.ViewWeek),
            NavDestination(AppTab.CALENDAR, strings.tabCalendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
            NavDestination(AppTab.EXAMS, strings.tabExams, Icons.Filled.School, Icons.Outlined.School),
            NavDestination(AppTab.NOTICES, strings.tabNotices, Icons.Filled.Campaign, Icons.Outlined.Campaign)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RgsiLogoBadge(
                                size = 30.dp,
                                contentDescription = strings.appTitle
                            )
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = strings.appTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.semesterLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = {
                                scope.launch {
                                    val next = if (preferences.language == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
                                    prefsRepo.setLanguage(next)
                                }
                            },
                            modifier = Modifier.testTag("topbar_language_toggle")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = if (preferences.language == AppLanguage.EN) "বাং" else "EN",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier.testTag("topbar_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = strings.settingsTitle,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest.tab },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${dest.tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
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
                RgsiPatternBackground(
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
                        when (currentTab) {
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
                                onDismissUpdate = onDismissUpdate
                            )
                            AppTab.ROUTINE -> RoutineScreen(
                                routineState = routineState,
                                nowMillis = nowMinuteMillis,
                                strings = strings
                            )
                            AppTab.CALENDAR -> CalendarScreen(
                                routineState = routineState,
                                examsState = examsState,
                                nowMillis = nowMinuteMillis,
                                strings = strings
                            )
                            AppTab.EXAMS -> ExamsScreen(
                                examsState = examsState,
                                nowMillis = if (preferences.performanceMode == com.example.data.PerformanceMode.LITE) {
                                    nowMinuteMillis
                                } else examTickMillis,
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

    if (showSettings) {
        SettingsSheet(
            preferences = preferences,
            strings = strings,
            userEmail = null,
            isAdmin = false,
            onDismiss = { showSettings = false },
            onSetLanguage = { lang -> scope.launch { prefsRepo.setLanguage(lang) } },
            onSetThemeMode = { mode -> scope.launch { prefsRepo.setThemeMode(mode) } },
            onSetPerformanceMode = { mode -> scope.launch { prefsRepo.setPerformanceMode(mode) } },
            onSetUiScale = { scale -> scope.launch { prefsRepo.setUiScale(scale) } },
            onSelectSwatch = { idx -> scope.launch { prefsRepo.setSwatchIndex(idx) } },
            onApplyCustomColor = { hex -> scope.launch { prefsRepo.setCustomColorHex(hex) } },
            onSetNotifications = { enabled -> scope.launch { prefsRepo.setNotificationsEnabled(enabled) } },
            onOpenAdmin = {},
            onSignOut = {},
            onSignInSuccess = {
                showSettings = false
                onAuthSuccess()
            },
            updateState = updateState,
            onCheckForUpdate = onCheckForUpdate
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
    prefsRepo: PreferencesRepository,
    availableUpdate: AppUpdateInfo?,
    updateState: UpdateCheckState,
    onDismissUpdate: () -> Unit,
    onCheckForUpdate: () -> Unit,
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

    val preferences by vm.preferences.collectAsStateWithLifecycle()
    val isAdmin by vm.isAdmin.collectAsStateWithLifecycle()
    val nowMillis by vm.nowMillis.collectAsStateWithLifecycle()
    val routineState by vm.routineState.collectAsStateWithLifecycle()
    val examsState by vm.examsState.collectAsStateWithLifecycle()
    val noticesState by vm.noticesState.collectAsStateWithLifecycle()
    val isMutating by vm.isMutating.collectAsStateWithLifecycle()
    val feedback by vm.feedback.collectAsStateWithLifecycle()
    val lastReminderResult by vm.lastReminderResult.collectAsStateWithLifecycle()

    val lifecycleOwner = LocalLifecycleOwner.current
    val strings = remember(preferences.language) { AppStrings(preferences.language) }
    var currentTab by remember { mutableStateOf(AppTab.HOME) }
    var showSettings by remember { mutableStateOf(false) }
    var examTickMillis by remember { mutableStateOf(nowMillis) }
    val snackbarHostState = remember { SnackbarHostState() }

    // 1-second timer runs ONLY while viewing Exams tab in foreground (never in Lite mode)
    LaunchedEffect(lifecycleOwner, currentTab, preferences.performanceMode) {
        if (currentTab == AppTab.EXAMS && preferences.performanceMode != com.example.data.PerformanceMode.LITE) {
            lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
                while (true) {
                    examTickMillis = System.currentTimeMillis()
                    kotlinx.coroutines.delay(1_000L)
                }
            }
        } else {
            examTickMillis = nowMillis
        }
    }

    // Redirect out of Admin tab if admin status revokes
    LaunchedEffect(isAdmin, currentTab) {
        if (!isAdmin && currentTab == AppTab.ADMIN) {
            currentTab = AppTab.HOME
        }
    }

    // Schedule today's one-shot class-end notifications when enabled & routine loads
    LaunchedEffect(preferences.notificationsEnabled, routineState) {
        val loaded = (routineState as? UiState.Success)?.data?.items ?: return@LaunchedEffect
        vm.syncRemindersIfEnabled(loaded)
    }

    LaunchedEffect(feedback) {
        val msg = feedback ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg.text)
        vm.clearFeedback()
    }

    val navItems = remember(strings) {
        listOf(
            NavDestination(AppTab.HOME, strings.tabHome, Icons.Filled.Home, Icons.Outlined.Home),
            NavDestination(AppTab.ROUTINE, strings.tabRoutine, Icons.Filled.ViewWeek, Icons.Outlined.ViewWeek),
            NavDestination(AppTab.CALENDAR, strings.tabCalendar, Icons.Filled.CalendarMonth, Icons.Outlined.CalendarMonth),
            NavDestination(AppTab.EXAMS, strings.tabExams, Icons.Filled.School, Icons.Outlined.School),
            NavDestination(AppTab.NOTICES, strings.tabNotices, Icons.Filled.Campaign, Icons.Outlined.Campaign)
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 680.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                CenterAlignedTopAppBar(
                    colors = TopAppBarDefaults.centerAlignedTopAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    navigationIcon = {
                        if (currentTab == AppTab.ADMIN) {
                            IconButton(
                                onClick = { currentTab = AppTab.HOME },
                                modifier = Modifier.testTag("admin_back_button")
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Back"
                                )
                            }
                        }
                    },
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            RgsiLogoBadge(
                                size = 30.dp,
                                contentDescription = strings.appTitle
                            )
                            Column(horizontalAlignment = Alignment.Start) {
                                Text(
                                    text = if (currentTab == AppTab.ADMIN) strings.adminTitle else strings.appTitle,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = strings.semesterLabel,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1
                                )
                            }
                        }
                    },
                    actions = {
                        TextButton(
                            onClick = { vm.toggleLanguage() },
                            modifier = Modifier.testTag("topbar_language_toggle")
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Text(
                                    text = if (preferences.language == AppLanguage.EN) "বাং" else "EN",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier.testTag("topbar_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Settings,
                                contentDescription = strings.settingsTitle,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                )
            },
            bottomBar = {
                if (!useRail && currentTab != AppTab.ADMIN) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        tonalElevation = 0.dp,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { dest ->
                            val selected = currentTab == dest.tab
                            NavigationBarItem(
                                selected = selected,
                                onClick = { currentTab = dest.tab },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    selectedTextColor = MaterialTheme.colorScheme.primary,
                                    indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                ),
                                icon = {
                                    Icon(
                                        imageVector = if (selected) dest.selectedIcon else dest.unselectedIcon,
                                        contentDescription = dest.label
                                    )
                                },
                                label = {
                                    Text(
                                        text = dest.label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        style = MaterialTheme.typography.labelSmall
                                    )
                                },
                                modifier = Modifier.testTag("nav_tab_${dest.tab.route}")
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail && currentTab != AppTab.ADMIN) {
                    NavigationRail(
                        modifier = Modifier.fillMaxHeight(),
                        containerColor = MaterialTheme.colorScheme.surface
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

                RgsiPatternBackground(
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
                        when (currentTab) {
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
                                onDismissUpdate = onDismissUpdate
                            )

                            AppTab.ROUTINE -> RoutineScreen(
                                routineState = routineState,
                                nowMillis = nowMillis,
                                strings = strings
                            )

                            AppTab.CALENDAR -> CalendarScreen(
                                routineState = routineState,
                                examsState = examsState,
                                nowMillis = nowMillis,
                                strings = strings
                            )

                            AppTab.EXAMS -> ExamsScreen(
                                examsState = examsState,
                                nowMillis = if (preferences.performanceMode == com.example.data.PerformanceMode.LITE) nowMillis else examTickMillis,
                                performanceMode = preferences.performanceMode,
                                strings = strings
                            )

                            AppTab.NOTICES -> NoticesScreen(
                                noticesState = noticesState,
                                strings = strings
                            )

                            AppTab.ADMIN -> if (isAdmin) {
                                AdminScreen(
                                    routineState = routineState,
                                    examsState = examsState,
                                    noticesState = noticesState,
                                    isMutating = isMutating,
                                    strings = strings,
                                    onBack = { currentTab = AppTab.HOME },
                                    onSeedDefaults = { vm.seedDefault2026Data() },
                                    onSaveRoutine = { e, isCloud, done -> vm.saveRoutine(e, isCloud, done) },
                                    onDeleteRoutine = { id -> vm.deleteRoutine(id) },
                                    onSaveExam = { e, isCloud, done -> vm.saveExam(e, isCloud, done) },
                                    onDeleteExam = { id -> vm.deleteExam(id) },
                                    onSaveNotice = { e, isCloud, done -> vm.saveNotice(e, isCloud, done) },
                                    onToggleNoticePin = { id, pin -> vm.toggleNoticePin(id, pin) },
                                    onDeleteNotice = { id -> vm.deleteNotice(id) }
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
                                    onOpenRoutine = { currentTab = AppTab.ROUTINE }
                                )
                            }
                        }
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
            onSetPerformanceMode = { vm.setPerformanceMode(it) },
            onSetUiScale = { vm.setUiScale(it) },
            onSelectSwatch = { vm.setSwatchIndex(it) },
            onApplyCustomColor = { vm.setCustomColorHex(it) },
            onSetNotifications = { vm.setNotificationsEnabled(it) },
            onOpenAdmin = { if (isAdmin) currentTab = AppTab.ADMIN },
            onSignOut = {
                performSignOut(
                    credentialManager = credentialManager,
                    scope = scope,
                    onSignOutComplete = onSignedOut
                )
            },
            updateState = updateState,
            onCheckForUpdate = onCheckForUpdate
        )
    }
}
