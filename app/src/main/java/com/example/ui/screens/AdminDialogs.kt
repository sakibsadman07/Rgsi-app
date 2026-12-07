package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.data.ClassDay
import com.example.data.DefaultScheduleData
import com.example.data.ExamEntry
import com.example.data.NoticeEntry
import com.example.data.RoutineEntry
import com.example.util.AppStrings
import com.example.util.LocaleUtils
import java.util.Calendar

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutineEditorDialog(
    initial: RoutineEntry?,
    strings: AppStrings,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (RoutineEntry) -> Unit
) {
    var selectedDay by remember { mutableStateOf(initial?.dayOfWeek ?: "SUNDAY") }
    var startPeriod by remember { mutableStateOf((initial?.startPeriod ?: 1).toString()) }
    var endPeriod by remember { mutableStateOf((initial?.endPeriod ?: 1).toString()) }
    var startTime by remember { mutableStateOf(initial?.startTime ?: "08:00") }
    var endTime by remember { mutableStateOf(initial?.endTime ?: "08:45") }
    var subject by remember { mutableStateOf(initial?.subject ?: "Physics-1") }
    var colorHex by remember { mutableStateOf(initial?.subjectColorHex ?: "#DB2777") }
    var teacher by remember { mutableStateOf(initial?.teacher ?: "") }
    var teacherCode by remember { mutableStateOf(initial?.teacherCode ?: "") }
    var room by remember { mutableStateOf(initial?.room ?: "2203") }
    var note by remember { mutableStateOf(initial?.note ?: "") }
    var freePeriod by remember { mutableStateOf(initial?.freePeriod ?: false) }
    var error by remember { mutableStateOf<String?>(null) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(if (initial == null) "${strings.add} • ${strings.tabRoutine}" else "${strings.edit} • ${strings.tabRoutine}") },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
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
                        val auto = DefaultScheduleData.subjectColorMap[it.trim().lowercase()]
                        if (auto != null) colorHex = auto
                    },
                    label = { Text("Subject") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = colorHex,
                    onValueChange = { colorHex = it.take(7) },
                    label = { Text("Color (#RRGGBB)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (!freePeriod) {
                    OutlinedTextField(
                        value = teacher,
                        onValueChange = { teacher = it.take(100) },
                        label = { Text("Teacher") },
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
                                    dayOfWeek = selectedDay,
                                    startPeriod = sp,
                                    endPeriod = ep,
                                    startTime = startTime.trim(),
                                    endTime = endTime.trim(),
                                    subject = subject.trim(),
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
    strings: AppStrings,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (ExamEntry) -> Unit
) {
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
    strings: AppStrings,
    isSaving: Boolean,
    onDismiss: () -> Unit,
    onSave: (NoticeEntry) -> Unit
) {
    val todayIso = remember {
        val c = Calendar.getInstance()
        LocaleUtils.toIsoDate(c.get(Calendar.YEAR), c.get(Calendar.MONTH), c.get(Calendar.DAY_OF_MONTH))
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
