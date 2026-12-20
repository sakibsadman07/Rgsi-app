package com.example.viewmodel

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppLanguage
import com.example.data.DefaultScheduleData
import com.example.data.DepartmentEntry
import com.example.data.ExamEntry
import com.example.data.NoticeEntry
import com.example.data.PerformanceMode
import com.example.data.PreferencesRepository
import com.example.data.RgsiRepository
import com.example.data.RoutineEntry
import com.example.data.SyncSnapshot
import com.example.data.TeacherEntry
import com.example.data.ThemeMode
import com.example.data.UiState
import com.example.data.UserPreferences
import com.example.notifications.ClassReminderScheduler
import com.example.notifications.ReminderScheduleResult
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class StatusBannerMessage(
    val text: String,
    val isError: Boolean = false
)

class RgsiViewModel(
    private val appContext: Context,
    private val repository: RgsiRepository,
    private val prefsRepo: PreferencesRepository
) : ViewModel() {

    val preferences: StateFlow<UserPreferences> = prefsRepo.preferencesFlow
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UserPreferences()
        )

    val storageError: StateFlow<String?> = prefsRepo.storageError

    fun clearStorageError() = prefsRepo.clearStorageError()

    private val _isAdmin = MutableStateFlow(false)
    val isAdmin: StateFlow<Boolean> = _isAdmin.asStateFlow()

    private val _nowMillis = MutableStateFlow(System.currentTimeMillis())
    val nowMillis: StateFlow<Long> = _nowMillis.asStateFlow()

    private val _isMutating = MutableStateFlow(false)
    val isMutating: StateFlow<Boolean> = _isMutating.asStateFlow()

    private val _feedback = MutableStateFlow<StatusBannerMessage?>(null)
    val feedback: StateFlow<StatusBannerMessage?> = _feedback.asStateFlow()

    private val _lastReminderResult = MutableStateFlow<ReminderScheduleResult?>(null)
    val lastReminderResult: StateFlow<ReminderScheduleResult?> = _lastReminderResult.asStateFlow()

    private var lastCheckedDateIso: String = ClassReminderScheduler.currentLocalDateIso()

    val departmentsState: StateFlow<UiState<SyncSnapshot<DepartmentEntry>>> = repository.observeDepartments()
        .map<SyncSnapshot<DepartmentEntry>, UiState<SyncSnapshot<DepartmentEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load departments."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(
                SyncSnapshot(DefaultScheduleData.defaultDepartments, isFromCache = false, isFromCloud = false)
            )
        )

    val teachersState: StateFlow<UiState<SyncSnapshot<TeacherEntry>>> = repository.observeTeachers()
        .map<SyncSnapshot<TeacherEntry>, UiState<SyncSnapshot<TeacherEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load teachers."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Success(
                SyncSnapshot(DefaultScheduleData.defaultTeachers, isFromCache = false, isFromCloud = false)
            )
        )

    // Raw full cloud streams (for Admin Panel multi-department management)
    val rawRoutineState: StateFlow<UiState<SyncSnapshot<RoutineEntry>>> = repository.observeRoutine()
        .map<SyncSnapshot<RoutineEntry>, UiState<SyncSnapshot<RoutineEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load class routine."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val rawExamsState: StateFlow<UiState<SyncSnapshot<ExamEntry>>> = repository.observeExams()
        .map<SyncSnapshot<ExamEntry>, UiState<SyncSnapshot<ExamEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load exams."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val rawNoticesState: StateFlow<UiState<SyncSnapshot<NoticeEntry>>> = repository.observeNotices()
        .map<SyncSnapshot<NoticeEntry>, UiState<SyncSnapshot<NoticeEntry>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val root = firestoreError ?: error
            emit(UiState.Error(root.localizedMessage ?: "Failed to load notices."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    // Strict department-scoped + optional teacher-filtered routine (NEVER falls back to another department!)
    val routineState: StateFlow<UiState<SyncSnapshot<RoutineEntry>>> =
        combine(rawRoutineState, teachersState, preferences) { raw, tState, prefs ->
            when (raw) {
                is UiState.Success -> {
                    val teachers = (tState as? UiState.Success)?.data?.items.orEmpty()
                    val selectedTeacher = TeacherEntry.findSaved(
                        teachers = teachers,
                        savedId = prefs.selectedTeacherId,
                        savedName = prefs.selectedTeacherName,
                        savedAbbr = prefs.selectedTeacherAbbr
                    )
                    val filtered = if (selectedTeacher != null) {
                        // Teacher View: search across ALL departments' real routine entries
                        raw.data.items.filter { it.matchesTeacher(selectedTeacher) }
                    } else {
                        val deptId = prefs.selectedDepartmentId ?: DefaultScheduleData.DEFAULT_DEPARTMENT_ID
                        raw.data.items.filter { it.departmentId == deptId }
                    }
                    UiState.Success(raw.data.copy(items = filtered))
                }
                else -> raw
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val departmentHasAnyRoutine: StateFlow<Boolean> =
        combine(rawRoutineState, preferences) { raw, prefs ->
            val deptId = prefs.selectedDepartmentId ?: DefaultScheduleData.DEFAULT_DEPARTMENT_ID
            (raw as? UiState.Success)?.data?.items?.any { it.departmentId == deptId } ?: true
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = true
        )

    val examsState: StateFlow<UiState<SyncSnapshot<ExamEntry>>> =
        combine(rawExamsState, preferences) { raw, prefs ->
            when (raw) {
                is UiState.Success -> {
                    val deptId = prefs.selectedDepartmentId ?: DefaultScheduleData.DEFAULT_DEPARTMENT_ID
                    UiState.Success(raw.data.copy(items = raw.data.items.filter { it.departmentId == deptId }))
                }
                else -> raw
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    val noticesState: StateFlow<UiState<SyncSnapshot<NoticeEntry>>> =
        combine(rawNoticesState, preferences) { raw, prefs ->
            when (raw) {
                is UiState.Success -> {
                    val deptId = prefs.selectedDepartmentId ?: DefaultScheduleData.DEFAULT_DEPARTMENT_ID
                    UiState.Success(raw.data.copy(items = raw.data.items.filter { it.departmentId == deptId }))
                }
                else -> raw
            }
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = UiState.Loading
        )

    init {
        refreshAdminStatus()
        startClockTicker()
    }

    fun refreshAdminStatus() {
        viewModelScope.launch {
            _isAdmin.value = repository.checkIsAdmin()
        }
    }

    @Volatile
    private var isForegroundActive: Boolean = true

    fun setForegroundActive(active: Boolean) {
        isForegroundActive = active
        if (active) {
            _nowMillis.value = System.currentTimeMillis()
            val loaded = (routineState.value as? UiState.Success)?.data?.items
            if (loaded != null) {
                syncRemindersIfEnabled(loaded)
            }
        } else {
            ClassReminderScheduler.pauseForegroundTimer()
        }
    }

    private fun startClockTicker() {
        viewModelScope.launch {
            while (isActive) {
                val now = System.currentTimeMillis()
                if (isForegroundActive) {
                    _nowMillis.value = now
                    val currentDateIso = ClassReminderScheduler.currentLocalDateIso(now)
                    if (currentDateIso != lastCheckedDateIso) {
                        lastCheckedDateIso = currentDateIso
                        val loaded = (routineState.value as? UiState.Success)?.data?.items
                        if (loaded != null && preferences.value.notificationsEnabled) {
                            syncRemindersIfEnabled(loaded)
                        }
                    }
                }
                // Sleep precisely until the next local minute boundary (avoids 60x unnecessary recompositions/min)
                val msIntoMinute = now % 60_000L
                val delayMs = (60_000L - msIntoMinute).coerceIn(1_000L, 60_000L)
                delay(delayMs)
            }
        }
    }

    fun clearFeedback() {
        _feedback.value = null
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch { prefsRepo.setLanguage(language) }
    }

    fun toggleLanguage() {
        val next = if (preferences.value.language == AppLanguage.EN) AppLanguage.BN else AppLanguage.EN
        setLanguage(next)
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { prefsRepo.setThemeMode(mode) }
    }

    fun setPerformanceMode(mode: PerformanceMode) {
        viewModelScope.launch { prefsRepo.setPerformanceMode(mode) }
    }

    fun setWinterThemeEnabled(enabled: Boolean) {
        viewModelScope.launch { prefsRepo.setWinterThemeEnabled(enabled) }
    }

    fun setRamadanConfig(config: com.example.ui.theme.RamadanConfig) {
        viewModelScope.launch { prefsRepo.setRamadanConfig(config) }
    }

    fun setUiScale(scale: Float) {
        viewModelScope.launch { prefsRepo.setUiScale(scale) }
    }

    fun setSwatchIndex(index: Int) {
        viewModelScope.launch { prefsRepo.setSwatchIndex(index) }
    }

    fun setCustomColorHex(hex: String?) {
        viewModelScope.launch { prefsRepo.setCustomColorHex(hex) }
    }

    fun saveSetupTeacherDraft(teacher: TeacherEntry?) {
        viewModelScope.launch {
            prefsRepo.saveSetupTeacherDraft(teacher).onFailure { err ->
                _feedback.value = StatusBannerMessage(
                    err.localizedMessage ?: "Failed to save teacher selection.",
                    isError = true
                )
            }
        }
    }

    fun saveSetupDepartmentDraft(departmentId: String?) {
        viewModelScope.launch {
            prefsRepo.saveSetupDepartmentDraft(departmentId).onFailure { err ->
                _feedback.value = StatusBannerMessage(
                    err.localizedMessage ?: "Failed to save department selection.",
                    isError = true
                )
            }
        }
    }

    fun completeSetup(departmentId: String?, teacher: TeacherEntry?) {
        viewModelScope.launch {
            prefsRepo.completeSetup(departmentId, teacher).onFailure { err ->
                _feedback.value = StatusBannerMessage(
                    err.localizedMessage ?: "Failed to save setup selection.",
                    isError = true
                )
            }
        }
    }

    /**
     * Switches department for student view and clears teacher view so the user
     * immediately views the chosen department's routine.
     */
    fun selectDepartment(departmentId: String, clearTeacher: Boolean = true) {
        viewModelScope.launch {
            prefsRepo.setSelectedDepartment(departmentId, clearTeacher = clearTeacher).onFailure { err ->
                _feedback.value = StatusBannerMessage(
                    err.localizedMessage ?: "Failed to save department selection.",
                    isError = true
                )
            }
        }
    }

    fun selectTeacher(teacher: TeacherEntry?) {
        viewModelScope.launch {
            prefsRepo.setSelectedTeacher(teacher).onFailure { err ->
                _feedback.value = StatusBannerMessage(
                    err.localizedMessage ?: "Failed to save teacher selection.",
                    isError = true
                )
            }
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setNotificationsEnabled(enabled)
            if (enabled) {
                val routine = (routineState.value as? UiState.Success)?.data?.items.orEmpty()
                _lastReminderResult.value = syncRemindersInternal(routine, enabled = true)
            } else {
                ClassReminderScheduler.cancelAll(appContext, prefsRepo)
                _lastReminderResult.value = null
            }
        }
    }

    fun syncRemindersIfEnabled(
        routine: List<RoutineEntry>,
        enabled: Boolean = preferences.value.notificationsEnabled,
        language: AppLanguage = preferences.value.language
    ) {
        viewModelScope.launch {
            if (!enabled) {
                ClassReminderScheduler.cancelAll(appContext, prefsRepo)
                _lastReminderResult.value = null
            } else {
                _lastReminderResult.value = syncRemindersInternal(
                    routine = routine,
                    enabled = true,
                    language = language
                )
            }
        }
    }

    private suspend fun syncRemindersInternal(
        routine: List<RoutineEntry>,
        enabled: Boolean,
        language: AppLanguage = preferences.value.language
    ): ReminderScheduleResult {
        val prefs = preferences.value
        val teachers = (teachersState.value as? UiState.Success)?.data?.items.orEmpty()
        val selectedTeacher = TeacherEntry.findSaved(
            teachers = teachers,
            savedId = prefs.selectedTeacherId,
            savedName = prefs.selectedTeacherName,
            savedAbbr = prefs.selectedTeacherAbbr
        )
        val depts = (departmentsState.value as? UiState.Success)?.data?.items
            ?: DefaultScheduleData.defaultDepartments
        val deptMap = depts.associate { it.id to it.nameEn.trim() }
        return ClassReminderScheduler.syncSchedule(
            context = appContext,
            routine = routine,
            language = language,
            prefsRepo = prefsRepo,
            enabled = enabled,
            isForeground = isForegroundActive,
            isTeacherMode = selectedTeacher != null,
            departmentNameById = deptMap
        )
    }

    // --- Admin Actions (guarded both in UI & server-side firestore.rules) ---
    fun saveRoutine(entry: RoutineEntry, isExistingCloudDoc: Boolean, onDone: () -> Unit = {}) {
        if (!_isAdmin.value) {
            _feedback.value = StatusBannerMessage("Unauthorized: Admin access required.", isError = true)
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val seedMissing = if (!isExistingCloudDoc) {
                val snap = (rawRoutineState.value as? UiState.Success)?.data
                val cloudIds = snap?.cloudIds.orEmpty()
                val deptHasCloudEntries = snap?.items.orEmpty().any {
                    it.departmentId == entry.departmentId && it.id in cloudIds
                }
                if (!deptHasCloudEntries) {
                    DefaultScheduleData.bundledRoutineForDepartment(entry.departmentId)
                        .filter { it.id != entry.id }
                } else emptyList()
            } else emptyList()

            val result = repository.saveRoutineEntry(entry, isExistingCloudDoc, seedMissing)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN) "রুটিন সংরক্ষিত হয়েছে।" else "Routine entry saved."
                )
                onDone()
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(
                    err.localizedMessage ?: "Failed to save routine entry.",
                    isError = true
                )
            }
        }
    }

    fun deleteRoutine(entryId: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteRoutineEntry(entryId)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN) "রুটিন মুছে ফেলা হয়েছে।" else "Routine entry deleted."
                )
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(err.localizedMessage ?: "Delete failed.", isError = true)
            }
        }
    }

    fun saveSharedLpgRoutine(
        entry: RoutineEntry,
        existingCloudEntries: List<RoutineEntry>,
        replacedSlotKey: String? = null,
        onDone: () -> Unit = {}
    ) {
        if (!_isAdmin.value) {
            _feedback.value = StatusBannerMessage("Unauthorized: Admin access required.", isError = true)
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val snap = (rawRoutineState.value as? UiState.Success)?.data
            val cloudIds = snap?.cloudIds.orEmpty()
            val allItems = snap?.items.orEmpty()
            val existingByDept = existingCloudEntries.associateBy { it.departmentId }
            val seedMissingByDept = buildMap<String, List<RoutineEntry>> {
                DefaultScheduleData.lpgDepartmentIds.forEach { deptId ->
                    if (deptId !in existingByDept) {
                        val hasCloudDocs = allItems.any { it.departmentId == deptId && it.id in cloudIds }
                        if (!hasCloudDocs) {
                            put(
                                deptId,
                                DefaultScheduleData.bundledRoutineForDepartment(deptId).filter { bundled ->
                                    bundled.id != entry.id &&
                                        (replacedSlotKey == null || bundled.sharedSlotKey != replacedSlotKey)
                                }
                            )
                        }
                    }
                }
            }

            val result = repository.saveSharedLpgRoutineEntry(
                entry = entry,
                existingCloudEntries = existingCloudEntries,
                seedMissingEntriesByDept = seedMissingByDept
            )
            _isMutating.value = false
            result.onSuccess {
                val strings = com.example.util.AppStrings(preferences.value.language)
                _feedback.value = StatusBannerMessage(strings.lpgSharedSavedToast)
                onDone()
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(
                    err.localizedMessage ?: "Failed to save shared LPG routine entry.",
                    isError = true
                )
            }
        }
    }

    fun deleteSharedLpgRoutine(entryIds: List<String>) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteSharedLpgRoutineEntries(entryIds)
            _isMutating.value = false
            result.onSuccess {
                val strings = com.example.util.AppStrings(preferences.value.language)
                _feedback.value = StatusBannerMessage(strings.lpgSharedDeletedToast)
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(err.localizedMessage ?: "Delete failed.", isError = true)
            }
        }
    }

    fun setLpgDepartmentsRoutineReviewed(
        departments: List<DepartmentEntry>,
        reviewed: Boolean,
        existingCloudIds: Set<String>
    ) {
        if (!_isAdmin.value) {
            _feedback.value = StatusBannerMessage("Unauthorized: Admin access required.", isError = true)
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.setLpgDepartmentsRoutineReviewed(departments, reviewed, existingCloudIds)
            _isMutating.value = false
            result.onSuccess {
                val strings = com.example.util.AppStrings(preferences.value.language)
                _feedback.value = StatusBannerMessage(
                    if (reviewed) strings.adminReviewConfirmedToast else strings.adminReviewMarkedToast
                )
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(err.localizedMessage ?: "Review update failed.", isError = true)
            }
        }
    }

    fun saveExam(entry: ExamEntry, isExistingCloudDoc: Boolean, onDone: () -> Unit = {}) {
        if (!_isAdmin.value) {
            _feedback.value = StatusBannerMessage("Unauthorized: Admin access required.", isError = true)
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveExamEntry(entry, isExistingCloudDoc)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN) "পরীক্ষার তথ্য সংরক্ষিত হয়েছে।" else "Exam saved."
                )
                onDone()
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(err.localizedMessage ?: "Failed to save exam.", isError = true)
            }
        }
    }

    fun deleteExam(examId: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteExamEntry(examId)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN) "পরীক্ষা মুছে ফেলা হয়েছে।" else "Exam deleted."
                )
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(err.localizedMessage ?: "Delete failed.", isError = true)
            }
        }
    }

    fun saveNotice(entry: NoticeEntry, isExistingCloudDoc: Boolean, onDone: () -> Unit = {}) {
        if (!_isAdmin.value) {
            _feedback.value = StatusBannerMessage("Unauthorized: Admin access required.", isError = true)
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveNoticeEntry(entry, isExistingCloudDoc)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN) "নোটিশ প্রকাশিত হয়েছে।" else "Notice saved."
                )
                onDone()
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(err.localizedMessage ?: "Failed to save notice.", isError = true)
            }
        }
    }

    fun toggleNoticePin(noticeId: String, pinned: Boolean) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.toggleNoticePin(noticeId, pinned)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN) "পিন অবস্থা আপডেট হয়েছে।" else "Pin status updated."
                )
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(err.localizedMessage ?: "Update failed.", isError = true)
            }
        }
    }

    fun deleteNotice(noticeId: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteNoticeEntry(noticeId)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN) "নোটিশ মুছে ফেলা হয়েছে।" else "Notice deleted."
                )
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(err.localizedMessage ?: "Delete failed.", isError = true)
            }
        }
    }

    // --- Admin Actions: Departments (server-confirmed only) ---
    fun saveDepartment(entry: DepartmentEntry, isExistingCloudDoc: Boolean, onDone: () -> Unit = {}) {
        if (!_isAdmin.value) {
            _feedback.value = StatusBannerMessage("Unauthorized: Admin access required.", isError = true)
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.saveDepartment(entry, isExistingCloudDoc)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN)
                        "Department সফলভাবে সেভ হয়েছে।"
                    else
                        "Department saved successfully."
                )
                onDone()
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(
                    err.localizedMessage ?: "Failed to save department on server.",
                    isError = true
                )
            }
        }
    }

    fun toggleDepartmentActive(deptId: String, active: Boolean) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.toggleDepartmentActive(deptId, active)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN)
                        "Department অবস্থা সফলভাবে আপডেট হয়েছে।"
                    else
                        "Department status updated."
                )
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(err.localizedMessage ?: "Update failed.", isError = true)
            }
        }
    }

    fun setDepartmentRoutineReviewed(dept: DepartmentEntry, reviewed: Boolean, isExistingCloudDoc: Boolean) {
        if (!_isAdmin.value) {
            _feedback.value = StatusBannerMessage("Unauthorized: Admin access required.", isError = true)
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.setDepartmentRoutineReviewed(dept, reviewed, isExistingCloudDoc)
            _isMutating.value = false
            result.onSuccess {
                val strings = com.example.util.AppStrings(preferences.value.language)
                _feedback.value = StatusBannerMessage(
                    if (reviewed) strings.adminReviewConfirmedToast else strings.adminReviewMarkedToast
                )
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(err.localizedMessage ?: "Review update failed.", isError = true)
            }
        }
    }

    fun updateDepartmentOrder(deptId: String, newOrder: Int) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.updateDepartmentOrder(deptId, newOrder.coerceIn(0, 1000))
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN)
                        "Display order সফলভাবে সেভ হয়েছে।"
                    else
                        "Display order saved."
                )
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(err.localizedMessage ?: "Order update failed.", isError = true)
            }
        }
    }

    fun deleteDepartment(deptId: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteDepartment(deptId)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN)
                        "Department মুছে ফেলা হয়েছে।"
                    else
                        "Department deleted."
                )
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(err.localizedMessage ?: "Delete failed.", isError = true)
            }
        }
    }

    // --- Admin Actions: Teachers (server-confirmed only) ---
    fun saveTeacher(entry: TeacherEntry, isExistingCloudDoc: Boolean, onDone: () -> Unit = {}) {
        if (!_isAdmin.value) {
            _feedback.value = StatusBannerMessage("Unauthorized: Admin access required.", isError = true)
            return
        }
        viewModelScope.launch {
            _isMutating.value = true
            val seedMissing = if (!isExistingCloudDoc) {
                val snap = (teachersState.value as? UiState.Success)?.data
                val cloudIds = snap?.cloudIds.orEmpty()
                val deptHasCloudTeachers = snap?.items.orEmpty().any {
                    it.departmentId == entry.departmentId && it.id in cloudIds
                }
                if (!deptHasCloudTeachers) {
                    DefaultScheduleData.bundledTeachersForDepartment(entry.departmentId)
                        .filter { it.id != entry.id }
                } else emptyList()
            } else emptyList()

            val result = repository.saveTeacher(entry, isExistingCloudDoc, seedMissing)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN)
                        "Teacher সফলভাবে সেভ হয়েছে।"
                    else
                        "Teacher saved successfully."
                )
                onDone()
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(
                    err.localizedMessage ?: "Failed to save teacher on server.",
                    isError = true
                )
            }
        }
    }

    fun deleteTeacher(teacherId: String) {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.deleteTeacher(teacherId)
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN)
                        "Teacher মুছে ফেলা হয়েছে।"
                    else
                        "Teacher deleted."
                )
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(err.localizedMessage ?: "Delete failed.", isError = true)
            }
        }
    }

    fun seedDefault2026Data() {
        if (!_isAdmin.value) return
        viewModelScope.launch {
            _isMutating.value = true
            val result = repository.seedDefaultData()
            _isMutating.value = false
            result.onSuccess {
                _feedback.value = StatusBannerMessage(
                    if (preferences.value.language == AppLanguage.BN)
                        "Department, Teacher এবং ২০২৬-এর ডিফল্ট ডাটা ক্লাউডে সিঙ্ক হয়েছে।"
                    else
                        "Departments, teachers, and 2026 default data synced to cloud."
                )
            }.onFailure { err ->
                _feedback.value = StatusBannerMessage(
                    err.localizedMessage ?: "Failed to seed default data.",
                    isError = true
                )
            }
        }
    }
}
