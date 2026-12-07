package com.example.ui.components

import android.content.Intent
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.EventBusy
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material.icons.outlined.FreeBreakfast
import androidx.compose.material.icons.outlined.MeetingRoom
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.School
import androidx.compose.material.icons.outlined.StickyNote2
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ClassStatus
import com.example.data.DefaultScheduleData
import com.example.data.RoutineEntry
import com.example.data.parseHexColor
import com.example.ui.theme.LocalAccentGradient
import com.example.ui.theme.StatusLiveBg
import com.example.ui.theme.StatusLiveBgDark
import com.example.ui.theme.StatusLiveFg
import com.example.ui.theme.StatusLiveFgDark
import com.example.ui.theme.StatusWarnBg
import com.example.ui.theme.StatusWarnBgDark
import com.example.ui.theme.StatusWarnFg
import com.example.ui.theme.StatusWarnFgDark
import com.example.ui.theme.subjectBadgeBg
import com.example.ui.theme.subjectBadgeFg
import com.example.ui.theme.subjectCardBorder
import com.example.util.AppStrings
import com.example.util.LocaleUtils

/**
 * Displays the exact uploaded RGSI INSIDER institute emblem without stretching,
 * placed inside a clean white circular badge with a graceful fallback icon if unavailable.
 */
@Composable
fun RgsiLogoBadge(
    size: Dp = 36.dp,
    modifier: Modifier = Modifier,
    contentDescription: String = "RGSI INSIDER logo"
) {
    val context = LocalContext.current
    val hasLogoDrawable = remember(context) {
        try {
            context.resources.getResourceTypeName(R.drawable.rgsi_logo) == "drawable"
        } catch (_: Exception) {
            false
        }
    }
    Surface(
        modifier = modifier.size(size),
        shape = CircleShape,
        color = Color.White,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.65f)),
        shadowElevation = 1.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight()
                .padding((size.value * 0.08f).dp),
            contentAlignment = Alignment.Center
        ) {
            if (hasLogoDrawable) {
                Image(
                    painter = painterResource(id = R.drawable.rgsi_logo),
                    contentDescription = contentDescription,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxWidth()
                        .fillMaxHeight()
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.School,
                    contentDescription = contentDescription,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(size * 0.56f)
                )
            }
        }
    }
}

/**
 * Clean, eye-friendly subtle gradient + faint surveying contour arcs & grid crosshairs.
 * Automatically disabled in Lite performance mode for maximum efficiency.
 */
