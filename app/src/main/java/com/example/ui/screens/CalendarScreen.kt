package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.local.ReleaseCalendarEntity
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultPanel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVaultPalette
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun CalendarScreen(
    entries: List<ReleaseCalendarEntity>,
    onBack: () -> Unit,
    onOpenSeries: (Long) -> Unit
) {
    val palette = LocalVaultPalette.current
    val today = remember { LocalDate.now() }
    val zone = remember { ZoneId.systemDefault() }
    var displayedMonth by remember { mutableStateOf(YearMonth.now()) }
    var selectedDate by remember { mutableStateOf(today) }

    val byDate = remember(entries, zone) {
        entries.groupBy { Instant.ofEpochSecond(it.airingAt).atZone(zone).toLocalDate() }
    }
    val timeFmt = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()) }
    val monthFmt = remember { DateTimeFormatter.ofPattern("MMMM yyyy", Locale.getDefault()) }

    val firstDayOfMonth = displayedMonth.atDay(1)
    val startOffset = firstDayOfMonth.dayOfWeek.value - 1
    val daysInMonth = displayedMonth.lengthOfMonth()
    val cells = remember(displayedMonth) {
        List(startOffset) { null } + (1..daysInMonth).map { displayedMonth.atDay(it) }
    }

    val selectedAirings = byDate[selectedDate].orEmpty()

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgPrimary),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Text(
                    text = displayedMonth.format(monthFmt),
                    style = MaterialTheme.typography.headlineSmall,
                    color = palette.textPrimary
                )
                Row {
                    IconButton(onClick = { displayedMonth = displayedMonth.minusMonths(1) }) {
                        Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous month", tint = palette.textPrimary)
                    }
                    IconButton(onClick = { displayedMonth = displayedMonth.plusMonths(1) }) {
                        Icon(Icons.Rounded.ChevronRight, contentDescription = "Next month", tint = palette.textPrimary)
                    }
                }
            }
        }

        item {
            VaultPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        listOf("MON", "TUE", "WED", "THU", "FRI", "SAT", "SUN").forEach { d ->
                            Text(
                                text = d,
                                style = MaterialTheme.typography.labelSmall,
                                color = palette.textMuted,
                                modifier = Modifier.weight(1f).padding(vertical = 4.dp),
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )
                        }
                    }
                    cells.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            week.forEach { date ->
                                if (date == null) {
                                    Spacer(Modifier.weight(1f).aspectRatio(1f))
                                } else {
                                    val count = byDate[date]?.size ?: 0
                                    val isToday = date == today
                                    val isSelected = date == selectedDate
                                    Surface(
                                        onClick = { selectedDate = date },
                                        shape = RoundedCornerShape(8.dp),
                                        color = when {
                                            isSelected -> palette.accent.copy(alpha = 0.2f)
                                            count > 0 -> palette.bgRaised
                                            else -> palette.bgPrimary
                                        },
                                        border = BorderStroke(
                                            width = if (isSelected || isToday) 1.5.dp else 1.dp,
                                            color = when {
                                                isSelected -> palette.accent
                                                isToday -> palette.chipText
                                                else -> palette.border
                                            }
                                        ),
                                        modifier = Modifier.weight(1f).aspectRatio(1f)
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.Center
                                        ) {
                                            Text(
                                                text = date.dayOfMonth.toString(),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontFamily = JetBrainsMonoFontFamily,
                                                    fontWeight = if (isToday || isSelected) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = if (isSelected || isToday) palette.textPrimary else palette.textSecondary
                                            )
                                            if (count > 0) {
                                                Text(
                                                    text = "•$count",
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = palette.chipText
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                            repeat(7 - week.size) {
                                Spacer(Modifier.weight(1f).aspectRatio(1f))
                            }
                        }
                    }
                }
            }
        }

        item {
            SectionHeader(
                tag = "SCHEDULE",
                title = selectedDate.format(DateTimeFormatter.ofPattern("EEE, d MMM yyyy", Locale.getDefault()))
            )
        }

        if (selectedAirings.isEmpty()) {
            item {
                VaultPanel(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "No saved broadcasts on this date.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textSecondary,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
        } else {
            items(selectedAirings, key = { "${it.mediaId}_${it.episode}" }) { item ->
                val localTime = Instant.ofEpochSecond(item.airingAt).atZone(zone).toLocalTime().format(timeFmt)
                VaultPanel(
                    onClick = item.franchiseId?.let { id -> { onOpenSeries(id) } },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(14.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(item.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("Episode ${item.episode} · $localTime local time", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                        }
                        StatusPill(text = "EP ${item.episode}", tone = palette.chipText)
                    }
                }
            }
        }
    }
}
