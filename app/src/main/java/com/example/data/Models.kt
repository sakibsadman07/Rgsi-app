package com.example.data

import androidx.annotation.Keep
import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class AppLanguage(val code: String) {
    EN("en"),
    BN("bn");

    companion object {
        fun fromCode(raw: String?): AppLanguage =
            entries.firstOrNull { it.code.equals(raw, ignoreCase = true) } ?: EN
    }
}

enum class ThemeMode(val key: String) {
    SYSTEM("system"),
    LIGHT("light"),
    DARK("dark");

    companion object {
        fun fromKey(raw: String?): ThemeMode =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: SYSTEM
    }
}

enum class PerformanceMode(val key: String) {
    AUTO("auto"),
    LITE("lite"),
    FULL("full");

    companion object {
        fun fromKey(raw: String?): PerformanceMode =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: AUTO
    }
}

enum class ClassDay(val key: String, val javaDayOfWeek: Int) {
    SUNDAY("SUNDAY", 7),
    MONDAY("MONDAY", 1),
    TUESDAY("TUESDAY", 2),
    WEDNESDAY("WEDNESDAY", 3),
    THURSDAY("THURSDAY", 4),
    FRIDAY("FRIDAY", 5),
    SATURDAY("SATURDAY", 6);

    val isWeekend: Boolean get() = this == FRIDAY || this == SATURDAY

    companion object {
        val classDays: List<ClassDay> = listOf(SUNDAY, MONDAY, TUESDAY, WEDNESDAY, THURSDAY)

        fun fromKey(raw: String?): ClassDay =
            entries.firstOrNull { it.key.equals(raw, ignoreCase = true) } ?: SUNDAY

        fun fromCalendarDay(calendarDay: Int): ClassDay = when (calendarDay) {
            java.util.Calendar.SUNDAY -> SUNDAY
            java.util.Calendar.MONDAY -> MONDAY
            java.util.Calendar.TUESDAY -> TUESDAY
            java.util.Calendar.WEDNESDAY -> WEDNESDAY
            java.util.Calendar.THURSDAY -> THURSDAY
            java.util.Calendar.FRIDAY -> FRIDAY
            else -> SATURDAY
        }
    }
}

enum class ClassStatus {
    LIVE,
    UPCOMING,
    FINISHED
}

enum class AppTab(val route: String) {
    HOME("home"),
    ROUTINE("routine"),
    CALENDAR("calendar"),
    EXAMS("exams"),
    NOTICES("notices"),
    ADMIN("admin")
}

@Immutable
sealed class UiState<out T> {
    @Immutable
    data object Loading : UiState<Nothing>()
    @Immutable
    data class Success<T>(val data: T) : UiState<T>()
    @Immutable
    data class Error(val message: String) : UiState<Nothing>()
}

@Immutable
data class TeacherMeta(
    val name: String,
    val code: String
)

@Immutable
data class SubjectMeta(
    val name: String,
    val colorHex: String,
    val defaultCode: String = ""
)

@Immutable
data class GradientSwatch(
    val id: Int,
    val nameEn: String,
    val nameBn: String,
    val primaryHex: String,
    val secondaryHex: String
) {
    val primaryColor: Color get() = parseHexColor(primaryHex, Color(0xFF0F766E))
    val secondaryColor: Color get() = parseHexColor(secondaryHex, Color(0xFF0284C7))
}

@Immutable
data class UserPreferences(
    val language: AppLanguage = AppLanguage.EN,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val performanceMode: PerformanceMode = PerformanceMode.AUTO,
    val swatchIndex: Int = 0,
    val customColorHex: String? = null,
    val notificationsEnabled: Boolean = false,
    val uiScale: Float = 1.0f,
    val selectedDepartmentId: String? = null,
    val selectedTeacherId: String? = null,
    val selectedTeacherName: String? = null,
    val selectedTeacherAbbr: String? = null,
    val setupCompleted: Boolean = false
)

