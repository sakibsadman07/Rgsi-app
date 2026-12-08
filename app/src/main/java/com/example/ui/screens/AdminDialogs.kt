package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ClassDay
import com.example.data.DefaultScheduleData
import com.example.data.DepartmentEntry
import com.example.data.ExamEntry
import com.example.data.NoticeEntry
import com.example.data.RoutineEntry
import com.example.data.TeacherEntry
import com.example.util.AppStrings
import com.example.util.LocaleUtils
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun DepartmentSelectorChips(
    departments: List<DepartmentEntry>,
    selectedDepartmentId: String,
    strings: AppStrings,
    onSelect: (String) -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = "${strings.departmentLabel} *",
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            departments.sortedBy { it.displayOrder }.forEach { dept ->
                FilterChip(
                    selected = selectedDepartmentId == dept.id,
                    onClick = { onSelect(dept.id) },
                    label = {
                        Text(
                            if (dept.active) dept.nameEn else "${dept.nameEn} (${strings.adminInactiveLabel})"
                        )
                    }
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutineEditorDialog(
    initial: RoutineEntry?,
    defaultDepartmentId: String,
    departments: List<DepartmentEntry>,
    teachers: List<TeacherEntry>,
    strings: AppStrings,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (RoutineEntry) -> Unit,
    isSharedLpgMode: Boolean = false
) {
    var selectedDeptId by remember {
        mutableStateOf(
            if (isSharedLpgMode) {
                DefaultScheduleData.DEFAULT_DEPARTMENT_ID
            } else {
                initial?.departmentId?.takeIf { it.isNotBlank() }
                    ?: defaultDepartmentId.takeIf { it.isNotBlank() }
                    ?: ""
            }
        )
    }
    var selectedDay by remember { mutableStateOf(initial?.dayOfWeek ?: "SUNDAY") }
    var startPeriod by remember { mutableStateOf((initial?.startPeriod ?: 1).toString()) }
    var endPeriod by remember { mutableStateOf((initial?.endPeriod ?: 1).toString()) }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "08:00") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "08:45") }
    var subject by remember { mutableStateOf(initial?.subject ?: "Physics-1") }
    var subjectCode by remember {
        mutableStateOf(
            initial?.subjectCode?.takeIf { it.isNotBlank() }
                ?: DefaultScheduleData.subjectCodeMap[(initial?.subject ?: "Physics-1").lowercase()].orEmpty()
        )
    }
    var colorHex by remember { mutableStateOf(initial?.subjectColorHex ?: "#DB2777") }
    var teacher by remember { mutableStateOf(initial?.teacher ?: "") }
    var teacherCode by remember { mutableStateOf(initial?.teacherCode ?: "") }
    var room by remember { mutableStateOf(initial?.room ?: "2203") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var freePeriod by remember { mutableStateOf(initial?.freePeriod ?: false) }
    var error by remember { mutableStateOf<String?>(null) }

    val deptTeachers = remember(teachers, selectedDeptId, isSharedLpgMode) {
        if (isSharedLpgMode) {
            TeacherEntry.deduplicateActive(
                teachers.filter { it.departmentId in DefaultScheduleData.lpgDepartmentIdSet }
            )
        } else {
            teachers.filter { it.departmentId == selectedDeptId && it.active }
                .sortedBy { it.name.lowercase() }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            val base = if (initial == null) "${strings.add} • ${strings.tabRoutine}" else "${strings.edit} • ${strings.tabRoutine}"
            Text(if (isSharedLpgMode) "$base (${DefaultScheduleData.LPG_LABEL})" else base)
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                if (isSharedLpgMode) {
                    androidx.compose.material3.Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Text(
                                text = strings.lpgSharedChipLabel,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                            Text(
                                text = strings.lpgEditorNotice,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.9f)
                            )
                        }
                    }
                } else {
                    DepartmentSelectorChips(
                        departments = departments,
                        selectedDepartmentId = selectedDeptId,
                        strings = strings,
                        onSelect = { selectedDeptId = it }
                    )
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    ClassDay.classDays.forEach { day ->
                        FilterChip(
                            selected = selectedDay == day.key,
                            onClick = { selectedDay = day.key },
                            label = { Text(LocaleUtils.dayName(day, strings.lang, short = true)) }
                        )
                    }
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startPeriod,
                        onValueChange = { startPeriod = it.filter(Char::isDigit).take(1) },
                        label = { Text("Start P (1-7)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endPeriod,
                        onValueChange = { endPeriod = it.filter(Char::isDigit).take(1) },
                        label = { Text("End P (1-7)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it.take(5) },
                        label = { Text("Start (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it.take(5) },
                        label = { Text("End (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(
                        checked = freePeriod,
                        onCheckedChange = { checked ->
                            freePeriod = checked
                            if (checked) {
                                subject = "Free Period"
                                subjectCode = ""
                                colorHex = "#64748B"
                                teacher = ""
                                teacherCode = ""
                                room = "—"
                            }
                        }
                    )
                    Text(strings.freePeriodLabel, style = MaterialTheme.typography.bodyMedium)
                }
                OutlinedTextField(
                    value = subject,
                    onValueChange = {
                        subject = it.take(100)
                        val key = it.trim().lowercase()
                        val autoColor = DefaultScheduleData.subjectColorMap[key]
                        if (autoColor != null) colorHex = autoColor
                        val autoCode = DefaultScheduleData.subjectCodeMap[key]
                        if (autoCode != null) subjectCode = autoCode
                    },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subjectCode,
                        onValueChange = { subjectCode = it.take(24) },
                        label = { Text("${strings.code} (optional)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = colorHex,
                        onValueChange = { colorHex = it.take(7) },
                        label = { Text("Color (#RRGGBB)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                if (!freePeriod) {
                    if (deptTeachers.isNotEmpty()) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Text(
                                text = "Quick pick teacher",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                deptTeachers.forEach { t ->
                                    val picked = teacher.equals(t.name, ignoreCase = true) ||
                                        (t.abbreviation.isNotBlank() && teacherCode.equals(t.abbreviation, ignoreCase = true))
                                    FilterChip(
                                        selected = picked,
                                        onClick = {
                                            teacher = t.name
                                            teacherCode = t.abbreviation
                                        },
                                        label = {
                                            Text(if (t.abbreviation.isNotBlank()) t.abbreviation else t.name)
                                        }
                                    )
                                }
                            }
                        }
                    }
                    OutlinedTextField(
                        value = teacher,
                        onValueChange = { teacher = it.take(100) },
                        label = { Text("Teacher full name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = teacherCode,
                            onValueChange = { teacherCode = it.take(16) },
                            label = { Text("Code (e.g. ANA)") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = room,
                            onValueChange = { room = it.take(60) },
                            label = { Text(strings.room) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                    OutlinedTextField(
                        value = note,
                        onValueChange = { note = it.take(160) },
                        label = { Text("${strings.note} (optional)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val sp = startPeriod.toIntOrNull()
                    val ep = endPeriod.toIntOrNull()
                    when {
                        selectedDeptId.isBlank() ->
                            error = strings.adminDeptRequired
                        sp == null || ep == null || sp !in 1..7 || ep !in sp..7 ->
                            error = "Periods must be 1–7 and End >= Start."
                        !LocaleUtils.isValidTime(startTime) || !LocaleUtils.isValidTime(endTime) ->
                            error = "Use 24-hour HH:mm format (e.g., 08:00, 13:15)."
                        subject.trim().isEmpty() ->
                            error = "Subject name is required."
                        !LocaleUtils.isValidHexColor(colorHex) ->
                            error = "Color must be a valid #RRGGBB hex."
                        else -> {
                            error = null
                            onSave(
                                RoutineEntry(
                                    id = initial?.id.orEmpty(),
                                    departmentId = selectedDeptId,
                                    semester = initial?.semester?.ifBlank { DefaultScheduleData.SEMESTER_EN }
                                        ?: DefaultScheduleData.SEMESTER_EN,
                                    dayOfWeek = selectedDay,
                                    startPeriod = sp,
                                    endPeriod = ep,
                                    startTime = startTime.trim(),
                                    endTime = endTime.trim(),
                                    subject = subject.trim(),
                                    subjectCode = subjectCode.trim(),
                                    subjectColorHex = colorHex.trim().uppercase(),
                                    teacher = teacher.trim(),
                                    teacherCode = teacherCode.trim(),
                                    room = room.trim(),
                                    note = note.trim().takeIf { it.isNotEmpty() },
                                    freePeriod = freePeriod
                                )
                            )
                        }
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun ExamEditorDialog(
    initial: ExamEntry?,
    defaultDepartmentId: String,
    departments: List<DepartmentEntry>,
    strings: AppStrings,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (ExamEntry) -> Unit
) {
    var selectedDeptId by remember {
        mutableStateOf(
            initial?.departmentId?.takeIf { it.isNotBlank() }
                ?: defaultDepartmentId.takeIf { it.isNotBlank() }
                ?: ""
        )
    }
    var subject by remember { mutableStateOf(initial?.subject ?: "") }
    var subjectCode by remember { mutableStateOf(initial?.subjectCode ?: "") }
    var colorHex by remember { mutableStateOf(initial?.subjectColorHex ?: "#0D9488") }
    var dateIso by remember { mutableStateOf(initial?.dateIso ?: "2026-12-13") }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "09:00") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "10:00") }
    var room by remember { mutableStateOf(initial?.room ?: "") }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "${strings.add} • ${strings.tabExams}" else "${strings.edit} • ${strings.tabExams}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DepartmentSelectorChips(
                    departments = departments,
                    selectedDepartmentId = selectedDeptId,
                    strings = strings,
                    onSelect = { selectedDeptId = it }
                )
                OutlinedTextField(
                    value = subject,
                    onValueChange = {
                        subject = it.take(100)
                        val auto = DefaultScheduleData.subjectColorMap[it.trim().lowercase()]
                        if (auto != null) colorHex = auto
                    },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = subjectCode,
                        onValueChange = { subjectCode = it.take(24) },
                        label = { Text(strings.code) },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = colorHex,
                        onValueChange = { colorHex = it.take(7) },
                        label = { Text("#RRGGBB") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it.take(10) },
                    label = { Text("Date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = startTime,
                        onValueChange = { startTime = it.take(5) },
                        label = { Text("Start (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = endTime,
                        onValueChange = { endTime = it.take(5) },
                        label = { Text("End (HH:mm)") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                OutlinedTextField(
                    value = room,
                    onValueChange = { room = it.take(60) },
                    label = { Text("${strings.room} (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    when {
                        selectedDeptId.isBlank() -> error = strings.adminDeptRequired
                        subject.trim().isEmpty() -> error = "Subject is required."
                        subjectCode.trim().isEmpty() -> error = "Subject code is required."
                        !LocaleUtils.isValidIsoDate(dateIso) -> error = "Date must be YYYY-MM-DD."
                        !LocaleUtils.isValidTime(startTime) || !LocaleUtils.isValidTime(endTime) ->
                            error = "Use 24-hour HH:mm format."
                        !LocaleUtils.isValidHexColor(colorHex) -> error = "Color must be #RRGGBB."
                        else -> {
                            error = null
                            onSave(
                                ExamEntry(
                                    id = initial?.id.orEmpty(),
                                    departmentId = selectedDeptId,
                                    subject = subject.trim(),
                                    subjectCode = subjectCode.trim(),
                                    subjectColorHex = colorHex.trim().uppercase(),
                                    dateIso = dateIso.trim(),
                                    startTime = startTime.trim(),
                                    endTime = endTime.trim(),
                                    room = room.trim().takeIf { it.isNotEmpty() }
                                )
                            )
                        }
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun NoticeEditorDialog(
    initial: NoticeEntry?,
    defaultDepartmentId: String,
    departments: List<DepartmentEntry>,
    strings: AppStrings,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (NoticeEntry) -> Unit
) {
    val todayIso = remember {
        val c = Calendar.getInstance()
        LocaleUtils.toIsoDate(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
    }
    var selectedDeptId by remember {
        mutableStateOf(
            initial?.departmentId?.takeIf { it.isNotBlank() }
                ?: defaultDepartmentId.takeIf { it.isNotBlank() }
                ?: ""
        )
    }
    var title by remember { mutableStateOf(initial?.title ?: "") }
    var body by remember { mutableStateOf(initial?.body ?: "") }
    var dateIso by remember { mutableStateOf(initial?.publishedDateIso ?: todayIso) }
    var imageUrl by remember { mutableStateOf(initial?.imageUrl ?: "") }
    var authorName by remember { mutableStateOf(initial?.authorName ?: "RGSI Admin") }
    var pinned by remember { mutableStateOf(initial?.pinned ?: false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "${strings.add} • ${strings.tabNotices}" else "${strings.edit} • ${strings.tabNotices}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DepartmentSelectorChips(
                    departments = departments,
                    selectedDepartmentId = selectedDeptId,
                    strings = strings,
                    onSelect = { selectedDeptId = it }
                )
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it.take(140) },
                    label = { Text("Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = body,
                    onValueChange = { body = it.take(3000) },
                    label = { Text("Description") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = dateIso,
                    onValueChange = { dateIso = it.take(10) },
                    label = { Text("Publish date (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = imageUrl,
                    onValueChange = { imageUrl = it.take(500) },
                    label = { Text("Image HTTPS URL (optional)") },
                    supportingText = { Text("Allowed: raw.githubusercontent.com, firebasestorage.googleapis.com, images.unsplash.com, i.imgur.com") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = authorName,
                    onValueChange = { authorName = it.take(80) },
                    label = { Text("Author") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Checkbox(checked = pinned, onCheckedChange = { pinned = it })
                    Text(strings.pinned, style = MaterialTheme.typography.bodyMedium)
                }
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val cleanUrl = imageUrl.trim().takeIf { it.isNotEmpty() }
                    when {
                        selectedDeptId.isBlank() -> error = strings.adminDeptRequired
                        title.trim().isEmpty() -> error = "Title is required."
                        body.trim().isEmpty() -> error = "Description is required."
                        !LocaleUtils.isValidIsoDate(dateIso) -> error = "Date must be YYYY-MM-DD."
                        cleanUrl != null && !LocaleUtils.isSafeNoticeImageUrl(cleanUrl) ->
                            error = "Image URL host is not in the safe HTTPS allowlist."
                        else -> {
                            error = null
                            onSave(
                                NoticeEntry(
                                    id = initial?.id.orEmpty(),
                                    departmentId = selectedDeptId,
                                    title = title.trim(),
                                    body = body.trim(),
                                    publishedDateIso = dateIso.trim(),
                                    pinned = pinned,
                                    imageUrl = cleanUrl,
                                    authorName = authorName.trim().ifEmpty { "RGSI Admin" }
                                )
                            )
                        }
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun TeacherEditorDialog(
    initial: TeacherEntry?,
    defaultDepartmentId: String,
    departments: List<DepartmentEntry>,
    strings: AppStrings,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (TeacherEntry) -> Unit
) {
    var selectedDeptId by remember {
        mutableStateOf(
            initial?.departmentId?.takeIf { it.isNotBlank() }
                ?: defaultDepartmentId.takeIf { it.isNotBlank() }
                ?: ""
        )
    }
    var name by remember { mutableStateOf(initial?.name ?: "") }
    var abbreviation by remember { mutableStateOf(initial?.abbreviation ?: "") }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "${strings.add} • ${strings.tabTeachers}" else "${strings.edit} • ${strings.tabTeachers}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DepartmentSelectorChips(
                    departments = departments,
                    selectedDepartmentId = selectedDeptId,
                    strings = strings,
                    onSelect = { selectedDeptId = it }
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it.take(100) },
                    label = { Text("Full Name *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = abbreviation,
                    onValueChange = { abbreviation = it.take(16) },
                    label = { Text("Abbreviation (e.g. ANA)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (active) strings.adminActiveLabel else strings.adminInactiveLabel,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    when {
                        selectedDeptId.isBlank() -> error = strings.adminDeptRequired
                        name.trim().isEmpty() -> error = "Teacher name is required."
                        else -> {
                            error = null
                            onSave(
                                TeacherEntry(
                                    id = initial?.id.orEmpty(),
                                    departmentId = selectedDeptId,
                                    name = name.trim(),
                                    abbreviation = abbreviation.trim().uppercase(),
                                    active = active
                                )
                            )
                        }
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}

@Composable
fun DepartmentEditorDialog(
    initial: DepartmentEntry?,
    defaultOrder: Int,
    strings: AppStrings,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (DepartmentEntry) -> Unit
) {
    var nameEn by remember { mutableStateOf(initial?.nameEn ?: "") }
    var nameBn by remember { mutableStateOf(initial?.nameBn ?: "") }
    var orderText by remember { mutableStateOf((initial?.displayOrder ?: defaultOrder).toString()) }
    var active by remember { mutableStateOf(initial?.active ?: true) }
    var routineReviewed by remember { mutableStateOf(initial?.effectiveRoutineReviewed ?: true) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "${strings.add} • ${strings.tabDepartments}" else "${strings.edit} • ${strings.tabDepartments}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = nameEn,
                    onValueChange = { nameEn = it.take(80) },
                    label = { Text("Department Name (English) *") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = nameBn,
                    onValueChange = { nameBn = it.take(80) },
                    label = { Text("বাংলা নাম (ঐচ্ছিক)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = orderText,
                    onValueChange = { orderText = it.filter(Char::isDigit).take(4) },
                    label = { Text(strings.adminDisplayOrderLabel) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (active) strings.adminActiveLabel else strings.adminInactiveLabel,
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(checked = active, onCheckedChange = { active = it })
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = strings.adminRoutineReviewedSwitchLabel,
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(checked = routineReviewed, onCheckedChange = { routineReviewed = it })
                }
                if (error != null) {
                    Text(error!!, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isSaving,
                onClick = {
                    val order = orderText.toIntOrNull()
                    when {
                        nameEn.trim().isEmpty() -> error = "English department name is required."
                        order == null || order !in 0..1000 -> error = "Display order must be 0–1000."
                        else -> {
                            error = null
                            onSave(
                                DepartmentEntry(
                                    id = initial?.id.orEmpty(),
                                    nameEn = nameEn.trim(),
                                    nameBn = nameBn.trim(),
                                    active = active,
                                    displayOrder = order,
                                    routineReviewed = routineReviewed
                                )
                            )
                        }
                    }
                }
            ) {
                Text(strings.save)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(strings.cancel) }
        }
    )
}
