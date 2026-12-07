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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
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
import com.example.data.ExamEntry
import com.example.data.NoticeEntry
import com.example.data.RoutineEntry
import com.example.data.SyncSnapshot
import com.example.data.UiState
import com.example.data.parseHexColor
import com.example.util.AppStrings
import com.example.util.LocaleUtils

@Composable
fun AdminScreen(
    routineState: UiState<SyncSnapshot<RoutineEntry>>,
    examsState: UiState<SyncSnapshot<ExamEntry>>,
    noticesState: UiState<SyncSnapshot<NoticeEntry>>,
    isMutating: Boolean,
    strings: AppStrings,
    onBack: () -> Unit,
    onSeedDefaults: () -> Unit,
    onSaveRoutine: (RoutineEntry, Boolean, () -> Unit) -> Unit,
    onDeleteRoutine: (String) -> Unit,
    onSaveExam: (ExamEntry, Boolean, () -> Unit) -> Unit,
    onDeleteExam: (String) -> Unit,
    onSaveNotice: (NoticeEntry, Boolean, () -> Unit) -> Unit,
    onToggleNoticePin: (String, Boolean) -> Unit,
    onDeleteNotice: (String) -> Unit
) {
    BackHandler(onBack = onBack)

    var sectionIndex by remember { mutableIntStateOf(0) } // 0 = Routine, 1 = Exams, 2 = Notices
    var editingRoutine by remember { mutableStateOf<Pair<RoutineEntry?, Boolean>?>(null) }
    var editingExam by remember { mutableStateOf<Pair<ExamEntry?, Boolean>?>(null) }
    var editingNotice by remember { mutableStateOf<Pair<NoticeEntry?, Boolean>?>(null) }

    val routineSnap = (routineState as? UiState.Success)?.data
    val examsSnap = (examsState as? UiState.Success)?.data
    val noticesSnap = (noticesState as? UiState.Success)?.data

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("admin_screen")
    ) {
        if (isMutating) {
            LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
        }

        // Section selector + actions
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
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
                        fontWeight = FontWeight.Bold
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

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = sectionIndex == 0,
                    onClick = { sectionIndex = 0 },
                    label = { Text(strings.tabRoutine) },
                    modifier = Modifier.testTag("admin_tab_routine")
                )
                FilterChip(
                    selected = sectionIndex == 1,
                    onClick = { sectionIndex = 1 },
                    label = { Text(strings.tabExams) },
                    modifier = Modifier.testTag("admin_tab_exams")
                )
                FilterChip(
                    selected = sectionIndex == 2,
                    onClick = { sectionIndex = 2 },
                    label = { Text(strings.tabNotices) },
                    modifier = Modifier.testTag("admin_tab_notices")
                )
                Spacer(Modifier.weight(1f))
                Button(
                    onClick = {
                        when (sectionIndex) {
                            0 -> editingRoutine = null to false
                            1 -> editingExam = null to false
                            else -> editingNotice = null to false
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

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            when (sectionIndex) {
                0 -> {
                    val items = routineSnap?.items.orEmpty()
                    val isCloud = routineSnap?.isFromCloud == true
                    items(items, key = { "adm_r_${it.id}" }) { entry ->
                        AdminItemRow(
                            colorHex = DefaultScheduleData.resolveSubjectColorHex(entry.subject, entry.subjectColorHex),
                            title = if (entry.freePeriod) strings.freePeriodLabel else entry.subject,
                            subtitle = "${LocaleUtils.dayName(ClassDay.fromKey(entry.dayOfWeek), strings.lang, short = true)} • ${LocaleUtils.periodLabel(entry, strings.lang)} • ${LocaleUtils.formatTimeRange(entry.startTime, entry.endTime, strings.lang)}",
                            meta = if (entry.freePeriod) "" else "${entry.teacherCode} • ${strings.room} ${entry.room}",
                            enabled = !isMutating,
                            onEdit = { editingRoutine = entry to isCloud },
                            onDelete = if (isCloud) ({ onDeleteRoutine(entry.id) }) else null
                        )
                    }
                }

                1 -> {
                    val items = examsSnap?.items.orEmpty()
                    val isCloud = examsSnap?.isFromCloud == true
                    items(items, key = { "adm_e_${it.id}" }) { exam ->
                        AdminItemRow(
                            colorHex = DefaultScheduleData.resolveSubjectColorHex(exam.subject, exam.subjectColorHex),
                            title = "${exam.subject} (${exam.subjectCode})",
                            subtitle = LocaleUtils.formatIsoDate(exam.dateIso, strings.lang, includeDay = true),
                            meta = LocaleUtils.formatTimeRange(exam.startTime, exam.endTime, strings.lang),
                            enabled = !isMutating,
                            onEdit = { editingExam = exam to isCloud },
                            onDelete = if (isCloud) ({ onDeleteExam(exam.id) }) else null
                        )
                    }
                }

                else -> {
                    val items = noticesSnap?.items.orEmpty()
                    val isCloud = noticesSnap?.isFromCloud == true
                    items(items, key = { "adm_n_${it.id}" }) { notice ->
                        AdminItemRow(
                            colorHex = if (notice.pinned) "#0F766E" else "#64748B",
                            title = notice.title,
                            subtitle = LocaleUtils.formatIsoDate(notice.publishedDateIso, strings.lang),
                            meta = notice.body,
                            enabled = !isMutating,
                            onEdit = { editingNotice = notice to isCloud },
                            onDelete = if (isCloud) ({ onDeleteNotice(notice.id) }) else null,
                            extraAction = if (isCloud) {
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
            item { Spacer(Modifier.height(24.dp)) }
        }
    }

    editingRoutine?.let { (initial, isCloud) ->
        RoutineEditorDialog(
            initial = initial,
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

    editingExam?.let { (initial, isCloud) ->
        ExamEditorDialog(
            initial = initial,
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