@Immutable
@Keep
@IgnoreExtraProperties
data class DepartmentEntry(
    @DocumentId val id: String = "",
    val scope: String = "public",
    val nameEn: String = "",
    val nameBn: String = "",
    val active: Boolean = true,
    val displayOrder: Int = 0,
    val routineReviewed: Boolean? = null,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    /**
     * True once an admin has explicitly confirmed this department's routine.
     * For legacy cloud docs created before this field existed, Land Resources &
     * Geoinformatics default to unreviewed until confirmed by an admin.
     */
    val effectiveRoutineReviewed: Boolean
        get() = routineReviewed ?: (
            id != DefaultScheduleData.LAND_RESOURCES_DEPARTMENT_ID &&
                id != DefaultScheduleData.GEOINFORMATICS_DEPARTMENT_ID
            )

    fun displayLabel(includeBengali: Boolean = true): String {
        val en = nameEn.trim()
        val bn = nameBn.trim()
        return if (includeBengali && bn.isNotEmpty() && !bn.equals(en, ignoreCase = true)) {
            "$en ($bn)"
        } else en
    }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class TeacherEntry(
    @DocumentId val id: String = "",
    val scope: String = "public",
    val departmentId: String = DefaultScheduleData.DEFAULT_DEPARTMENT_ID,
    val name: String = "",
    val abbreviation: String = "",
    val active: Boolean = true,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val displayLabel: String
        get() = if (abbreviation.isNotBlank()) "$name ($abbreviation)" else name

    val identityKey: String
        get() {
            val cleanName = name.trim().lowercase()
            val cleanAbbr = abbreviation.trim().uppercase()
            return if (cleanAbbr.isNotEmpty()) "$cleanName|$cleanAbbr" else cleanName
        }

    companion object {
        /** Deduplicates active teachers across departments by full name + abbreviation. */
        fun deduplicateActive(teachers: List<TeacherEntry>): List<TeacherEntry> {
            val seen = LinkedHashMap<String, TeacherEntry>()
            teachers
                .filter { it.active && it.name.isNotBlank() }
                .sortedWith(compareBy<TeacherEntry> { it.name.lowercase() }.thenBy { it.abbreviation.lowercase() })
                .forEach { t ->
                    seen.putIfAbsent(t.identityKey, t)
                }
            return seen.values.toList()
        }

        /**
         * Resolves a persisted teacher selection safely across offline bundled IDs and
         * Firestore cloud document IDs: matches by exact active ID first, then falls back
         * to normalized full name + abbreviation (`identityKey`), then abbreviation/name.
         */
        fun findSaved(
            teachers: List<TeacherEntry>,
            savedId: String?,
            savedName: String? = null,
            savedAbbr: String? = null
        ): TeacherEntry? {
            val activeList = teachers.filter { it.active && it.name.isNotBlank() }
            val cleanId = savedId?.trim()?.takeIf { it.isNotEmpty() }
            val cleanName = savedName?.trim()?.takeIf { it.isNotEmpty() }
            val cleanAbbr = savedAbbr?.trim()?.takeIf { it.isNotEmpty() }
            if (cleanId == null && cleanName == null && cleanAbbr == null) return null

            if (cleanId != null) {
                activeList.firstOrNull { it.id == cleanId }?.let { return it }
            }
            if (cleanName != null && cleanAbbr != null) {
                val targetKey = "${cleanName.lowercase()}|${cleanAbbr.uppercase()}"
                activeList.firstOrNull { it.identityKey == targetKey }?.let { return it }
            }
            if (cleanName != null) {
                activeList.firstOrNull { it.name.trim().equals(cleanName, ignoreCase = true) }?.let { return it }
            }
            if (cleanAbbr != null) {
                activeList.firstOrNull { it.abbreviation.trim().equals(cleanAbbr, ignoreCase = true) }?.let { return it }
            }
            return null
        }
    }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class RoutineEntry(
    @DocumentId val id: String = "",
    val scope: String = "public",
    val departmentId: String = DefaultScheduleData.DEFAULT_DEPARTMENT_ID,
    val semester: String = DefaultScheduleData.SEMESTER_EN,
    val dayOfWeek: String = "SUNDAY",
    val startPeriod: Int = 1,
    val endPeriod: Int = 1,
    val startTime: String = "08:00",
    val endTime: String = "08:45",
    val subject: String = "",
    val subjectCode: String = "",
    val subjectColorHex: String = "#0D9488",
    val teacher: String = "",
    val teacherCode: String = "",
    val room: String = "",
    val note: String? = null,
    val freePeriod: Boolean = false,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
) {
    val isCombined: Boolean get() = endPeriod > startPeriod
    val periodCount: Int get() = (endPeriod - startPeriod + 1).coerceAtLeast(1)
    val durationMinutes: Int get() = periodCount * 45

    fun matchesTeacher(selected: TeacherEntry): Boolean {
        if (freePeriod) return false
        val entryCode = teacherCode.trim()
        val entryName = teacher.trim()
        val targetCode = selected.abbreviation.trim()
        val targetName = selected.name.trim()
        if (targetCode.isNotEmpty() && entryCode.equals(targetCode, ignoreCase = true)) return true
        if (targetName.isNotEmpty() && entryName.equals(targetName, ignoreCase = true)) return true
        if (targetCode.isNotEmpty() && entryName.equals(targetCode, ignoreCase = true)) return true
        if (targetName.isNotEmpty() && entryCode.equals(targetName, ignoreCase = true)) return true
        return false
    }
}

@Immutable
@Keep
@IgnoreExtraProperties
data class ExamEntry(
    @DocumentId val id: String = "",
    val scope: String = "public",
    val departmentId: String = DefaultScheduleData.DEFAULT_DEPARTMENT_ID,
    val subject: String = "",
    val subjectCode: String = "",
    val subjectColorHex: String = "#0D9488",
    val dateIso: String = "2026-12-13",
    val startTime: String = "09:00",
    val endTime: String = "10:00",
    val room: String? = null,
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
@Keep
@IgnoreExtraProperties
data class NoticeEntry(
    @DocumentId val id: String = "",
    val scope: String = "public",
    val departmentId: String = DefaultScheduleData.DEFAULT_DEPARTMENT_ID,
    val title: String = "",
    val body: String = "",
    val publishedDateIso: String = "2026-10-11",
    val pinned: Boolean = false,
    val imageUrl: String? = null,
    val authorName: String = "RGSI Admin",
    val updatedBy: String = "",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Immutable
data class SyncSnapshot<T>(
    val items: List<T>,
    val isFromCache: Boolean,
    val isFromCloud: Boolean
)

fun parseHexColor(hex: String?, fallback: Color = Color(0xFF0D9488)): Color {
    if (hex.isNullOrBlank()) return fallback
    val cleaned = hex.trim().removePrefix("#")
    if (cleaned.length != 6) return fallback
    return try {
        Color(("FF$cleaned").toLong(16))
    } catch (_: NumberFormatException) {
        fallback
    }
}
