package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Weekend
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.ClassDay
import com.example.data.RoutineEntry
import com.example.data.SyncSnapshot
import com.example.data.UiState
import com.example.ui.components.CreditFooter
import com.example.ui.components.EmptyStateCard
import com.example.ui.components.RoutinePeriodCard
import com.example.ui.components.SyncStatusBanner
import com.example.util.AppStrings
import com.example.util.LocaleUtils
import java.util.Calendar

@Composable
fun RoutineScreen(
    routineState: UiState<SyncSnapshot<RoutineEntry>>,
    nowMillis: Long,
    strings: AppStrings
) {
    val todayDay = remember(nowMillis / 60_000L) {
        val cal = Calendar.getInstance().apply { timeInMillis = nowMillis }
        ClassDay.fromCalendarDay(cal.get(Calendar.DAY_OF_WEEK))
    }
    var selectedDay by remember { mutableStateOf(todayDay) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .testTag("routine_screen")
    ) {
        // Horizontal Sunday–Saturday selector pills
        LazyRow(
            modifier = Modifier.fillMaxWidth(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            items(ClassDay.entries, key = { it.key }) { day ->
                val isSelected = day == selectedDay
                val isToday = day == todayDay
                FilterChip(
                    selected = isSelected,
                    onClick = { selectedDay = day },
                    label = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = LocaleUtils.dayName(day, strings.lang, short = true),
                                fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium
                            )
                            if (isToday) {
                                Text("•", fontWeight = FontWeight.Bold)
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = FilterChipDefaults.filterChipColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        labelColor = MaterialTheme.colorScheme.onSurface,
                        selectedContainerColor = MaterialTheme.colorScheme.primary,
                        selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    border = FilterChipDefaults.filterChipBorder(
                        enabled = true,
                        selected = isSelected,
                        borderColor = MaterialTheme.colorScheme.outlineVariant,
                        selectedBorderColor = MaterialTheme.colorScheme.primary
                    ),
                    modifier = Modifier.testTag("routine_day_chip_${day.key.lowercase()}")
                )
            }
        }

        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "day_header") {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surface,
                    contentColor = MaterialTheme.colorScheme.onSurface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = LocaleUtils.dayName(selectedDay, strings.lang),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = if (selectedDay.isWeekend) {
                                strings.noClassesLabel
                            } else {
                                LocaleUtils.formatTimeRange("08:00", "13:15", strings.lang)
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            when (routineState) {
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
                        EmptyStateCard(title = "Error", subtitle = routineState.message)
                    }
                }

                is UiState.Success -> {
                    val snap = routineState.data
                    if (snap.isFromCache || !snap.isFromCloud) {
                        item(key = "sync_banner") {
                            SyncStatusBanner(snap.isFromCache, snap.isFromCloud, strings)
                        }
                    }

                    val entries = snap.items
                        .filter { it.dayOfWeek.equals(selectedDay.key, ignoreCase = true) }
                        .sortedBy { it.startPeriod }

                    if (selectedDay.isWeekend || entries.isEmpty()) {
                        item(key = "weekend_empty") {
                            EmptyStateCard(
                                title = strings.weekendTitle,
                                subtitle = strings.weekendDesc,
                                icon = Icons.Outlined.Weekend,
                                modifier = Modifier.testTag("routine_weekend_card")
                            )
                        }
                    } else {
                        items(entries, key = { it.id }) { entry ->
                            val isViewingToday = selectedDay == todayDay
                            val liveStatus = if (isViewingToday) {
                                LocaleUtils.computeClassStatus(entry, nowMillis)
                            } else null
                            RoutinePeriodCard(
                                entry = entry,
                                strings = strings,
                                status = liveStatus,
                                nowMillis = if (isViewingToday) nowMillis else null,
                                showBreakdownDefault = entry.isCombined
                            )
                        }
                    }
                }
            }

            item(key = "footer") {
                CreditFooter(strings = strings)
            }
        }
    }
}
