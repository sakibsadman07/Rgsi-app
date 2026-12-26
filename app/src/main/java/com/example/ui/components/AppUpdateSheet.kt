package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.ui.theme.LocalAccentGradient
import com.example.util.AppStrings
import com.example.util.AppUpdateInfo
import com.example.util.LocaleUtils
import com.example.util.UpdateDownloadState
import java.util.Locale

private sealed class ReleaseNoteLine {
    data class Heading(val text: String) : ReleaseNoteLine()
    data class Bullet(val text: String) : ReleaseNoteLine()
}

private fun parseReleaseNotes(raw: String, versionName: String, strings: AppStrings): List<ReleaseNoteLine> {
    val lines = raw.lineSequence()
        .map { it.trim() }
        .filter { it.isNotEmpty() }
        .toList()
    if (lines.isEmpty()) {
        return listOf(
            ReleaseNoteLine.Heading(strings.updateWhatsNewTitle(versionName)),
            ReleaseNoteLine.Bullet(strings.updateNoNotes)
        )
    }

    val parsed = mutableListOf<ReleaseNoteLine>()
    var sawHeading = false
    for (line in lines) {
        val strippedHeading = line.trimStart('#').trim()
        val isMarkdownHeading = line.startsWith("#") ||
            strippedHeading.startsWith("what's new", ignoreCase = true) ||
            strippedHeading.startsWith("whats new", ignoreCase = true) ||
            strippedHeading.startsWith("নতুন যা আছে")
        if (isMarkdownHeading) {
            sawHeading = true
            parsed.add(ReleaseNoteLine.Heading(strippedHeading))
        } else {
            val clean = line
                .removePrefix("- ")
                .removePrefix("* ")
                .removePrefix("• ")
                .trim()
            if (clean.isNotEmpty()) {
                parsed.add(ReleaseNoteLine.Bullet(clean))
            }
        }
    }

    if (!sawHeading) {
        parsed.add(0, ReleaseNoteLine.Heading(strings.updateWhatsNewTitle(versionName)))
    }
    return parsed
}

private fun formatBytesMb(bytes: Long): String {
    val mb = bytes.toDouble() / (1024.0 * 1024.0)
    return String.format(Locale.US, "%.1f MB", mb)
}

