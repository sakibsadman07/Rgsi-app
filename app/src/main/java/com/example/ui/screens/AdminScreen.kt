package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.ClassDay
import com.example.data.DefaultScheduleData
import com.example.data.DepartmentEntry
import com.example.data.ExamEntry
import com.example.data.MergedRoutineClass
import com.example.data.NoticeEntry
import com.example.data.RoutineEntry
import com.example.data.SyncSnapshot
import com.example.data.TeacherEntry
import com.example.data.UiState
import com.example.data.mergeLpgRoutineEntries
import com.example.data.parseHexColor
import com.example.ui.components.AdminReviewNeededPill
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.StatusWarnBg
import com.example.ui.theme.StatusWarnBgDark
import com.example.ui.theme.StatusWarnFg
import com.example.ui.theme.StatusWarnFgDark
import com.example.util.AppStrings
import com.example.util.LocaleUtils

@Composable
fun AdminScreen(
    departmentsState: UiState<SyncSnapshot<DepartmentEntry>>,
    teachersState: UiState<SyncSnapshot<TeacherEntry>>,
    routineState: UiState<SyncSnapshot<RoutineEntry>>,
    examsState: UiState<SyncSnapshot<ExamEntry>>,
    noticesState: UiState<SyncSnapshot<NoticeEntry>>,
    initialDepartmentId: String,
    isMutating: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onSeedDefaults: () -> Unit,
    onSaveDepartment: (DepartmentEntry, Boolean, () -> Unit) -> Unit,
    onToggleDepartmentActive: (String, Boolean) -> Unit,
    onSetDepartmentRoutineReviewed: (DepartmentEntry, Boolean, Boolean) -> Unit,
    onUpdateDepartmentOrder: (String, Int) -> Unit,
    onDeleteDepartment: (String) -> Unit,
    onSaveTeacher: (TeacherEntry, Boolean, () -> Unit) -> Unit,
    onDeleteTeacher: (String) -> Unit,
    onSaveRoutine: (RoutineEntry, Boolean, () -> Unit) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onSaveSharedLpgRoutine: (RoutineEntry, List<RoutineEntry>, String?, () -> Unit) -> Unit,
    onDeleteSharedLpgRoutine: (List<String>) -> Unit,
    onSetLpgDepartmentsRoutineReviewed: (List<DepartmentEntry>, Boolean, Set<String>) -> Unit,
    onSaveExam: (ExamEntry, Boolean, () -> Unit) -> Unit,
    onDeleteExam: (String) -> Unit,
    onSaveNotice: (NoticeEntry, Boolean, () -> Unit) -> Unit,
    onToggleNoticePin: (String, Boolean) -> Unit,
    onDeleteNotice: (String) -> Unit,
    ramadanConfig: com.example.ui.theme.RamadanConfig = com.example.ui.theme.RamadanConfig(),
    onSaveRamadanConfig: (com.example.ui.theme.RamadanConfig) -> Unit = {}
) {
    BackHandler(onBack = onBack)

    // 0 = Routine, 1 = Exams, 2 = Notices, 3 = Teachers, 4 = Departments, 5 = Theme / Ramadan
    var sectionIndex by remember { mutableIntStateOf(0) }
    var editingRoutine by remember { mutableStateOf<Pair<RoutineEntry?, Boolean>?>(null) }
    var editingSharedLpgRoutine by remember { mutableStateOf<Pair<MergedRoutineClass?, Boolean>?>(null) }
    var editingExam by remember { mutableStateOf<Pair<ExamEntry?, Boolean>?>(null) }
    var editingNotice by remember { mutableStateOf<Pair<NoticeEntry?, Boolean>?>(null) }
    var editingTeacher by remember { mutableStateOf<Pair<TeacherEntry?, Boolean>?>(null) }
    var editingDepartment by remember { mutableStateOf<Pair<DepartmentEntry?, Boolean>?>(null) }

    val deptSnap = (departmentsState as? UiState.Success)?.data
    val teacherSnap = (teachersState as? UiState.Success)?.data
    val routineSnap = (routineState as? UiState.Success)?.data
    val examsSnap = (examsState as? UiState.Success)?.data
    val noticesSnap = (noticesState as? UiState.Success)?.data

    val allDepartments = remember(deptSnap) {
        (deptSnap?.items?.takeIf { it.isNotEmpty() } ?: DefaultScheduleData.defaultDepartments)
            .sortedWith(compareBy<DepartmentEntry> { it.displayOrder }.thenBy { it.nameEn.lowercase() })
    }
    val allTeachers = remember(teacherSnap) {
        teacherSnap?.items.orEmpty().sortedBy { it.name.lowercase() }
    }

    var activeDeptFilterId by remember(initialDepartmentId) {
        mutableStateOf(
            initialDepartmentId.takeIf { id -> allDepartments.any { it.id == id } }
                ?: allDepartments.firstOrNull()?.id
                ?: DefaultScheduleData.DEFAULT_DEPARTMENT_ID
        )
    }

    LaunchedEffect(allDepartments, sectionIndex) {
        val isLpgSelected = activeDeptFilterId == DefaultScheduleData.LPG_SHARED_FILTER_ID
        if (isLpgSelected && sectionIndex != 0 && allDepartments.isNotEmpty()) {
            activeDeptFilterId = allDepartments.first().id
        } else if (!isLpgSelected && allDepartments.isNotEmpty() && allDepartments.none { it.id == activeDeptFilterId }) {
            activeDeptFilterId = allDepartments.first().id
        }
    }

    val chipColors = FilterChipDefaults.filterChipColors(
        containerColor = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
        labelColor = MaterialTheme.colorScheme.onSurface,
        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_screen")
    ) {
        if (isMutating) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Header + Seed button
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.adminTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Text(
                        text = strings.adminSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onSeedDefaults,
                    enabled = !isMutating,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                    modifier = Modifier.testTag("admin_seed_defaults_button")
                ) {
                    Icon(Icons.Filled.CloudUpload, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(strings.seedDefaults, style = MaterialTheme.typography.labelMedium)
                }
            }

            // Scrollable 5-tab bar + Add button
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item {
                        FilterChip(
                            selected = sectionIndex == 0,
                            onClick = { sectionIndex = 0 },
                            label = { Text(strings.tabRoutine) },
                            colors = chipColors,
                            modifier = Modifier.testTag("admin_tab_routine")
                        )
                    }
                    item {
                        FilterChip(
                            selected = sectionIndex == 1,
                            onClick = { sectionIndex = 1 },
                            label = { Text(strings.tabExams) },
                            colors = chipColors,
                            modifier = Modifier.testTag("admin_tab_exams")
                        )
                    }
                    item {
                        FilterChip(
                            selected = sectionIndex == 2,
                            onClick = { sectionIndex = 2 },
                            label = { Text(strings.tabNotices) },
                            colors = chipColors,
                            modifier = Modifier.testTag("admin_tab_notices")
                        )
                    }
                    item {
                        FilterChip(
                            selected = sectionIndex == 3,
                            onClick = { sectionIndex = 3 },
                            label = { Text(strings.tabTeachers) },
                            colors = chipColors,
                            modifier = Modifier.testTag("admin_tab_teachers")
                        )
                    }
                    item {
                        FilterChip(
                            selected = sectionIndex == 4,
                            onClick = { sectionIndex = 4 },
                            label = { Text(strings.tabDepartments) },
                            colors = chipColors,
                            modifier = Modifier.testTag("admin_tab_departments")
                        )
                    }
                    item {
                        FilterChip(
                            selected = sectionIndex == 5,
                            onClick = { sectionIndex = 5 },
                            label = { Text(strings.adminTabTheme) },
                            colors = chipColors,
                            modifier = Modifier.testTag("admin_tab_theme")
                        )
                    }
                }

                if (sectionIndex != 5) {
                    Button(
                        onClick = {
                            when (sectionIndex) {
                                0 -> if (activeDeptFilterId == DefaultScheduleData.LPG_SHARED_FILTER_ID) {
                                    editingSharedLpgRoutine = null to false
                                } else {
                                    editingRoutine = null to false
                                }
                                1 -> editingExam = null to false
                                2 -> editingNotice = null to false
                                3 -> editingTeacher = null to false
                                else -> editingDepartment = null to false
                            }
                        },
                        enabled = !isMutating,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("admin_add_button")
                    ) {
                        Icon(Icons.Filled.Add, contentDescription = strings.add, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(strings.add, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }

            // Department scope filter bar for Routine / Exams / Notices / Teachers
            if (sectionIndex in 0..3) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = strings.adminFilterDeptLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (sectionIndex == 0) {
                            item(key = "adm_dept_chip_lpg_shared") {
                                val lpgAnyNeedsReview = allDepartments
                                    .filter { it.id in DefaultScheduleData.lpgDepartmentIdSet }
                                    .any { !it.effectiveRoutineReviewed }
                                FilterChip(
                                    selected = activeDeptFilterId == DefaultScheduleData.LPG_SHARED_FILTER_ID,
                                    onClick = { activeDeptFilterId = DefaultScheduleData.LPG_SHARED_FILTER_ID },
                                    leadingIcon = if (lpgAnyNeedsReview) {
                                        {
                                            Icon(
                                                imageVector = Icons.Outlined.WarningAmber,
                                                contentDescription = strings.adminReviewNeededBadge,
                                                modifier = Modifier.size(15.dp)
                                            )
                                        }
                                    } else null,
                                    label = {
                                        Text(
                                            text = strings.lpgSharedChipLabel,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold
                                        )
                                    },
                                    colors = FilterChipDefaults.filterChipColors(
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.78f),
                                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                    ),
                                    modifier = Modifier.testTag("admin_filter_dept_lpg_shared")
                                )
                            }
                        }
                        items(allDepartments, key = { "adm_dept_chip_${it.id}" }) { dept ->
                            val chipNeedsReview = sectionIndex == 0 && !dept.effectiveRoutineReviewed
                            FilterChip(
                                selected = activeDeptFilterId == dept.id,
                                onClick = { activeDeptFilterId = dept.id },
                                leadingIcon = if (chipNeedsReview) {
                                    {
                                        Icon(
                                            imageVector = Icons.Outlined.WarningAmber,
                                            contentDescription = strings.adminReviewNeededBadge,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    }
                                } else null,
                                label = {
                                    Text(
                                        text = if (dept.active) dept.nameEn else "${dept.nameEn} (${strings.adminInactiveLabel})",
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                },
                                colors = FilterChipDefaults.filterChipColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f),
                                    selectedContainerColor = MaterialTheme.colorScheme.primary,
                                    selectedLabelColor = MaterialTheme.colorScheme.onPrimary,
                                    selectedLeadingIconColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier.testTag("admin_filter_dept_${dept.id}")
                            )
                        }
                    }
                }
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (sectionIndex) {
                0 -> {
                    val routineCloudIds = routineSnap?.cloudIds.orEmpty()
                    val existingCloudDeptIds = deptSnap?.cloudIds.orEmpty()
                    if (activeDeptFilterId == DefaultScheduleData.LPG_SHARED_FILTER_ID) {
                        val lpgDepts = allDepartments.filter { it.id in DefaultScheduleData.lpgDepartmentIdSet }
                        val deptNameById = allDepartments.associate { it.id to it.nameEn.trim() }
                        val anyNeedsReview = lpgDepts.any { !it.effectiveRoutineReviewed }
                        val mergedLpg = mergeLpgRoutineEntries(
                            routineSnap?.items.orEmpty().filter { it.departmentId in DefaultScheduleData.lpgDepartmentIdSet }
                        )
                        item(key = "adm_lpg_shared_banner") {
                            AdminLpgSharedBannerCard(
                                anyNeedsReview = anyNeedsReview,
                                enabled = !isMutating,
                                strings = strings,
                                onConfirmAll = {
                                    onSetLpgDepartmentsRoutineReviewed(lpgDepts, true, existingCloudDeptIds)
                                }
                            )
                        }
                        if (mergedLpg.isEmpty()) {
                            item(key = "adm_r_lpg_empty") {
                                EmptyStateCard(
                                    title = strings.deptRoutineEmptyTitle,
                                    subtitle = strings.lpgSharedBannerDesc
                                )
                            }
                        } else {
                            items(mergedLpg, key = { "adm_lpg_${it.key}" }) { group ->
                                val entry = group.representative
                                val scopeTag = if (group.isLpgCombined) {
                                    DefaultScheduleData.LPG_LABEL
                                } else {
                                    val names = group.primaryDepartmentLabel(deptNameById, "")
                                    "$names • ${strings.lpgPartialBadge(group.departmentIds.size)}"
                                }
                                val cloudIdsInGroup = group.entries.map { it.id }.filter { it in routineCloudIds }
                                AdminItemRow(
                                    colorHex = DefaultScheduleData.resolveSubjectColorHex(entry.subject, entry.subjectColorHex),
                                    title = if (entry.freePeriod) "${strings.freePeriodLabel} • $scopeTag" else "${entry.subject} • $scopeTag",
                                    subtitle = "${LocaleUtils.dayName(ClassDay.fromKey(entry.dayOfWeek), strings.lang, short = true)} • ${LocaleUtils.periodLabel(entry, strings.lang)} • ${LocaleUtils.formatTimeRange(entry.startTime, entry.endTime, strings.lang)}",
                                    meta = if (entry.freePeriod) "" else "${entry.teacher} (${entry.teacherCode}) • ${strings.room} ${entry.room}",
                                    enabled = !isMutating,
                                    onEdit = { editingSharedLpgRoutine = group to cloudIdsInGroup.isNotEmpty() },
                                    onDelete = if (cloudIdsInGroup.isNotEmpty()) ({ onDeleteSharedLpgRoutine(cloudIdsInGroup) }) else null
                                )
                            }
                        }
                    } else {
                        val items = routineSnap?.items.orEmpty().filter { it.departmentId == activeDeptFilterId }
                        val activeDept = allDepartments.firstOrNull { it.id == activeDeptFilterId }
                        val isDeptCloud = activeDeptFilterId in existingCloudDeptIds
                        if (activeDept != null) {
                            item(key = "adm_r_review_${activeDept.id}") {
                                AdminRoutineReviewCard(
                                    dept = activeDept,
                                    enabled = !isMutating,
                                    strings = strings,
                                    onConfirmRoutine = {
                                        onSetDepartmentRoutineReviewed(activeDept, true, isDeptCloud)
                                    },
                                    onMarkNeedsReview = {
                                        onSetDepartmentRoutineReviewed(activeDept, false, isDeptCloud)
                                    }
                                )
                            }
                        }
                        if (items.isEmpty()) {
                            item(key = "adm_r_empty") {
                                EmptyStateCard(
                                    title = strings.deptRoutineEmptyTitle,
                                    subtitle = strings.adminSubtitle
                                )
                            }
                        } else {
                            items(items, key = { "adm_r_${it.id}" }) { entry ->
                                val isEntryCloud = entry.id in routineCloudIds
                                AdminItemRow(
                                    colorHex = DefaultScheduleData.resolveSubjectColorHex(entry.subject, entry.subjectColorHex),
                                    title = if (entry.freePeriod) strings.freePeriodLabel else entry.subject,
                                    subtitle = "${LocaleUtils.dayName(ClassDay.fromKey(entry.dayOfWeek), strings.lang, short = true)} • ${LocaleUtils.periodLabel(entry, strings.lang)} • ${LocaleUtils.formatTimeRange(entry.startTime, entry.endTime, strings.lang)}",
                                    meta = if (entry.freePeriod) "" else "${entry.teacher} (${entry.teacherCode}) • ${strings.room} ${entry.room}",
                                    enabled = !isMutating,
                                    onEdit = { editingRoutine = entry to isEntryCloud },
                                    onDelete = if (isEntryCloud) ({ onDeleteRoutine(entry.id) }) else null
                                )
                            }
                        }
                    }
                }

                1 -> {
                    val items = examsSnap?.items.orEmpty().filter { it.departmentId == activeDeptFilterId }
                    val examCloudIds = examsSnap?.cloudIds.orEmpty()
                    if (items.isEmpty()) {
                        item(key = "adm_e_empty") {
                            EmptyStateCard(
                                title = strings.deptExamsEmptyTitle,
                                subtitle = strings.adminSubtitle
                            )
                        }
                    } else {
                        items(items, key = { "adm_e_${it.id}" }) { exam ->
                            val isExamCloud = exam.id in examCloudIds
                            AdminItemRow(
                                colorHex = DefaultScheduleData.resolveSubjectColorHex(exam.subject, exam.subjectColorHex),
                                title = "${exam.subject} (${exam.subjectCode})",
                                subtitle = LocaleUtils.formatIsoDate(exam.dateIso, strings.lang, includeDay = true),
                                meta = LocaleUtils.formatTimeRange(exam.startTime, exam.endTime, strings.lang),
                                enabled = !isMutating,
                                onEdit = { editingExam = exam to isExamCloud },
                                onDelete = if (isExamCloud) ({ onDeleteExam(exam.id) }) else null
                            )
                        }
                    }
                }

                2 -> {
                    val items = noticesSnap?.items.orEmpty().filter { it.departmentId == activeDeptFilterId }
                    val noticeCloudIds = noticesSnap?.cloudIds.orEmpty()
                    if (items.isEmpty()) {
                        item(key = "adm_n_empty") {
                            EmptyStateCard(
                                title = strings.deptNoticesEmptyTitle,
                                subtitle = strings.adminSubtitle
                            )
                        }
                    } else {
                        items(items, key = { "adm_n_${it.id}" }) { notice ->
                            val isNoticeCloud = notice.id in noticeCloudIds
                            AdminItemRow(
                                colorHex = if (notice.pinned) "#0F766E" else "#64748B",
                                title = notice.title,
                                subtitle = LocaleUtils.formatIsoDate(notice.publishedDateIso, strings.lang),
                                meta = notice.body,
                                enabled = !isMutating,
                                onEdit = { editingNotice = notice to isNoticeCloud },
                                onDelete = if (isNoticeCloud) ({ onDeleteNotice(notice.id) }) else null,
                                extraAction = if (isNoticeCloud) {
                                    {
                                        IconButton(
                                            onClick = { onToggleNoticePin(notice.id, !notice.pinned) },
                                            enabled = !isMutating
                                        ) {
                                            Icon(
                                                imageVector = if (notice.pinned) Icons.Filled.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = strings.pinned,
                                                tint = if (notice.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                } else null
                            )
                        }
                    }
                }

                3 -> {
                    val items = allTeachers.filter { it.departmentId == activeDeptFilterId }
                    val teacherCloudIds = teacherSnap?.cloudIds.orEmpty()
                    if (items.isEmpty()) {
                        item(key = "adm_t_empty") {
                            EmptyStateCard(
                                title = strings.noTeachersInDept,
                                subtitle = strings.adminSubtitle
                            )
                        }
                    } else {
                        items(items, key = { "adm_t_${it.id}" }) { teacher ->
                            val isTeacherCloud = teacher.id in teacherCloudIds
                            AdminItemRow(
                                colorHex = if (teacher.active) "#0284C7" else "#64748B",
                                title = teacher.displayLabel,
                                subtitle = if (teacher.active) strings.adminActiveLabel else strings.adminInactiveLabel,
                                meta = if (teacher.abbreviation.isNotBlank()) "Code: ${teacher.abbreviation}" else "",
                                enabled = !isMutating,
                                onEdit = { editingTeacher = teacher to isTeacherCloud },
                                onDelete = if (isTeacherCloud) ({ onDeleteTeacher(teacher.id) }) else null
                            )
                        }
                    }
                }

                4 -> {
                    val deptCloudIds = deptSnap?.cloudIds.orEmpty()
                    items(allDepartments, key = { "adm_d_${it.id}" }) { dept ->
                        val isDeptCloud = dept.id in deptCloudIds
                        AdminDepartmentRow(
                            dept = dept,
                            isCloud = isDeptCloud,
                            enabled = !isMutating,
                            strings = strings,
                            onMoveUp = {
                                if (dept.displayOrder > 0) {
                                    onUpdateDepartmentOrder(dept.id, dept.displayOrder - 1)
                                }
                            },
                            onMoveDown = {
                                onUpdateDepartmentOrder(dept.id, dept.displayOrder + 1)
                            },
                            onToggleActive = { next -> onToggleDepartmentActive(dept.id, next) },
                            onEdit = { editingDepartment = dept to isDeptCloud },
                            onDelete = if (isDeptCloud) ({ onDeleteDepartment(dept.id) }) else null
                        )
                    }
                }
                5 -> {
                    item(key = "adm_ramadan_override_card") {
                        AdminRamadanOverrideCard(
                            config = ramadanConfig,
                            strings = strings,
                            onSave = onSaveRamadanConfig
                        )
                    }
                }
            }
            item { Spacer(Modifier.height(28.dp)) }
        }
    }

    editingRoutine?.let { (initial, isCloud) ->
        RoutineEditorDialog(
            initial = initial,
            defaultDepartmentId = activeDeptFilterId,
            departments = allDepartments,
            teachers = allTeachers,
            strings = strings,
            isSaving = isMutating,
            onDismiss = { editingRoutine = null },
            onSave = { updated ->
                onSaveRoutine(updated, isCloud && initial != null) {
                    editingRoutine = null
                }
            }
        )
    }

    editingSharedLpgRoutine?.let { (group, _) ->
        val routineCloudIds = routineSnap?.cloudIds.orEmpty()
        RoutineEditorDialog(
            initial = group?.representative,
            defaultDepartmentId = DefaultScheduleData.DEFAULT_DEPARTMENT_ID,
            departments = allDepartments,
            teachers = allTeachers,
            strings = strings,
            isSaving = isMutating,
            isSharedLpgMode = true,
            onDismiss = { editingSharedLpgRoutine = null },
            onSave = { updated ->
                val existingCloud = group?.entries
                    ?.filter { it.id in routineCloudIds }
                    .orEmpty()
                onSaveSharedLpgRoutine(updated, existingCloud, group?.representative?.sharedSlotKey) {
                    editingSharedLpgRoutine = null
                }
            }
        )
    }

    editingExam?.let { (initial, isCloud) ->
        ExamEditorDialog(
            initial = initial,
            defaultDepartmentId = activeDeptFilterId,
            departments = allDepartments,
            strings = strings,
            isSaving = isMutating,
            onDismiss = { editingExam = null },
            onSave = { updated ->
                onSaveExam(updated, isCloud && initial != null) {
                    editingExam = null
                }
            }
        )
    }

    editingNotice?.let { (initial, isCloud) ->
        NoticeEditorDialog(
            initial = initial,
            defaultDepartmentId = activeDeptFilterId,
            departments = allDepartments,
            strings = strings,
            isSaving = isMutating,
            onDismiss = { editingNotice = null },
            onSave = { updated ->
                onSaveNotice(updated, isCloud && initial != null) {
                    editingNotice = null
                }
            }
        )
    }

    editingTeacher?.let { (initial, isCloud) ->
        TeacherEditorDialog(
            initial = initial,
            defaultDepartmentId = activeDeptFilterId,
            departments = allDepartments,
            strings = strings,
            isSaving = isMutating,
            onDismiss = { editingTeacher = null },
            onSave = { updated ->
                onSaveTeacher(updated, isCloud && initial != null) {
                    editingTeacher = null
                }
            }
        )
    }

    editingDepartment?.let { (initial, isCloud) ->
        val nextOrder = (allDepartments.maxOfOrNull { it.displayOrder } ?: 0) + 1
        DepartmentEditorDialog(
            initial = initial,
            defaultOrder = nextOrder,
            strings = strings,
            isSaving = isMutating,
            onDismiss = { editingDepartment = null },
            onSave = { updated ->
                onSaveDepartment(updated, isCloud && initial != null) {
                    editingDepartment = null
                }
            }
        )
    }
}

@Composable
private fun AdminDepartmentRow(
    dept: DepartmentEntry,
    isCloud: Boolean,
    enabled: Boolean,
    strings: AppStrings,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onToggleActive: (Boolean) -> Unit,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_dept_row_${dept.id}"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(parseHexColor(if (dept.active) "#0F766E" else "#64748B"))
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = dept.nameEn,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (dept.nameBn.isNotBlank()) {
                        Text(
                            text = dept.nameBn,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Text(
                        text = "${strings.adminDisplayOrderLabel}: ${dept.displayOrder} • ${if (dept.active) strings.adminActiveLabel else strings.adminInactiveLabel}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (!dept.effectiveRoutineReviewed) {
                        Spacer(Modifier.height(4.dp))
                        AdminReviewNeededPill(label = strings.adminReviewNeededBadge)
                    }
                }
                if (isCloud) {
                    Switch(
                        checked = dept.active,
                        onCheckedChange = onToggleActive,
                        enabled = enabled
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (isCloud) {
                    IconButton(onClick = onMoveUp, enabled = enabled && dept.displayOrder > 0) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowUpward,
                            contentDescription = "Move up",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(onClick = onMoveDown, enabled = enabled) {
                        Icon(
                            imageVector = Icons.Outlined.ArrowDownward,
                            contentDescription = "Move down",
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                IconButton(onClick = onEdit, enabled = enabled) {
                    Icon(
                        imageVector = Icons.Outlined.Edit,
                        contentDescription = strings.edit,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (onDelete != null) {
                    IconButton(onClick = onDelete, enabled = enabled) {
                        Icon(
                            imageVector = Icons.Outlined.Delete,
                            contentDescription = strings.delete,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminItemRow(
    colorHex: String,
    title: String,
    subtitle: String,
    meta: String,
    enabled: Boolean,
    onEdit: () -> Unit,
    onDelete: (() -> Unit)?,
    extraAction: (@Composable () -> Unit)? = null
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .clip(CircleShape)
                    .background(parseHexColor(colorHex))
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (meta.isNotBlank()) {
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
            extraAction?.invoke()
            IconButton(onClick = onEdit, enabled = enabled) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = "Edit",
                    modifier = Modifier.size(20.dp)
                )
            }
            if (onDelete != null) {
                IconButton(onClick = onDelete, enabled = enabled) {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = "Delete",
                        tint = MaterialTheme.colorScheme.error,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AdminRoutineReviewCard(
    dept: DepartmentEntry,
    enabled: Boolean,
    strings: AppStrings,
    onConfirmRoutine: () -> Unit,
    onMarkNeedsReview: () -> Unit
) {
    val isDark = LocalAccentGradient.current.isDark
    val reviewed = dept.effectiveRoutineReviewed
    if (!reviewed) {
        val bg = if (isDark) StatusWarnBgDark else StatusWarnBg
        val fg = if (isDark) StatusWarnFgDark else StatusWarnFg
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_routine_review_card_${dept.id}"),
            shape = RoundedCornerShape(14.dp),
            color = bg,
            border = BorderStroke(1.dp, fg.copy(alpha = if (isDark) 0.55f else 0.40f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.WarningAmber,
                        contentDescription = strings.adminReviewNeededBadge,
                        tint = fg,
                        modifier = Modifier
                            .padding(top = 1.dp)
                            .size(18.dp)
                    )
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Text(
                            text = "${dept.nameEn} • ${strings.adminReviewNeededBadge}",
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Bold,
                            color = fg
                        )
                        Text(
                            text = strings.adminReviewBannerDesc,
                            style = MaterialTheme.typography.bodySmall,
                            color = fg.copy(alpha = 0.9f)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onConfirmRoutine,
                        enabled = enabled,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("admin_confirm_routine_btn_${dept.id}")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.adminConfirmRoutineBtn, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    } else {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .testTag("admin_routine_confirmed_card_${dept.id}"),
            shape = RoundedCornerShape(12.dp),
            color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f))
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.CheckCircle,
                    contentDescription = strings.adminRoutineConfirmedBadge,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(17.dp)
                )
                Text(
                    text = "${dept.nameEn} • ${strings.adminRoutineConfirmedBadge}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                OutlinedButton(
                    onClick = onMarkNeedsReview,
                    enabled = enabled,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp),
                    modifier = Modifier.testTag("admin_mark_review_btn_${dept.id}")
                ) {
                    Text(strings.adminMarkNeedsReviewBtn, style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }
}

@Composable
private fun AdminLpgSharedBannerCard(
    anyNeedsReview: Boolean,
    enabled: Boolean,
    strings: AppStrings,
    onConfirmAll: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_lpg_shared_banner"),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.62f),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = strings.lpgSharedBannerTitle,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onPrimaryContainer
            )
            Text(
                text = DefaultScheduleData.LPG_FULL_NAMES,
                style = MaterialTheme.typography.labelMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = strings.lpgSharedBannerDesc,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (anyNeedsReview) {
                    Button(
                        onClick = onConfirmAll,
                        enabled = enabled,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("admin_lpg_confirm_all_btn")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(6.dp))
                        Text(strings.lpgConfirmAllBtn, style = MaterialTheme.typography.labelMedium)
                    }
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CheckCircle,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = strings.lpgAllConfirmedBadge,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AdminRamadanOverrideCard(
    config: com.example.ui.theme.RamadanConfig,
    strings: AppStrings,
    onSave: (com.example.ui.theme.RamadanConfig) -> Unit
) {
    var mode by remember(config) { mutableStateOf(config.mode) }
    var startIso by remember(config) { mutableStateOf(config.startDateIso) }
    var endIso by remember(config) { mutableStateOf(config.endDateIso) }
    var dayOffset by remember(config) { mutableIntStateOf(config.bangladeshDayOffset) }
    var validationError by remember { mutableStateOf(false) }

    val resolution = remember(mode, startIso, endIso, dayOffset) {
        com.example.ui.theme.RamadanCalendar.resolveFromMillis(
            timeMillis = System.currentTimeMillis(),
            config = com.example.ui.theme.RamadanConfig(
                mode = mode,
                startDateIso = startIso.trim(),
                endDateIso = endIso.trim(),
                bangladeshDayOffset = dayOffset
            )
        )
    }
    val sourceText = when (resolution.source) {
        "admin_override" -> strings.ramadanSourceOverride
        "admin_off" -> strings.ramadanSourceOff
        else -> strings.ramadanSourceAuto
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_ramadan_card"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
        border = BorderStroke(0.9.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.NightsStay,
                    contentDescription = strings.ramadanOverrideTitle,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(22.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = strings.ramadanOverrideTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.ramadanOverrideDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (resolution.isActive) strings.ramadanStatusActive else strings.ramadanStatusInactive,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = if (resolution.isActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = sourceText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = mode == com.example.ui.theme.RamadanOverrideMode.AUTO,
                    onClick = {
                        mode = com.example.ui.theme.RamadanOverrideMode.AUTO
                        validationError = false
                    },
                    label = { Text(strings.ramadanModeAuto) },
                    modifier = Modifier.testTag("ramadan_mode_auto")
                )
                FilterChip(
                    selected = mode == com.example.ui.theme.RamadanOverrideMode.CUSTOM_RANGE,
                    onClick = {
                        mode = com.example.ui.theme.RamadanOverrideMode.CUSTOM_RANGE
                        validationError = false
                    },
                    label = { Text(strings.ramadanModeCustom) },
                    modifier = Modifier.testTag("ramadan_mode_custom")
                )
                FilterChip(
                    selected = mode == com.example.ui.theme.RamadanOverrideMode.OFF,
                    onClick = {
                        mode = com.example.ui.theme.RamadanOverrideMode.OFF
                        validationError = false
                    },
                    label = { Text(strings.ramadanModeOff) },
                    modifier = Modifier.testTag("ramadan_mode_off")
                )
            }

            when (mode) {
                com.example.ui.theme.RamadanOverrideMode.AUTO -> {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            text = strings.ramadanOffsetLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            listOf(-1, 0, 1, 2).forEach { offset ->
                                FilterChip(
                                    selected = dayOffset == offset,
                                    onClick = { dayOffset = offset },
                                    label = {
                                        val label = if (offset > 0) "+$offset" else offset.toString()
                                        Text(LocaleUtils.localizeDigits(label, strings.lang))
                                    },
                                    modifier = Modifier.testTag("ramadan_offset_$offset")
                                )
                            }
                        }
                    }
                }
                com.example.ui.theme.RamadanOverrideMode.CUSTOM_RANGE -> {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = startIso,
                            onValueChange = {
                                startIso = it
                                validationError = false
                            },
                            label = { Text(strings.ramadanStartDateLabel) },
                            placeholder = { Text("2026-02-19") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ramadan_start_input")
                        )
                        OutlinedTextField(
                            value = endIso,
                            onValueChange = {
                                endIso = it
                                validationError = false
                            },
                            label = { Text(strings.ramadanEndDateLabel) },
                            placeholder = { Text("2026-03-20") },
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("ramadan_end_input")
                        )
                        if (validationError) {
                            Text(
                                text = strings.ramadanInvalidRange,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
                com.example.ui.theme.RamadanOverrideMode.OFF -> Unit
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        mode = com.example.ui.theme.RamadanOverrideMode.AUTO
                        startIso = ""
                        endIso = ""
                        dayOffset = 1
                        validationError = false
                        onSave(com.example.ui.theme.RamadanConfig())
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ramadan_reset_button")
                ) {
                    Text(strings.ramadanResetBtn)
                }
                Button(
                    onClick = {
                        if (mode == com.example.ui.theme.RamadanOverrideMode.CUSTOM_RANGE &&
                            !com.example.ui.theme.RamadanCalendar.isValidCustomRange(startIso, endIso)
                        ) {
                            validationError = true
                            return@Button
                        }
                        validationError = false
                        onSave(
                            com.example.ui.theme.RamadanConfig(
                                mode = mode,
                                startDateIso = startIso.trim(),
                                endDateIso = endIso.trim(),
                                bangladeshDayOffset = dayOffset
                            )
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("ramadan_save_button")
                ) {
                    Text(strings.ramadanSaveBtn)
                }
            }
        }
    }
}
