package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.rgsiPrefsDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "rgsi_user_preferences"
)

class PreferencesRepository(private val context: Context) {

    private object Keys {
        val LANGUAGE = stringPreferencesKey("language")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val PERFORMANCE_MODE = stringPreferencesKey("performance_mode")
        val SWATCH_INDEX = intPreferencesKey("swatch_index")
        val CUSTOM_COLOR_HEX = stringPreferencesKey("custom_color_hex")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val NOTIFIED_CLASS_KEYS = stringSetPreferencesKey("notified_class_keys")
        val LAST_UPDATE_CHECK_MS = longPreferencesKey("last_update_check_ms")
        val UI_SCALE = floatPreferencesKey("ui_scale")
        val SELECTED_DEPARTMENT_ID = stringPreferencesKey("selected_department_id")
        val SELECTED_TEACHER_ID = stringPreferencesKey("selected_teacher_id")
    }

    val preferencesFlow: Flow<UserPreferences> = context.rgsiPrefsDataStore.data.map { prefs ->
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
            selectedDepartmentId = prefs[Keys.SELECTED_DEPARTMENT_ID]?.takeIf { it.isNotBlank() },
            selectedTeacherId = prefs[Keys.SELECTED_TEACHER_ID]?.takeIf { it.isNotBlank() }
        )
    }

    suspend fun setLanguage(language: AppLanguage) {
        context.rgsiPrefsDataStore.edit { it[Keys.LANGUAGE] = language.code }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.rgsiPrefsDataStore.edit { it[Keys.THEME_MODE] = mode.key }
    }

    suspend fun setPerformanceMode(mode: PerformanceMode) {
        context.rgsiPrefsDataStore.edit { it[Keys.PERFORMANCE_MODE] = mode.key }
    }

    suspend fun setSwatchIndex(index: Int) {
        context.rgsiPrefsDataStore.edit {
            it[Keys.SWATCH_INDEX] = index.coerceIn(0, DefaultScheduleData.presetSwatches.lastIndex)
            it.remove(Keys.CUSTOM_COLOR_HEX)
        }
    }

    suspend fun setCustomColorHex(hex: String?) {
        context.rgsiPrefsDataStore.edit {
            if (hex.isNullOrBlank()) it.remove(Keys.CUSTOM_COLOR_HEX)
            else it[Keys.CUSTOM_COLOR_HEX] = hex.uppercase()
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.rgsiPrefsDataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun hasNotified(key: String): Boolean {
        val current = context.rgsiPrefsDataStore.data.first()[Keys.NOTIFIED_CLASS_KEYS] ?: emptySet()
        return key in current
    }

    suspend fun markNotified(key: String) {
        context.rgsiPrefsDataStore.edit { prefs ->
            val current = (prefs[Keys.NOTIFIED_CLASS_KEYS] ?: emptySet()).toMutableSet()
            // Keep only recent keys to prevent unbounded growth
            if (current.size > 60) {
                val trimmed = current.toList().takeLast(30).toMutableSet()
                trimmed.add(key)
                prefs[Keys.NOTIFIED_CLASS_KEYS] = trimmed
            } else {
                current.add(key)
                prefs[Keys.NOTIFIED_CLASS_KEYS] = current
            }
        }
    }

    suspend fun shouldAutoCheckUpdate(nowMillis: Long, minIntervalMs: Long = 10L * 60L * 1000L): Boolean {
        val last = context.rgsiPrefsDataStore.data.first()[Keys.LAST_UPDATE_CHECK_MS] ?: 0L
        return nowMillis - last >= minIntervalMs
    }

    suspend fun setUiScale(scale: Float) {
        val clamped = scale.coerceIn(MIN_UI_SCALE, MAX_UI_SCALE)
        context.rgsiPrefsDataStore.edit { it[Keys.UI_SCALE] = clamped }
    }

    suspend fun recordUpdateCheck(nowMillis: Long) {
        context.rgsiPrefsDataStore.edit { it[Keys.LAST_UPDATE_CHECK_MS] = nowMillis }
    }

    suspend fun completeSetup(departmentId: String?, teacherId: String?) {
        val cleanDept = departmentId?.trim()?.takeIf { it.isNotEmpty() }
        val cleanTeacher = teacherId?.trim()?.takeIf { it.isNotEmpty() }
        context.rgsiPrefsDataStore.edit { prefs ->
            if (cleanDept == null) {
                prefs.remove(Keys.SELECTED_DEPARTMENT_ID)
            } else {
                prefs[Keys.SELECTED_DEPARTMENT_ID] = cleanDept
            }
            if (cleanTeacher == null) {
                prefs.remove(Keys.SELECTED_TEACHER_ID)
            } else {
                prefs[Keys.SELECTED_TEACHER_ID] = cleanTeacher
            }
        }
    }

    suspend fun setSelectedDepartment(departmentId: String, clearTeacher: Boolean) {
        val cleanDept = departmentId.trim()
        context.rgsiPrefsDataStore.edit { prefs ->
            prefs[Keys.SELECTED_DEPARTMENT_ID] = cleanDept
            if (clearTeacher) {
                prefs.remove(Keys.SELECTED_TEACHER_ID)
            }
        }
    }

    suspend fun setSelectedTeacher(teacherId: String?) {
        val cleanTeacher = teacherId?.trim()?.takeIf { it.isNotEmpty() }
        context.rgsiPrefsDataStore.edit { prefs ->
            if (cleanTeacher == null) {
                prefs.remove(Keys.SELECTED_TEACHER_ID)
            } else {
                prefs[Keys.SELECTED_TEACHER_ID] = cleanTeacher
            }
        }
    }

    companion object {
        const val MIN_UI_SCALE = 0.80f
        const val MAX_UI_SCALE = 1.25f
    }
}
