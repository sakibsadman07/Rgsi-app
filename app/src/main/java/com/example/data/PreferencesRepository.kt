package com.example.data

import android.content.Context
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.rgsiPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rgsi_user_preferences"
)

class PreferencesRepository(private val context: Context) : com.example.notifications.ReminderPersistence {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val SWATCH_INDEX = intPreferencesKey("swatch_index")
        val CUSTOM_COLOR_HEX = stringPreferencesKey("custom_color_hex")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFIED_CLASS_KEYS = stringSetPreferencesKey("notified_class_keys")
        val SCHEDULED_ALARM_SPECS = stringSetPreferencesKey("scheduled_alarm_specs")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val UI_SCALE = floatPreferencesKey("ui_scale")
        val SELECTED_DEPARTMENT_ID = stringPreferencesKey("selected_department_id")
        val SELECTED_TEACHER_ID = stringPreferencesKey("selected_teacher_id")
        val SELECTED_TEACHER_NAME = stringPreferencesKey("selected_teacher_name")
        val SELECTED_TEACHER_ABBR = stringPreferencesKey("selected_teacher_abbr")
        val SETUP_COMPLETED = booleanPreferencesKey("setup_completed")
        val WINTER_THEME_ENABLED = booleanPreferencesKey("winter_theme_enabled")
        val RAMADAN_MODE = stringPreferencesKey("ramadan_override_mode")
        val RAMADAN_START_ISO = stringPreferencesKey("ramadan_start_iso")
        val RAMADAN_END_ISO = stringPreferencesKey("ramadan_end_iso")
        val RAMADAN_BD_OFFSET = intPreferencesKey("ramadan_bd_offset")
    }

    private val _storageError = MutableStateFlow<String?>(null)
    val storageError: StateFlow<String?> = _storageError.asStateFlow()

    fun clearStorageError() {
        _storageError.value = null
    }

    val preferencesFlow: Flow<UserPreferences> = context.rgsiPrefsDataStore.data
        .catch { error ->
            if (error is CancellationException) throw error
            Log.e(TAG, "Failed to read saved preferences from DataStore", error)
            _storageError.value = error.localizedMessage ?: "Failed to read saved selection."
            emit(emptyPreferences())
        }
        .map { prefs ->
            val savedDept = prefs[Keys.SELECTED_DEPARTMENT_ID]?.takeIf { it.isNotBlank() }
            val savedTeacherId = prefs[Keys.SELECTED_TEACHER_ID]?.takeIf { it.isNotBlank() }
            val savedTeacherName = prefs[Keys.SELECTED_TEACHER_NAME]?.takeIf { it.isNotBlank() }
            val savedTeacherAbbr = prefs[Keys.SELECTED_TEACHER_ABBR]?.takeIf { it.isNotBlank() }
            // Backwards-compatible: existing users who saved a department or teacher before
            // SETUP_COMPLETED existed are treated as having completed setup.
            val completed = prefs[Keys.SETUP_COMPLETED]
                ?: (savedDept != null || savedTeacherId != null)
            UserPreferences(
                language = AppLanguage.fromCode(prefs[Keys.LANGUAGE]),
                themeMode = ThemeMode.fromKey(prefs[Keys.THEME_MODE]),
                performanceMode = PerformanceMode.fromKey(prefs[Keys.PERFORMANCE_MODE]),
                swatchIndex = (prefs[Keys.SWATCH_INDEX] ?: 0).coerceIn(
                    0,
                    DefaultScheduleData.presetSwatches.lastIndex
                ),
                customColorHex = prefs[Keys.CUSTOM_COLOR_HEX]?.takeIf { it.isNotBlank() },
                notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
                uiScale = (prefs[Keys.UI_SCALE] ?: 1.0f).coerceIn(MIN_UI_SCALE, MAX_UI_SCALE),
                selectedDepartmentId = savedDept,
                selectedTeacherId = savedTeacherId,
                selectedTeacherName = savedTeacherName,
                selectedTeacherAbbr = savedTeacherAbbr,
                setupCompleted = completed,
                winterThemeEnabled = prefs[Keys.WINTER_THEME_ENABLED] ?: true,
                ramadanConfig = com.example.ui.theme.RamadanConfig(
                    mode = com.example.ui.theme.RamadanOverrideMode.fromKey(prefs[Keys.RAMADAN_MODE]),
                    startDateIso = prefs[Keys.RAMADAN_START_ISO].orEmpty(),
                    endDateIso = prefs[Keys.RAMADAN_END_ISO].orEmpty(),
                    bangladeshDayOffset = (prefs[Keys.RAMADAN_BD_OFFSET] ?: 1).coerceIn(
                        com.example.ui.theme.RamadanCalendar.MIN_DAY_OFFSET,
                        com.example.ui.theme.RamadanCalendar.MAX_DAY_OFFSET
                    )
                )
            )
        }

    suspend fun setLanguage(language: AppLanguage) {
        safeEdit("setLanguage") { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        safeEdit("setThemeMode") { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setPerformanceMode(mode: PerformanceMode) {
        safeEdit("setPerformanceMode") { it[Keys.PERFORMANCE_MODE] = mode.key }
    }

    suspend fun setWinterThemeEnabled(enabled: Boolean) {
        safeEdit("setWinterThemeEnabled") { it[Keys.WINTER_THEME_ENABLED] = enabled }
    }

    suspend fun setRamadanConfig(config: com.example.ui.theme.RamadanConfig): Result<Unit> {
        return safeEdit("setRamadanConfig") { prefs ->
            prefs[Keys.RAMADAN_MODE] = config.mode.key
            prefs[Keys.RAMADAN_START_ISO] = config.startDateIso.trim()
            prefs[Keys.RAMADAN_END_ISO] = config.endDateIso.trim()
            prefs[Keys.RAMADAN_BD_OFFSET] = config.bangladeshDayOffset.coerceIn(
                com.example.ui.theme.RamadanCalendar.MIN_DAY_OFFSET,
                com.example.ui.theme.RamadanCalendar.MAX_DAY_OFFSET
            )
        }
    }

    suspend fun setSwatchIndex(index: Int) {
        safeEdit("setSwatchIndex") {
            it[Keys.SWATCH_INDEX] = index.coerceIn(0, DefaultScheduleData.presetSwatches.lastIndex)
            it.remove(Keys.CUSTOM_COLOR_HEX)
        }
    }

    suspend fun setCustomColorHex(hex: String?) {
        safeEdit("setCustomColorHex") {
            if (hex.isNullOrBlank()) it.remove(Keys.CUSTOM_COLOR_HEX)
            else it[Keys.CUSTOM_COLOR_HEX] = hex.uppercase()
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        safeEdit("setNotificationsEnabled") { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    override suspend fun isNotificationsEnabled(): Boolean {
        return try {
            context.rgsiPrefsDataStore.data.first()[Keys.NOTIFICATIONS_ENABLED] ?: false
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read notifications_enabled flag", e)
            false
        }
    }

    override suspend fun getNotifiedClassKeys(): Set<String> {
        return try {
            context.rgsiPrefsDataStore.data.first()[Keys.NOTIFIED_CLASS_KEYS] ?: emptySet()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read notified class keys", e)
            emptySet()
        }
    }

    override suspend fun hasNotified(key: String): Boolean {
        return key in getNotifiedClassKeys()
    }

    /**
     * Records a delivered class notification ID and deterministically keeps recent dates
     * (today and up to the last 7 ISO dates) so today's sent IDs are never evicted mid-day.
     */
    override suspend fun markNotified(key: String, activeDateIso: String?) {
        safeEdit("markNotified") { prefs ->
            val current = (prefs[Keys.NOTIFIED_CLASS_KEYS] ?: emptySet()).toMutableSet()
            current.add(key)
            val pruned = if (activeDateIso != null) {
                current.filterTo(LinkedHashSet()) { entryKey ->
                    val datePrefix = entryKey.substringBefore('|', "")
                    // Keep exact active date, any newer date, or up to 80 most-recent ISO keys
                    datePrefix == activeDateIso || datePrefix > activeDateIso
                }.also { kept ->
                    if (kept.size < current.size && kept.size < 40) {
                        current.sortedDescending().take(40).forEach { kept.add(it) }
                    }
                }
            } else {
                current.sortedDescending().take(80).toCollection(LinkedHashSet())
            }
            prefs[Keys.NOTIFIED_CLASS_KEYS] = pruned
        }
    }

    override suspend fun getScheduledAlarmSpecs(): Set<String> {
        return try {
            context.rgsiPrefsDataStore.data.first()[Keys.SCHEDULED_ALARM_SPECS] ?: emptySet()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read scheduled alarm specs", e)
            emptySet()
        }
    }

    override suspend fun saveScheduledAlarmSpecs(specs: Set<String>) {
        safeEdit("saveScheduledAlarmSpecs") { prefs ->
            if (specs.isEmpty()) {
                prefs.remove(Keys.SCHEDULED_ALARM_SPECS)
            } else {
                prefs[Keys.SCHEDULED_ALARM_SPECS] = specs
            }
        }
    }

    suspend fun shouldAutoCheckUpdate(nowMillis: Long, minIntervalMs: Long = 10L * 60L * 1000L): Boolean {
        return try {
            val last = context.rgsiPrefsDataStore.data.first()[Keys.LAST_UPDATE_CHECK_MS] ?: 0L
            nowMillis - last >= minIntervalMs
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read last update check timestamp", e)
            true
        }
    }

    suspend fun setUiScale(scale: Float) {
        val clamped = scale.coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)
        safeEdit("setUiScale") { it[Keys.UI_SCALE] = clamped }
    }

    suspend fun recordUpdateCheck(nowMillis: Long) {
        safeEdit("recordUpdateCheck") { it[Keys.LAST_UPDATE_CHECK_MS] = nowMillis }
    }

    /**
     * Immediately persists a teacher selection draft during Setup without leaving SetupScreen,
     * so restarting/refreshing the app restores the visible selected teacher state.
     */
    suspend fun saveSetupTeacherDraft(teacher: TeacherEntry?): Result<Unit> {
        return safeEdit("saveSetupTeacherDraft") { prefs ->
            prefs[Keys.SETUP_COMPLETED] = false
            writeTeacherFields(prefs, teacher)
        }
    }

    suspend fun saveSetupDepartmentDraft(departmentId: String?): Result<Unit> {
        val cleanDept = departmentId?.trim()?.takeIf { it.isNotEmpty() }
        return safeEdit("saveSetupDepartmentDraft") { prefs ->
            prefs[Keys.SETUP_COMPLETED] = false
            if (cleanDept == null) {
                prefs.remove(Keys.SELECTED_DEPARTMENT_ID)
            } else {
                prefs[Keys.SELECTED_DEPARTMENT_ID] = cleanDept
            }
        }
    }

    suspend fun completeSetup(departmentId: String?, teacher: TeacherEntry?): Result<Unit> {
        val cleanDept = departmentId?.trim()?.takeIf { it.isNotEmpty() }
        return safeEdit("completeSetup") { prefs ->
            if (cleanDept == null) {
                prefs.remove(Keys.SELECTED_DEPARTMENT_ID)
            } else {
                prefs[Keys.SELECTED_DEPARTMENT_ID] = cleanDept
            }
            writeTeacherFields(prefs, teacher)
            prefs[Keys.SETUP_COMPLETED] = (cleanDept != null || teacher != null)
        }
    }

    suspend fun setSelectedDepartment(departmentId: String, clearTeacher: Boolean): Result<Unit> {
        val cleanDept = departmentId.trim()
        return safeEdit("setSelectedDepartment") { prefs ->
            prefs[Keys.SELECTED_DEPARTMENT_ID] = cleanDept
            if (clearTeacher) {
                writeTeacherFields(prefs, null)
            }
            prefs[Keys.SETUP_COMPLETED] = true
        }
    }

    suspend fun setSelectedTeacher(teacher: TeacherEntry?): Result<Unit> {
        return safeEdit("setSelectedTeacher") { prefs ->
            writeTeacherFields(prefs, teacher)
            if (teacher != null) {
                prefs[Keys.SETUP_COMPLETED] = true
            }
        }
    }

    private fun writeTeacherFields(
        prefs: androidx.datastore.preferences.core.MutablePreferences,
        teacher: TeacherEntry?
    ) {
        val cleanId = teacher?.id?.trim()?.takeIf { it.isNotEmpty() }
        val cleanName = teacher?.name?.trim()?.takeIf { it.isNotEmpty() }
        val cleanAbbr = teacher?.abbreviation?.trim()?.takeIf { it.isNotEmpty() }
        if (cleanId == null && cleanName == null) {
            prefs.remove(Keys.SELECTED_TEACHER_ID)
            prefs.remove(Keys.SELECTED_TEACHER_NAME)
            prefs.remove(Keys.SELECTED_TEACHER_ABBR)
        } else {
            if (cleanId != null) prefs[Keys.SELECTED_TEACHER_ID] = cleanId
            else prefs.remove(Keys.SELECTED_TEACHER_ID)
            if (cleanName != null) prefs[Keys.SELECTED_TEACHER_NAME] = cleanName
            else prefs.remove(Keys.SELECTED_TEACHER_NAME)
            if (cleanAbbr != null) prefs[Keys.SELECTED_TEACHER_ABBR] = cleanAbbr
            else prefs.remove(Keys.SELECTED_TEACHER_ABBR)
        }
    }

    private suspend fun safeEdit(
        operation: String,
        transform: (androidx.datastore.preferences.core.MutablePreferences) -> Unit
    ): Result<Unit> {
        return try {
            context.rgsiPrefsDataStore.edit(transform)
            _storageError.value = null
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "DataStore write failed during $operation", e)
            _storageError.value = e.localizedMessage ?: "Could not save selection ($operation)."
            Result.failure(e)
        }
    }

    companion object {
        private const val TAG = "PreferencesRepository"
        const val MIN_UI_SCALE = 0.80f
        const val MAX_UI_SCALE = 1.25f
    }
}
