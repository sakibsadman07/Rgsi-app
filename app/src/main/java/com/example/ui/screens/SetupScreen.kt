package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.testTag
import kotlinx.coroutines.launch
import kotlin.math.roundToInt
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AppLanguage
import com.example.data.DepartmentEntry
import com.example.data.TeacherEntry
import com.example.ui.components.RgsiLogoBadge
import com.example.ui.components.RgsiPatternBackground
import com.example.ui.components.TeacherPickerDialog
import com.example.ui.components.frostedGlassSheen
import com.example.ui.theme.FrostedCardShape
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.frostedCardFill
import com.example.ui.theme.frostedGlassBorder
import com.example.util.AppStrings

/**
 * First-time onboarding setup screen shown until the user taps Continue with EITHER:
 * 1) A Teacher (Teacher View Optional — placed ABOVE Department selection; department is NOT required), OR
 * 2) Continues without a teacher and picks a Department for student routine view.
 *
 * Selections are immediately saved to DataStore as drafts so reopening/rotating the app restores
 * the visible selected state. Tapping Continue validates selection and shows "Select a teacher"
 * (or department prompt in student mode) instead of silently failing or navigating erroneously.
 */
@Composable
fun SetupScreen(
    departments: List<DepartmentEntry>,
    teachers: List<TeacherEntry>,
    strings: AppStrings,
    onToggleLanguage: () -> Unit,
    onComplete: (departmentId: String?, teacher: TeacherEntry?) -> Unit,
    initialSelectedDepartmentId: String? = null,
    initialSelectedTeacherId: String? = null,
    initialSelectedTeacherName: String? = null,
    initialSelectedTeacherAbbr: String? = null,
    storageError: String? = null,
    onClearStorageError: () -> Unit = {},
    onTeacherDraftChanged: (TeacherEntry?) -> Unit = {},
    onDepartmentDraftChanged: (String?) -> Unit = {}
) {
    val accent = LocalAccentGradient.current
    val activeDepartments = remember(departments) {
        departments
            .filter { it.active }
            .sortedWith(compareBy<DepartmentEntry> { it.displayOrder }.thenBy { it.nameEn.lowercase() })
    }

    var selectedTeacherId by rememberSaveable { mutableStateOf(initialSelectedTeacherId) }
    var selectedTeacherName by rememberSaveable { mutableStateOf(initialSelectedTeacherName) }
    var selectedTeacherAbbr by rememberSaveable { mutableStateOf(initialSelectedTeacherAbbr) }
    var selectedDeptId by rememberSaveable { mutableStateOf(initialSelectedDepartmentId) }
    var continueWithoutTeacherMode by rememberSaveable { mutableStateOf(false) }
    var showTeacherPicker by rememberSaveable { mutableStateOf(false) }
    var validationError by remember { mutableStateOf<String?>(null) }

    // Restore saved DataStore draft if it arrives after initial composition
    LaunchedEffect(initialSelectedTeacherId, initialSelectedTeacherName, initialSelectedTeacherAbbr) {
        if (selectedTeacherId == null && initialSelectedTeacherId != null && !continueWithoutTeacherMode) {
            selectedTeacherId = initialSelectedTeacherId
            selectedTeacherName = initialSelectedTeacherName
            selectedTeacherAbbr = initialSelectedTeacherAbbr
        }
    }
    LaunchedEffect(initialSelectedDepartmentId) {
        if (selectedDeptId == null && initialSelectedDepartmentId != null) {
            selectedDeptId = initialSelectedDepartmentId
        }
    }

    val selectedTeacher = remember(teachers, selectedTeacherId, selectedTeacherName, selectedTeacherAbbr) {
        TeacherEntry.findSaved(
            teachers = teachers,
            savedId = selectedTeacherId,
            savedName = selectedTeacherName,
            savedAbbr = selectedTeacherAbbr
        )
    }

    LaunchedEffect(selectedTeacher) {
        if (selectedTeacher != null) {
            validationError = null
        }
    }

    val scrollState = rememberScrollState()
    val scope = rememberCoroutineScope()
    var deptSectionOffsetY by remember { mutableStateOf(0) }

    val pillFill = when {
        accent.isLiteMode -> MaterialTheme.colorScheme.surfaceVariant
        accent.isDark -> Color.White.copy(alpha = 0.14f)
        else -> Color.White.copy(alpha = 0.72f)
    }
    val pillBorder = when {
        accent.isLiteMode -> Color.Transparent
        accent.isDark -> Color.White.copy(alpha = 0.24f)
        else -> Color.White.copy(alpha = 0.92f)
    }

    RgsiPatternBackground(
        modifier = Modifier
            .fillMaxSize()
            .testTag("setup_screen"),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding()
                .widthIn(max = 560.dp)
                .verticalScroll(scrollState)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // Top bar with language toggle pill
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(width = 56.dp, height = 48.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onToggleLanguage)
                        .testTag("setup_language_toggle"),
                    contentAlignment = Alignment.Center
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = pillFill,
                        border = BorderStroke(1.dp, pillBorder)
                    ) {
                        Text(
                            text = if (strings.lang == AppLanguage.EN) "বাং" else "EN",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }
            }

            // Storage read/write error banner (surfaced when DataStore fails)
            if (!storageError.isNullOrBlank()) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_storage_error_banner")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 12.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(19.dp)
                        )
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = strings.storageErrorTitle,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                            Text(
                                text = storageError,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer
                            )
                        }
                        IconButton(onClick = onClearStorageError) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = strings.updateDismissDesc,
                                tint = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }

            // Hero header glass card
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = FrostedCardShape,
                color = frostedCardFill(accent.isDark, accent.isLiteMode),
                border = BorderStroke(1.1.dp, frostedGlassBorder(accent.isDark, accent.isLiteMode)),
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlassSheen(accent.isDark, accent.isLiteMode)
                        .padding(horizontal = 20.dp, vertical = 20.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    RgsiLogoBadge(size = 58.dp, contentDescription = strings.appTitle)
                    Text(
                        text = strings.appTitle,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.ExtraBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = strings.instituteName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                    Text(
                        text = strings.setupHeroSubtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Medium,
                        textAlign = TextAlign.Center
                    )
                }
            }

            // 1. TEACHER VIEW (OPTIONAL) — placed ABOVE Department selection
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("setup_teacher_section"),
                shape = FrostedCardShape,
                color = if (selectedTeacher != null) {
                    if (accent.isDark) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.52f)
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.86f)
                } else {
                    frostedCardFill(accent.isDark, accent.isLiteMode, strong = true)
                },
                border = BorderStroke(
                    width = if (selectedTeacher != null) 1.8.dp else 1.1.dp,
                    color = if (selectedTeacher != null) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        frostedGlassBorder(accent.isDark, accent.isLiteMode)
                    }
                ),
                shadowElevation = 0.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .frostedGlassSheen(accent.isDark, accent.isLiteMode)
                        .padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.PersonSearch,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = strings.setupTeacherStepTitle,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Text(
                        text = strings.setupTeacherHint,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (selectedTeacher != null) {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface.copy(alpha = if (accent.isDark) 0.48f else 0.92f),
                            border = BorderStroke(1.3.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { showTeacherPicker = true }
                                .semantics(mergeDescendants = true) {
                                    selected = true
                                    contentDescription = "${strings.selectedStateBadge}: ${selectedTeacher.displayLabel}"
                                }
                                .testTag("setup_selected_teacher_card")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 10.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                RadioButton(
                                    selected = true,
                                    onClick = null,
                                    colors = RadioButtonDefaults.colors(
                                        selectedColor = MaterialTheme.colorScheme.primary
                                    )
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = selectedTeacher.name,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (selectedTeacher.abbreviation.isNotBlank()) {
                                        Text(
                                            text = selectedTeacher.abbreviation,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                }
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = MaterialTheme.colorScheme.primary
                                ) {
                                    Text(
                                        text = strings.selectedStateBadge,
                                        style = MaterialTheme.typography.labelSmall,
                                        fontWeight = FontWeight.Bold,
                                        color = MaterialTheme.colorScheme.onPrimary,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                    )
                                }
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = {
                                validationError = null
                                showTeacherPicker = true
                            },
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .testTag("setup_choose_teacher_button")
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PersonSearch,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                text = if (selectedTeacher != null) strings.changeTeacherBtn else strings.chooseTeacherBtn,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }

                    TextButton(
                        onClick = {
                            selectedTeacherId = null
                            selectedTeacherName = null
                            selectedTeacherAbbr = null
                            continueWithoutTeacherMode = true
                            validationError = null
                            onTeacherDraftChanged(null)
                            if (deptSectionOffsetY > 0) {
                                scope.launch { scrollState.animateScrollTo(deptSectionOffsetY) }
                            }
                        },
                        modifier = Modifier
                            .align(Alignment.End)
                            .testTag("setup_continue_without_teacher_button")
                    ) {
                        Text(
                            text = if (selectedTeacher != null) {
                                strings.continueWithoutTeacher
                            } else {
                                "${strings.continueWithoutTeacher} ↓"
                            },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }
            }

            // Show department selection ONLY when no teacher is selected (Teacher View needs no department)
            if (selectedTeacher == null) {
                // Divider between Teacher View & Student Department selection
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    HorizontalDivider(modifier = Modifier.weight(1f))
                    Text(
                        text = strings.orDividerLabel,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    HorizontalDivider(modifier = Modifier.weight(1f))
                }

                // 2. DEPARTMENT SELECTION (Student flow when no teacher is chosen)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { deptSectionOffsetY = it.positionInParent().y.roundToInt() }
                        .selectableGroup()
                        .testTag("setup_department_section"),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.School,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = strings.departmentLabel,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }

                activeDepartments.forEach { dept ->
                    val isSelected = selectedDeptId == dept.id
                    val interactionSource = remember(dept.id) { MutableInteractionSource() }
                    val onSelectDept: () -> Unit = {
                        val next = dept.id
                        selectedDeptId = next
                        validationError = null
                        onDepartmentDraftChanged(next)
                    }
                    val cardFill = if (isSelected) {
                        if (accent.isDark) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.58f)
                        } else {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                        }
                    } else {
                        frostedCardFill(accent.isDark, accent.isLiteMode)
                    }
                    val cardBorder = if (isSelected) {
                        BorderStroke(1.8.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        BorderStroke(1.dp, frostedGlassBorder(accent.isDark, accent.isLiteMode))
                    }

                    Surface(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 58.dp)
                            .clip(FrostedCardShape)
                            .selectable(
                                selected = isSelected,
                                interactionSource = interactionSource,
                                indication = ripple(),
                                role = Role.RadioButton,
                                onClick = onSelectDept
                            )
                            .focusable(interactionSource = interactionSource)
                            .onPreviewKeyEvent { keyEvent ->
                                if (keyEvent.type == KeyEventType.KeyUp &&
                                    (keyEvent.key == Key.Enter ||
                                        keyEvent.key == Key.NumPadEnter ||
                                        keyEvent.key == Key.Spacebar)
                                ) {
                                    onSelectDept()
                                    true
                                } else {
                                    false
                                }
                            }
                            .semantics(mergeDescendants = true) {
                                selected = isSelected
                                contentDescription = dept.displayLabel(includeBengali = strings.lang == AppLanguage.BN)
                            }
                            .testTag("setup_dept_${dept.id}"),
                        shape = FrostedCardShape,
                        color = cardFill,
                        border = cardBorder,
                        shadowElevation = 0.dp
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .frostedGlassSheen(accent.isDark, accent.isLiteMode)
                                .padding(horizontal = 14.dp, vertical = 13.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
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
                                    text = dept.nameEn,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isSelected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (dept.nameBn.isNotBlank() && !dept.nameBn.equals(dept.nameEn, ignoreCase = true)) {
                                    Text(
                                        text = dept.nameBn,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.85f)
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
            }

            // Explicit validation banner (only needed in student flow when no department is chosen)
            if (selectedTeacher == null && validationError != null) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.errorContainer,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f)),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("setup_validation_error")
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ErrorOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onErrorContainer,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = validationError!!,
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            color = MaterialTheme.colorScheme.onErrorContainer
                        )
                    }
                }
            }

            Spacer(Modifier.height(2.dp))

            // Primary action button:
            // - Teacher selected -> "View Teacher Schedule →" (opens teacher schedule directly, no dept required)
            // - Student flow -> "Continue →" (validates department selection)
            Button(
                onClick = {
                    if (selectedTeacher != null) {
                        validationError = null
                        onComplete(null, selectedTeacher)
                    } else if (selectedDeptId != null) {
                        validationError = null
                        onComplete(selectedDeptId, null)
                    } else {
                        validationError = strings.selectDepartmentError
                    }
                },
                shape = RoundedCornerShape(18.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("setup_continue_button")
            ) {
                Text(
                    text = if (selectedTeacher != null) strings.continueAsTeacherBtn else strings.setupContinueBtn,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Spacer(Modifier.width(8.dp))
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowForward,
                    contentDescription = null,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(Modifier.height(18.dp))
        }
    }

    if (showTeacherPicker) {
        TeacherPickerDialog(
            teachers = teachers,
            selectedTeacherId = selectedTeacher?.id ?: selectedTeacherId,
            selectedTeacherName = selectedTeacher?.name ?: selectedTeacherName,
            selectedTeacherAbbr = selectedTeacher?.abbreviation ?: selectedTeacherAbbr,
            strings = strings,
            onSelect = { picked ->
                selectedTeacherId = picked.id
                selectedTeacherName = picked.name
                selectedTeacherAbbr = picked.abbreviation
                continueWithoutTeacherMode = false
                validationError = null
                onTeacherDraftChanged(picked)
            },
            onClear = {
                selectedTeacherId = null
                selectedTeacherName = null
                selectedTeacherAbbr = null
                continueWithoutTeacherMode = true
                validationError = null
                onTeacherDraftChanged(null)
            },
            onDismiss = { showTeacherPicker = false }
        )
    }
}
