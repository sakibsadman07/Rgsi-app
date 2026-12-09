package com.example.data

/**
 * Pure per-department merge helpers combining Firestore cloud documents with bundled
 * defaults so partially populated cloud collections (for example, when only one
 * department or one department's routine exists in Firestore) never hide the remaining
 * departments, teachers, or routines after signing in.
 */
object CloudDataMerger {

    fun mergeDepartments(
        cloudDocs: List<DepartmentEntry>,
        bundledDefaults: List<DepartmentEntry> = DefaultScheduleData.defaultDepartments
    ): List<DepartmentEntry> {
        val cloudById = cloudDocs.associateBy { it.id }
        val bundledIds = bundledDefaults.mapTo(LinkedHashSet()) { it.id }
        val mergedBundled = bundledDefaults.map { bundled -> cloudById[bundled.id] ?: bundled }
        val extraCloud = cloudDocs.filter { it.id !in bundledIds }
        return (mergedBundled + extraCloud).sortedWith(
            compareBy<DepartmentEntry> { it.displayOrder }
                .thenBy { it.nameEn.lowercase() }
        )
    }

    fun mergeTeachers(
        cloudDocs: List<TeacherEntry>,
        bundledDefaults: List<TeacherEntry> = DefaultScheduleData.defaultTeachers
    ): List<TeacherEntry> {
        val cloudDeptIds = cloudDocs.mapTo(HashSet()) { it.departmentId }
        val fallback = bundledDefaults.filter { it.departmentId !in cloudDeptIds }
        return (cloudDocs + fallback).sortedWith(
            compareBy<TeacherEntry> { it.name.lowercase() }
                .thenBy { it.abbreviation.lowercase() }
        )
    }

    fun mergeRoutineEntries(
        cloudDocs: List<RoutineEntry>,
        bundledDepartments: List<DepartmentEntry> = DefaultScheduleData.defaultDepartments,
        bundledLookup: (String) -> List<RoutineEntry> = DefaultScheduleData::bundledRoutineForDepartment
    ): List<RoutineEntry> {
        val cloudDeptIds = cloudDocs.mapTo(HashSet()) { it.departmentId }
        val fallback = bundledDepartments
            .asSequence()
            .filter { it.id !in cloudDeptIds }
            .flatMap { bundledLookup(it.id).asSequence() }
            .toList()
        return (cloudDocs + fallback).sortedWith(
            compareBy<RoutineEntry> { ClassDay.fromKey(it.dayOfWeek).ordinal }
                .thenBy { it.startPeriod }
                .thenBy { it.startTime }
        )
    }

    fun mergeExams(
        cloudDocs: List<ExamEntry>,
        bundledDefaults: List<ExamEntry> = DefaultScheduleData.examEntries
    ): List<ExamEntry> {
        val hasDefaultDeptInCloud = cloudDocs.any {
            it.departmentId == DefaultScheduleData.DEFAULT_DEPARTMENT_ID
        }
        val combined = if (hasDefaultDeptInCloud) cloudDocs else cloudDocs + bundledDefaults
        return combined.sortedWith(
            compareBy<ExamEntry> { it.dateIso }
                .thenBy { it.startTime }
        )
    }

    fun mergeNotices(
        cloudDocs: List<NoticeEntry>,
        bundledDefaults: List<NoticeEntry> = DefaultScheduleData.initialNotices
    ): List<NoticeEntry> {
        val hasDefaultDeptInCloud = cloudDocs.any {
            it.departmentId == DefaultScheduleData.DEFAULT_DEPARTMENT_ID
        }
        val combined = if (hasDefaultDeptInCloud) cloudDocs else cloudDocs + bundledDefaults
        return combined.sortedWith(
            compareByDescending<NoticeEntry> { it.pinned }
                .thenByDescending { it.publishedDateIso }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        )
    }
}