/**
 * Modern bottom-sheet update dialog inspired by clean mobile update prompts:
 * - Drag handle at top, rounded top corners, frosted dark or crisp light surface.
 * - App emblem + live status title ("New update available" / "Downloading..." / "Ready to install")
 *   + muted "RGSI INSIDER <version>" subtitle.
 * - Scrollable bulleted "What's new" notes.
 * - Live inline download progress bar, unknown-apps permission prompt, and direct Install button
 *   so users download and start installing straight from this same sheet.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppUpdateBottomSheet(
    info: AppUpdateInfo,
    downloadState: UpdateDownloadState,
    strings: AppStrings,
    onDismiss: () -> Unit,
    onStartDownload: () -> Unit,
    onCancelDownload: () -> Unit,
    onInstallClick: () -> Unit,
    onOpenInstallSettings: () -> Unit,
    onOpenReleasesFallback: () -> Unit
) {
    val accent = LocalAccentGradient.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val noteLines = remember(info.notes, info.versionName, strings.lang) {
        parseReleaseNotes(info.notes, info.versionName, strings)
    }

    val sheetContainerColor = when {
        accent.isDark && !accent.isLiteMode -> Color(0xEB101114)
        accent.isDark -> Color(0xFF141518)
        else -> MaterialTheme.colorScheme.surface
    }
    val scrimColor = if (accent.isDark) Color.Black.copy(alpha = 0.62f) else Color.Black.copy(alpha = 0.42f)

    val headerTitle = when (downloadState) {
        is UpdateDownloadState.ReadyToInstall -> strings.updateReadyToInstallTitle
        is UpdateDownloadState.Downloading -> strings.updateDownloadingTitle
        is UpdateDownloadState.NeedsInstallPermission -> strings.updateAllowInstallTitle
        else -> strings.updateBannerTitle
    }
    val primaryButtonBg = if (accent.isDark) Color.White else MaterialTheme.colorScheme.primary
    val primaryButtonFg = if (accent.isDark) Color(0xFF0E0F12) else MaterialTheme.colorScheme.onPrimary

    ModalBottomSheet(
        onDismissRequest = {
            if (downloadState is UpdateDownloadState.Downloading) {
                onCancelDownload()
            }
            onDismiss()
        },
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = sheetContainerColor,
        contentColor = MaterialTheme.colorScheme.onSurface,
        scrimColor = scrimColor,
        dragHandle = {
            Box(
                modifier = Modifier
                    .padding(top = 12.dp, bottom = 6.dp)
                    .size(width = 40.dp, height = 4.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f))
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 22.dp)
                .padding(top = 8.dp, bottom = 18.dp)
                .testTag("update_bottom_sheet")
        ) {
            // Header row: App emblem + Title + Version subtitle
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                RgsiLogoBadge(
                    size = 44.dp,
                    contentDescription = strings.appTitle
                )
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Text(
                        text = headerTitle,
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${strings.appTitle} ${LocaleUtils.localizeDigits(info.versionName, strings.lang)}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            Spacer(Modifier.height(18.dp))

            // Scrollable "What's new" release notes list
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                noteLines.forEachIndexed { idx, line ->
                    when (line) {
                        is ReleaseNoteLine.Heading -> {
                            if (idx > 0) Spacer(Modifier.height(10.dp))
                            Text(
                                text = line.text,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        is ReleaseNoteLine.Bullet -> {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Text(
                                    text = "•",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    lineHeight = 22.sp
                                )
                                Text(
                                    text = line.text,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.84f),
                                    lineHeight = 21.sp,
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }
                }
            }

            // Live inline status panel (Download progress / Permission prompt / Error)
            when (downloadState) {
                is UpdateDownloadState.Downloading -> {
                    Spacer(Modifier.height(16.dp))
                    val progress = downloadState.progress
                    if (progress != null) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .testTag("update_download_progress_bar"),
                            color = primaryButtonBg,
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                            strokeCap = StrokeCap.Round
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(CircleShape)
                                .testTag("update_download_progress_bar"),
                            color = primaryButtonBg,
                            trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.14f),
                            strokeCap = StrokeCap.Round
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val sizeText = when {
                            downloadState.bytesDownloaded <= 0L -> strings.updatePreparingDownload
                            downloadState.totalBytes > 0L -> {
                                "${formatBytesMb(downloadState.bytesDownloaded)} / ${formatBytesMb(downloadState.totalBytes)}"
                            }
                            else -> formatBytesMb(downloadState.bytesDownloaded)
                        }
                        Text(
                            text = sizeText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (progress != null) {
                            Text(
                                text = "${(progress * 100).toInt()}%",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                    }
                }

                is UpdateDownloadState.NeedsInstallPermission -> {
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Security,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier
                                    .padding(top = 2.dp)
                                    .size(20.dp)
                            )
                            Text(
                                text = strings.updateAllowInstallDesc,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                is UpdateDownloadState.Error -> {
                    Spacer(Modifier.height(16.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.85f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f))
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.Top
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier
                                        .padding(top = 1.dp)
                                        .size(18.dp)
                                )
                                    val baseMsg = if (downloadState.isInstallError) {
                                        strings.updateInstallFailed
                                    } else {
                                        strings.updateDownloadFailed
                                    }
                                    Text(
                                        text = if (!downloadState.detail.isNullOrBlank()) {
                                            "$baseMsg (${downloadState.detail})"
                                        } else baseMsg,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.weight(1f)
                                    )
                            }
                            TextButton(
                                onClick = onOpenReleasesFallback,
                                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text(
                                    text = strings.updateOpenPageBtn,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onErrorContainer
                                )
                                Spacer(Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Outlined.OpenInNew,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onErrorContainer,
                                    modifier = Modifier.size(14.dp)
                                )
                            }
                        }
                    }
                }

                else -> Unit
            }

            Spacer(Modifier.height(20.dp))

            // Bottom action row: Later / Cancel  +  bold pill Download / Install
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        if (downloadState is UpdateDownloadState.Downloading) {
                            onCancelDownload()
                        } else {
                            onDismiss()
                        }
                    },
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("update_dialog_later_btn")
                ) {
                    Text(
                        text = if (downloadState is UpdateDownloadState.Downloading) {
                            strings.updateCancelBtn
                        } else {
                            strings.updateLaterBtn
                        },
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }

                Spacer(Modifier.width(10.dp))

                when (downloadState) {
                    is UpdateDownloadState.Downloading -> {
                        val pct = downloadState.progress?.let { "${(it * 100).toInt()}%" } ?: "..."
                        Button(
                            onClick = {},
                            enabled = false,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                disabledContainerColor = primaryButtonBg.copy(alpha = 0.22f),
                                disabledContentColor = MaterialTheme.colorScheme.onSurface
                            ),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_dialog_download_btn")
                        ) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = pct,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    is UpdateDownloadState.ReadyToInstall -> {
                        Button(
                            onClick = onInstallClick,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryButtonBg,
                                contentColor = primaryButtonFg
                            ),
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_dialog_install_btn")
                        ) {
                            Text(
                                text = strings.updateInstallBtn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    is UpdateDownloadState.NeedsInstallPermission -> {
                        Button(
                            onClick = onOpenInstallSettings,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryButtonBg,
                                contentColor = primaryButtonFg
                            ),
                            contentPadding = PaddingValues(horizontal = 24.dp, vertical = 12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_dialog_permission_btn")
                        ) {
                            Text(
                                text = strings.updateOpenSettingsBtn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    is UpdateDownloadState.Error -> {
                        Button(
                            onClick = onStartDownload,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryButtonBg,
                                contentColor = primaryButtonFg
                            ),
                            contentPadding = PaddingValues(horizontal = 26.dp, vertical = 12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_dialog_download_btn")
                        ) {
                            Text(
                                text = strings.updateRetryBtn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    UpdateDownloadState.Idle -> {
                        Button(
                            onClick = onStartDownload,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = primaryButtonBg,
                                contentColor = primaryButtonFg
                            ),
                            contentPadding = PaddingValues(horizontal = 28.dp, vertical = 12.dp),
                            modifier = Modifier
                                .heightIn(min = 48.dp)
                                .testTag("update_dialog_download_btn")
                        ) {
                            Text(
                                text = strings.updateDownloadBtn,
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }
            }
        }
    }
}
