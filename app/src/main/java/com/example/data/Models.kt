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
    val setupCompleted: Boolean = false,
    val winterThemeEnabled: Boolean = true,
    val ramadanConfig: com.example.ui.theme.RamadanConfig = com.example.ui.theme.RamadanConfig()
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
     * True by default once bundled or confirmed by an admin; false only if explicitly
     * marked by an admin via Mark review needed.
     */
    val effectiveRoutineReviewed: Boolean
        get() = routineReviewed ?: true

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

    /**
     * Resolves the teacher's full name for display:
     * 1) Prefers [teacher] when it holds a real full name (not just duplicating [teacherCode]).
     * 2) Otherwise matches [teacherCode]/[teacher] against [teachers] (same department first).
     * 3) Falls back to whichever field is non-blank.
     */
    fun resolveTeacherFullName(
        teachers: List<TeacherEntry> = DefaultScheduleData.defaultTeachers
    ): String? {
        val rawName = teacher.trim()
        val rawCode = teacherCode.trim()
        if (rawName.isNotEmpty() && !rawName.equals(rawCode, ignoreCase = true)) {
            return rawName
        }
        val lookupKey = rawCode.ifBlank { rawName }
        if (lookupKey.isNotEmpty()) {
            val active = teachers.filter { it.name.isNotBlank() }
            val matched = active.firstOrNull {
                it.departmentId == departmentId && (
                    it.abbreviation.trim().equals(lookupKey, ignoreCase = true) ||
                        it.name.trim().equals(lookupKey, ignoreCase = true)
                    )
            } ?: active.firstOrNull {
                it.abbreviation.trim().equals(lookupKey, ignoreCase = true) ||
                    it.name.trim().equals(lookupKey, ignoreCase = true)
            }
            if (matched != null) return matched.name.trim()
        }
        return rawName.ifBlank { rawCode }.takeIf { it.isNotEmpty() }
    }

    /** Normalized key matching identical class slots across departments (ignores id & departmentId). */
    val sharedSlotKey: String
        get() = listOf(
            dayOfWeek.trim().uppercase(),
            startPeriod.toString(),
            endPeriod.toString(),
            startTime.trim(),
            endTime.trim(),
            freePeriod.toString(),
            subject.trim().lowercase(),
            subjectCode.trim().lowercase(),
            teacherCode.trim().uppercase(),
            teacher.trim().lowercase(),
            room.trim().lowercase()
        ).joinToString("|")
}

/**
 * Represents a deduplicated routine slot for Teacher View and Admin Shared LPG View.
 * Only Photogrammetry + Land Resources + Geoinformatics combined classes get the "LPG" label.
 */
@Immutable
data class MergedRoutineClass(
    val key: String,
    val representative: RoutineEntry,
    val entries: List<RoutineEntry>,
    val departmentIds: List<String>
) {
    /** True ONLY when all three LPG departments share this exact class slot. */
    val isLpgCombined: Boolean
        get() = departmentIds.size == DefaultScheduleData.lpgDepartmentIds.size &&
            departmentIds.containsAll(DefaultScheduleData.lpgDepartmentIds)

    fun primaryDepartmentLabel(
        departmentNameById: Map<String, String>,
        fallbackUnknown: String
    ): String {
        if (isLpgCombined) return DefaultScheduleData.LPG_LABEL
        val names = departmentIds.mapNotNull { id ->
            departmentNameById[id]?.takeIf(String::isNotBlank)
        }
        return if (names.isEmpty()) fallbackUnknown else names.joinToString(" · ")
    }

    fun expandedDepartmentNames(departmentNameById: Map<String, String>): String {
        if (isLpgCombined) {
            return DefaultScheduleData.lpgDepartmentIds.joinToString(" · ") { id ->
                departmentNameById[id]?.takeIf(String::isNotBlank) ?: when (id) {
                    DefaultScheduleData.DEFAULT_DEPARTMENT_ID -> "Photogrammetry"
                    DefaultScheduleData.LAND_RESOURCES_DEPARTMENT_ID -> "Land Resources"
                    DefaultScheduleData.GEOINFORMATICS_DEPARTMENT_ID -> "Geoinformatics"
                    else -> id
                }
            }
        }
        return departmentIds.mapNotNull { id ->
            departmentNameById[id]?.takeIf(String::isNotBlank)
        }.joinToString(" · ")
    }
}

/**
 * Deduplicates matching class slots strictly among the three LPG departments
 * (Photogrammetry, Land Resources, Geoinformatics). Non-LPG departments (e.g. Surveying)
 * are never merged into LPG.
 */
fun mergeLpgRoutineEntries(entries: List<RoutineEntry>): List<MergedRoutineClass> {
    val result = mutableListOf<MergedRoutineClass>()
    val lpgBuckets = LinkedHashMap<String, MutableList<MutableList<RoutineEntry>>>()

    entries.forEach { entry ->
        if (entry.departmentId in DefaultScheduleData.lpgDepartmentIdSet) {
            val slotBuckets = lpgBuckets.getOrPut(entry.sharedSlotKey) { mutableListOf() }
            val target = slotBuckets.firstOrNull { bucket ->
                bucket.none { it.departmentId == entry.departmentId }
            }
            if (target != null) {
                target.add(entry)
            } else {
                slotBuckets.add(mutableListOf(entry))
            }
        } else {
            val stableId = entry.id.ifBlank { "${entry.departmentId}_${entry.sharedSlotKey}" }
            result.add(
                MergedRoutineClass(
                    key = "single_$stableId",
                    representative = entry,
                    entries = listOf(entry),
                    departmentIds = listOf(entry.departmentId)
                )
            )
        }
    }

    lpgBuckets.forEach { (_, buckets) ->
        buckets.forEachIndexed { idx, group ->
            val ordered = group.sortedBy {
                DefaultScheduleData.lpgDepartmentIds.indexOf(it.departmentId).takeIf { i -> i >= 0 } ?: 99
            }
            val deptIds = ordered.map { it.departmentId }.distinct()
            val rep = ordered.first()
            val stableKey = if (deptIds.size > 1) {
                "lpg_${rep.dayOfWeek}_${rep.startPeriod}_${rep.endPeriod}_${rep.id.ifBlank { idx.toString() }}_${deptIds.joinToString("_")}"
            } else {
                "single_${rep.id.ifBlank { "${rep.departmentId}_${rep.sharedSlotKey}_$idx" }}"
            }
            result.add(
                MergedRoutineClass(
                    key = stableKey,
                    representative = rep,
                    entries = ordered,
                    departmentIds = deptIds
                )
            )
        }
    }

    return result.sortedWith(
        compareBy<MergedRoutineClass> { ClassDay.fromKey(it.representative.dayOfWeek).ordinal }
            .thenBy { it.representative.startPeriod }
            .thenBy { it.representative.startTime }
            .thenBy { if (it.isLpgCombined) 0 else 1 }
            .thenBy { it.departmentIds.firstOrNull().orEmpty() }
    )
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
    val isFromCloud: Boolean,
    val cloudIds: Set<String> = emptySet()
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
