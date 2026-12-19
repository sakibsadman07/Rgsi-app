package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.outlined.Campaign
import androidx.compose.material.icons.outlined.GppBad
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.NoticeEntry
import com.example.data.SyncSnapshot
import com.example.data.UiState
import androidx.compose.foundation.background
import androidx.compose.ui.graphics.Color
import com.example.ui.components.CompactScheduleCardShell
import com.example.ui.components.CreditFooter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.SyncStatusBanner
import com.example.ui.theme.GlassElectricBlue
import com.example.ui.theme.GlassElectricBlueSoft
import com.example.ui.theme.LocalAccentGradient
import com.example.util.AppStrings
import com.example.util.LocaleUtils

@Composable
fun NoticesScreen(
    noticesState: UiState<SyncSnapshot<NoticeEntry>>,
    strings: AppStrings
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .testTag("notices_screen"),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        when (noticesState) {
            is UiState.Loading -> {
                item(key = "loading") {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 36.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            is UiState.Error -> {
                item(key = "error") {
                    EmptyStateCard(title = "Error", subtitle = noticesState.message)
                }
            }

            is UiState.Success -> {
                val snap = noticesState.data
                if (snap.isFromCache || !snap.isFromCloud) {
                    item(key = "sync") {
                        SyncStatusBanner(snap.isFromCache, snap.isFromCloud, strings)
                    }
                }
                if (snap.items.isEmpty()) {
                    item(key = "empty") {
                        EmptyStateCard(
                            title = strings.deptNoticesEmptyTitle,
                            subtitle = strings.noNoticesDesc,
                            icon = Icons.Outlined.Campaign
                        )
                    }
                } else {
                    items(snap.items, key = { it.id }, contentType = { "notice_card" }) { notice ->
                        NoticeCard(notice = notice, strings = strings)
                    }
                }
            }
        }

        item(key = "footer") {
            CreditFooter(strings = strings)
        }
    }
}

@Composable
private fun NoticeCard(
    notice: NoticeEntry,
    strings: AppStrings
) {
    val accent = LocalAccentGradient.current
    val blueAccent = if (accent.isDark) GlassElectricBlueSoft else GlassElectricBlue
    CompactScheduleCardShell(
        accentColor = if (notice.pinned) blueAccent else null,
        isLive = false,
        isMuted = false,
        modifier = Modifier.testTag("notice_card_${notice.id}"),
        horizontalPadding = 16.dp,
        verticalPadding = 14.dp,
        verticalSpacing = 9.dp
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            val publishedText = remember(notice.publishedDateIso, strings.lang) {
                LocaleUtils.formatIsoDate(notice.publishedDateIso, strings.lang)
            }
            Text(
                text = publishedText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            if (notice.pinned) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(
                            blueAccent.copy(alpha = if (accent.isDark) 0.16f else 0.12f)
                        )
                        .padding(horizontal = 7.dp, vertical = 3.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.PushPin,
                            contentDescription = strings.pinned,
                            tint = if (accent.isDark) blueAccent else Color(0xFF1D4ED8),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = strings.pinned,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.SemiBold,
                            color = if (accent.isDark) blueAccent else Color(0xFF1D4ED8)
                        )
                    }
                }
            }
        }

            Text(
                text = notice.title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.onSurface
            )

            Text(
                text = notice.body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            val rawUrl = notice.imageUrl?.trim()
            if (!rawUrl.isNullOrEmpty()) {
                if (LocaleUtils.isSafeNoticeImageUrl(rawUrl)) {
                    AsyncImage(
                        model = rawUrl,
                        contentDescription = notice.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 140.dp, max = 260.dp)
                            .clip(RoundedCornerShape(12.dp))
                    )
                } else {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.GppBad,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = strings.unsafeImageBlocked,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

        if (notice.authorName.isNotBlank()) {
            Text(
                text = "— ${notice.authorName}",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
