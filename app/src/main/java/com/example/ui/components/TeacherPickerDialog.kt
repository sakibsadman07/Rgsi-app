package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.TeacherEntry
import com.example.util.AppStrings

/**
 * Accessible, searchable institute-wide teacher picker dialog.
 *
 * - Uses a single-select radio group (`selectableGroup` + `Role.RadioButton` + real `RadioButton`)
 *   with merged semantics so TalkBack reports checked/unchecked state (native `aria-checked`).
 * - `RadioButton` passes `onClick = null` so tapping ANY part of a teacher row (radio button,
 *   full name, abbreviation, or padding) triggers the single row selection handler without
 *   nested click interception.
 * - Shows an immediate visible selected state in the list when tapped; confirms via the primary
 *   "Select" button (validating and displaying "Select a teacher" if nothing is picked).
 * - Supports hardware keyboard navigation (Tab to move focus, Enter/Space to select).
 */
@Composable
fun TeacherPickerDialog(
    teachers: List<TeacherEntry>,
    selectedTeacherId: String?,
    strings: AppStrings,
    onSelect: (TeacherEntry) -> Unit,
    onDismiss: () -> Unit,
    selectedTeacherName: String? = null,
    selectedTeacherAbbr: String? = null,
    onClear: (() -> Unit)? = null
) {
    val uniqueTeachers = remember(teachers) {
        TeacherEntry.deduplicateActive(teachers)
    }

    val initialMatch = remember(teachers, uniqueTeachers, selectedTeacherId, selectedTeacherName, selectedTeacherAbbr) {
        val raw = TeacherEntry.findSaved(
            teachers = teachers,
            savedId = selectedTeacherId,
            savedName = selectedTeacherName,
            savedAbbr = selectedTeacherAbbr
        )
        raw?.let { m -> uniqueTeachers.firstOrNull { it.identityKey == m.identityKey } ?: m }
    }

    var query by rememberSaveable { mutableStateOf("") }
    var pendingIdentityKey by rememberSaveable(initialMatch?.identityKey) {
        mutableStateOf(initialMatch?.identityKey)
    }
    var validationError by remember { mutableStateOf<String?>(null) }

    val pendingTeacher = remember(uniqueTeachers, pendingIdentityKey) {
        pendingIdentityKey?.let { key -> uniqueTeachers.firstOrNull { it.identityKey == key } }
    }

    val filtered = remember(uniqueTeachers, query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) uniqueTeachers
        else uniqueTeachers.filter { t ->
            t.name.lowercase().contains(q) || t.abbreviation.lowercase().contains(q)
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Text(
                    text = strings.chooseTeacherBtn,
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("teacher_picker_dialog"),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedTextField(
                    value = query,
                    onValueChange = { query = it.take(80) },
                    placeholder = {
                        Text(
                            text = strings.searchTeacherPlaceholder,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.Search,
                            contentDescription = null,
                            modifier = Modifier.size(20.dp)
                        )
                    },
                    trailingIcon = {
                        if (query.isNotEmpty()) {
                            IconButton(onClick = { query = "" }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = strings.clearSelection,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("teacher_picker_search")
                )

                // Visible summary pill of the currently selected teacher inside the dialog
                if (pendingTeacher != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("teacher_picker_selected_summary")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = "${strings.selectedStateBadge}: ${pendingTeacher.displayLabel}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                // Inline validation error when user taps Select without picking a teacher
                if (validationError != null) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.errorContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("teacher_picker_error")
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ErrorOutline,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = validationError!!,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                    }
                }

                if (filtered.isEmpty()) {
                    Text(
                        text = strings.noMatchingTeacher,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(vertical = 18.dp)
                    )
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 320.dp)
                            .selectableGroup()
                            .testTag("teacher_picker_list"),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filtered, key = { it.identityKey }) { teacher ->
                            val isSelected = pendingIdentityKey != null &&
                                teacher.identityKey == pendingIdentityKey
                            val interactionSource = remember(teacher.identityKey) {
                                MutableInteractionSource()
                            }
                            val selectThisTeacher: () -> Unit = {
                                pendingIdentityKey = teacher.identityKey
                                validationError = null
                            }

                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                                },
                                border = BorderStroke(
                                    width = if (isSelected) 1.8.dp else 0.9.dp,
                                    color = if (isSelected) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.outlineVariant
                                    }
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 56.dp)
                                    .clip(RoundedCornerShape(14.dp))
                                    .selectable(
                                        selected = isSelected,
                                        interactionSource = interactionSource,
                                        indication = ripple(),
                                        role = Role.RadioButton,
                                        onClick = selectThisTeacher
                                    )
                                    .focusable(interactionSource = interactionSource)
                                    .onPreviewKeyEvent { keyEvent ->
                                        if (keyEvent.type == KeyEventType.KeyUp &&
                                            (keyEvent.key == Key.Enter ||
                                                keyEvent.key == Key.NumPadEnter ||
                                                keyEvent.key == Key.Spacebar)
                                        ) {
                                            selectThisTeacher()
                                            true
                                        } else {
                                            false
                                        }
                                    }
                                    .semantics(mergeDescendants = true) {
                                        selected = isSelected
                                        contentDescription = teacher.displayLabel
                                    }
                                    .testTag("teacher_picker_item_${teacher.id}")
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    // onClick = null ensures taps on the radio button itself pass
                                    // directly to the parent row's selectable() handler.
                                    RadioButton(
                                        selected = isSelected,
                                        onClick = null,
                                        colors = RadioButtonDefaults.colors(
                                            selectedColor = MaterialTheme.colorScheme.primary,
                                            unselectedColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    )
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = teacher.name,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold,
                                            color = if (isSelected) {
                                                MaterialTheme.colorScheme.onPrimaryContainer
                                            } else {
                                                MaterialTheme.colorScheme.onSurface
                                            },
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (teacher.abbreviation.isNotBlank()) {
                                            Spacer(Modifier.height(1.dp))
                                            Text(
                                                text = teacher.abbreviation,
                                                style = MaterialTheme.typography.labelMedium,
                                                fontWeight = FontWeight.Bold,
                                                color = if (isSelected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }
                                    if (isSelected) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = MaterialTheme.colorScheme.primary
                                        ) {
                                            Text(
                                                text = strings.selectedStateBadge,
                                                style = MaterialTheme.typography.labelSmall,
                                                fontWeight = FontWeight.Bold,
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (onClear != null && (pendingTeacher != null || selectedTeacherId != null)) {
                    TextButton(
                        onClick = {
                            pendingIdentityKey = null
                            validationError = null
                            onClear()
                            onDismiss()
                        },
                        modifier = Modifier.testTag("teacher_picker_clear")
                    ) {
                        Text(strings.clearSelection)
                    }
                }
                Button(
                    onClick = {
                        val chosen = pendingTeacher
                        if (chosen == null) {
                            validationError = strings.selectTeacherError
                        } else {
                            validationError = null
                            onSelect(chosen)
                            onDismiss()
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                    modifier = Modifier.testTag("teacher_picker_confirm")
                ) {
                    Text(strings.confirmSelectionBtn, fontWeight = FontWeight.Bold)
                }
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.testTag("teacher_picker_cancel")
            ) {
                Text(strings.cancel)
            }
        }
    )
}