@Composable
fun RgsiPatternBackground(
    modifier: Modifier = Modifier,
    contentAlignment: Alignment = Alignment.TopStart,
    content: @Composable BoxScope.() -> Unit
) {
    val accent = LocalAccentGradient.current
    val baseBg = MaterialTheme.colorScheme.background
    val isDark = accent.isDark

    val bgModifier = if (accent.isLiteMode) {
        modifier.background(baseBg)
    } else {
        val topTint = accent.start.copy(alpha = if (isDark) 0.11f else 0.07f)
        val bottomTint = accent.end.copy(alpha = if (isDark) 0.08f else 0.05f)
        val lineColor = accent.start.copy(alpha = if (isDark) 0.085f else 0.065f)
        val crossColor = accent.end.copy(alpha = if (isDark) 0.07f else 0.05f)
        modifier
            .background(baseBg)
            .drawBehind {
                // Soft diagonal ambient wash
                drawRect(
                    brush = Brush.linearGradient(
                        colors = listOf(topTint, Color.Transparent, bottomTint),
                        start = Offset.Zero,
                        end = Offset(size.width, size.height)
                    )
                )

                // Faint surveying topographic concentric rings (top-right)
                val trCenter = Offset(size.width * 0.94f, size.height * 0.08f)
                val ringStroke = Stroke(width = 1.dp.toPx())
                listOf(0.22f, 0.34f, 0.46f, 0.58f).forEach { factor ->
                    drawCircle(
                        color = lineColor,
                        radius = size.minDimension * factor,
                        center = trCenter,
                        style = ringStroke
                    )
                }

                // Faint bottom-left contour arcs
                val blCenter = Offset(size.width * 0.06f, size.height * 0.92f)
                listOf(0.20f, 0.33f, 0.46f).forEach { factor ->
                    drawCircle(
                        color = crossColor,
                        radius = size.minDimension * factor,
                        center = blCenter,
                        style = ringStroke
                    )
                }

                // Subtle survey coordinate crosshairs grid
                val step = 56.dp.toPx()
                val arm = 3.dp.toPx()
                val crossStroke = 0.8.dp.toPx()
                var y = step * 0.6f
                while (y < size.height) {
                    var x = step * 0.6f
                    while (x < size.width) {
                        drawLine(
                            color = crossColor,
                            start = Offset(x - arm, y),
                            end = Offset(x + arm, y),
                            strokeWidth = crossStroke
                        )
                        drawLine(
                            color = crossColor,
                            start = Offset(x, y - arm),
                            end = Offset(x, y + arm),
                            strokeWidth = crossStroke
                        )
                        x += step
                    }
                    y += step
                }
            }
    }

    Box(
        modifier = bgModifier,
        contentAlignment = contentAlignment,
        content = content
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun RoutinePeriodCard(
    entry: RoutineEntry,
    strings: AppStrings,
    modifier: Modifier = Modifier,
    status: ClassStatus? = null,
    showBreakdownDefault: Boolean = false
) {
    val accent = LocalAccentGradient.current
    val subjectColor = DefaultScheduleData.resolveSubjectColor(entry.subject, entry.subjectColorHex)
    var expanded by remember(entry.id) { mutableStateOf(showBreakdownDefault) }
    val subSlots = remember(entry.startPeriod, entry.endPeriod) {
        LocaleUtils.subPeriodBreakdown(entry)
    }

    if (entry.freePeriod) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .testTag("free_period_card_${entry.id}"),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FreeBreakfast,
                        contentDescription = strings.freePeriodLabel,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = LocaleUtils.periodLabel(entry, strings.lang),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "• ${LocaleUtils.formatTimeRange(entry.startTime, entry.endTime, strings.lang)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = strings.freePeriodLabel,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = strings.freePeriodDesc,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)
                    )
                }
                if (status != null) {
                    StatusBadge(status = status, strings = strings)
                }
            }
        }
        return
    }

    val borderColor = if (status == ClassStatus.LIVE) {
        if (accent.isDark) StatusLiveFgDark.copy(alpha = 0.78f) else StatusLiveFg.copy(alpha = 0.65f)
    } else {
        subjectCardBorder(subjectColor, accent.isDark, MaterialTheme.colorScheme.outlineVariant)
    }
    val badgeBg = subjectBadgeBg(subjectColor, accent.isDark)
    val badgeFg = subjectBadgeFg(subjectColor, accent.isDark)

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("routine_card_${entry.id}")
            .then(
                if (entry.isCombined) {
                    Modifier.clickable { expanded = !expanded }
                } else Modifier
            ),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        shadowElevation = if (accent.isDark || accent.isLiteMode) 0.dp else 1.5.dp,
        border = BorderStroke(if (status == ClassStatus.LIVE) 1.5.dp else 1.dp, borderColor)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
        ) {
            // Crisp subject-color left accent stripe
            Box(
                modifier = Modifier
                    .width(6.dp)
                    .fillMaxHeight()
                    .background(subjectColor)
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                // Top metadata row: period badge + duration + status chip (wraps cleanly on narrow screens)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FlowRow(
                        modifier = Modifier.weight(1f),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = badgeBg,
                            border = BorderStroke(0.6.dp, subjectColor.copy(alpha = if (accent.isDark) 0.4f else 0.25f))
                        ) {
                            Text(
                                text = LocaleUtils.periodLabel(entry, strings.lang),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = badgeFg,
                                maxLines = 1,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                            )
                        }
                        Text(
                            text = LocaleUtils.durationLabel(entry, strings.lang),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.CenterVertically)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        if (status != null) {
                            StatusBadge(status = status, strings = strings)
                        }
                        if (entry.isCombined) {
                            Icon(
                                imageVector = if (expanded) Icons.Outlined.ExpandLess else Icons.Outlined.ExpandMore,
                                contentDescription = strings.combinedBreakdown,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }

                // Subject title
                Text(
                    text = entry.subject,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )

                // Time + Room row
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    MetaIconText(
                        icon = Icons.Outlined.Schedule,
                        text = LocaleUtils.formatTimeRange(entry.startTime, entry.endTime, strings.lang)
                    )
                    if (entry.room.isNotBlank()) {
                        MetaIconText(
                            icon = Icons.Outlined.MeetingRoom,
                            text = "${strings.room}: ${LocaleUtils.localizeDigits(entry.room, strings.lang)}"
                        )
                    }
                }

                // Teacher + Note row
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (entry.teacher.isNotBlank()) {
                        val teacherLabel = if (entry.teacherCode.isNotBlank()) {
                            "${entry.teacher} (${entry.teacherCode})"
                        } else entry.teacher
                        MetaIconText(
                            icon = Icons.Outlined.Person,
                            text = teacherLabel
                        )
                    }
                    if (!entry.note.isNullOrBlank()) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.StickyNote2,
                                    contentDescription = strings.note,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(13.dp)
                                )
                                Text(
                                    text = entry.note,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Combined 45-min slot breakdown
                if (entry.isCombined && subSlots.isNotEmpty()) {
                    if (accent.isLiteMode) {
                        if (expanded) {
                            SubPeriodBreakdownChips(subSlots, subjectColor, strings)
                        }
                    } else {
                        AnimatedVisibility(visible = expanded) {
                            SubPeriodBreakdownChips(subSlots, subjectColor, strings)
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SubPeriodBreakdownChips(
    subSlots: List<Triple<Int, String, String>>,
    subjectColor: Color,
    strings: AppStrings
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = strings.combinedBreakdown,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            subSlots.forEach { (period, start, end) ->
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                    border = BorderStroke(0.5.dp, subjectColor.copy(alpha = 0.35f))
                ) {
                    Text(
                        text = "P${LocaleUtils.num(period, strings.lang)} • ${LocaleUtils.formatTimeRange(start, end, strings.lang)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun MetaIconText(
    icon: ImageVector,
    text: String,
    tint: Color = MaterialTheme.colorScheme.onSurfaceVariant
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodySmall,
            color = tint
        )
    }
}

@Composable
fun StatusBadge(
    status: ClassStatus,
    strings: AppStrings
) {
    val isDark = LocalAccentGradient.current.isDark
    val (bg, fg, label) = when (status) {
        ClassStatus.LIVE -> Triple(
            if (isDark) StatusLiveBgDark else StatusLiveBg,
            if (isDark) StatusLiveFgDark else StatusLiveFg,
            strings.statusLive
        )
        ClassStatus.UPCOMING -> Triple(
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
            strings.statusUpcoming
        )
        ClassStatus.FINISHED -> Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            strings.statusFinished
        )
    }
    Surface(
        shape = RoundedCornerShape(999.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (status == ClassStatus.LIVE) {
                Box(
                    modifier = Modifier
                        .size(6.dp)
                        .clip(CircleShape)
                        .background(fg)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                fontWeight = FontWeight.SemiBold,
                color = fg
            )
        }
    }
}

@Composable
fun SyncStatusBanner(
    isFromCache: Boolean,
    isFromCloud: Boolean,
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val isDark = LocalAccentGradient.current.isDark
    if (!isFromCache && isFromCloud) return

    val (bg, fg, label) = if (isFromCache) {
        Triple(
            if (isDark) StatusWarnBgDark else StatusWarnBg,
            if (isDark) StatusWarnFgDark else StatusWarnFg,
            strings.offlineBanner
        )
    } else {
        Triple(
            MaterialTheme.colorScheme.surfaceVariant,
            MaterialTheme.colorScheme.onSurfaceVariant,
            strings.bundledBanner
        )
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("sync_status_banner"),
        shape = RoundedCornerShape(12.dp),
        color = bg
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Icons.Outlined.CloudOff,
                contentDescription = label,
                tint = fg,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = fg
            )
        }
    }
}

@Composable
fun EmptyStateCard(
    title: String,
    subtitle: String,
    icon: ImageVector = Icons.Outlined.EventBusy,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(26.dp)
                )
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun CreditFooter(
    strings: AppStrings,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = strings.createdBy,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.primary,
            textDecoration = TextDecoration.Underline,
            modifier = Modifier
                .clip(RoundedCornerShape(8.dp))
                .clickable {
                    try {
                        val intent = Intent(Intent.ACTION_VIEW, Uri.parse(DefaultScheduleData.CREDIT_URL))
                        context.startActivity(intent)
                    } catch (_: Exception) {
                        // Safe no-op if no browser is installed
                    }
                }
                .padding(horizontal = 12.dp, vertical = 6.dp)
                .testTag("credit_link")
        )
    }
}
