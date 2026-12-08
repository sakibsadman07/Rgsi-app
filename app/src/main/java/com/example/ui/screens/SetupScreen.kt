package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.outlined.PersonSearch
import androidx.compose.material.icons.outlined.RadioButtonUnchecked
import androidx.compose.material.icons.outlined.School
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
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
 * First-time onboarding setup screen shown once until the user picks EITHER:
 * 1) A Teacher (Teacher View Optional — placed ABOVE Department selection; department is NOT required), OR
 * 2) Continues without a teacher and picks a Department for student routine view.
 * Selection is persisted in DataStore so reopening the app skips setup.
 */
@Composable
fun SetupScreen(
    departments: List<DepartmentEntry>,
    teachers: List<TeacherEntry>,
    strings: AppStrings,
    onToggleLanguage: () -> Unit,
    onComplete: (departmentId: String?, teacherId: String?) -> Unit
) {
    val accent = LocalAccentGradient.current
    val activeDepartments = remember(departments) {
        departments
            .filter { it.active }
            .sortedWith(compareBy<DepartmentEntry> { it.displayOrder }.thenBy { it.nameEn.lowercase() })
    }

    var selectedTeacher by remember { mutableStateOf<TeacherEntry?>(null) }
    var selectedDeptId by remember { mutableStateOf<String?>(null) }
    var showTeacherPicker by remember { mutableStateOf(false) }

    val canContinue = selectedTeacher != null || selectedDeptId != null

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
                .verticalScroll(rememberScrollState())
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
                modifier = Modifier.fillMaxWidth(),
                shape = FrostedCardShape,
                color = if (selectedTeacher != null) {
                    if (accent.isDark) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.50f)
                    else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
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
                            color = MaterialTheme.colorScheme.surface.copy(alpha = if (accent.isDark) 0.45f else 0.90f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.CheckCircle,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(22.dp)
                                )
                                Text(
                                    text = selectedTeacher!!.displayLabel,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.Bold,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { showTeacherPicker = true },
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

                    if (selectedTeacher != null) {
                        TextButton(
                            onClick = { selectedTeacher = null },
                            modifier = Modifier
                                .align(Alignment.End)
                                .testTag("setup_continue_without_teacher_button")
                        ) {
                            Text(
                                text = strings.continueWithoutTeacher,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    } else {
                        Text(
                            text = "• ${strings.continueWithoutTeacher} ↓",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier
                                .padding(top = 2.dp)
                                .testTag("setup_continue_without_teacher_hint")
                        )
                    }
                }
            }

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

            // 2. DEPARTMENT SELECTION (below Teacher View; optional if Teacher is chosen!)
            Column(
                modifier = Modifier.fillMaxWidth(),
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
                    if (selectedTeacher != null) {
                        Text(
                            text = strings.deptOptionalWhenTeacher,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                activeDepartments.forEach { dept ->
                    val isSelected = selectedDeptId == dept.id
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
                            .clip(FrostedCardShape)
                            .clickable {
                                selectedDeptId = if (selectedDeptId == dept.id && selectedTeacher != null) {
                                    null
                                } else {
                                    dept.id
                                }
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
                                .padding(horizontal = 18.dp, vertical = 15.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp)
                        ) {
                            Icon(
                                imageVector = if (isSelected) Icons.Filled.CheckCircle else Icons.Outlined.RadioButtonUnchecked,
                                contentDescription = null,
                                tint = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(23.dp)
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

            Spacer(Modifier.height(4.dp))

            // Primary Continue button (enabled when Teacher OR Department is chosen)
            Button(
                onClick = {
                    if (canContinue) {
                        onComplete(selectedDeptId, selectedTeacher?.id)
                    }
                },
                enabled = canContinue,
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
            selectedTeacherId = selectedTeacher?.id,
            strings = strings,
            onSelect = { picked -> selectedTeacher = picked },
            onClear = { selectedTeacher = null },
            onDismiss = { showTeacherPicker = false }
        )
    }
}
