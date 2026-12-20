package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.ViewList
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Explore
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.R
import com.example.core.AnimeParser
import com.example.core.SeriesGroup
import com.example.data.local.ReleaseCalendarEntity
import com.example.data.repository.AppPreferences
import com.example.ui.LibrarySort
import com.example.ui.VaultUiState
import com.example.ui.components.BrandMonogram
import com.example.ui.components.FilterChipPill
import com.example.ui.components.PosterArt
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultPanel
import com.example.ui.components.VaultPrimaryButton
import com.example.ui.components.VaultSecondaryButton
import com.example.ui.components.storageStateLabel
import com.example.ui.components.watchStatusLabel
import com.example.ui.theme.JetBrainsMonoFontFamily
import com.example.ui.theme.LocalVaultPalette
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun LibraryScreen(
    groups: List<SeriesGroup>,
    allGroupsCount: Int,
    calendarEntries: List<ReleaseCalendarEntity>,
    uiState: VaultUiState,
    preferences: AppPreferences,
    onSearchChange: (String) -> Unit,
    onWatchFilterChange: (String) -> Unit,
    onStorageFilterChange: (String) -> Unit,
    onSortChange: (LibrarySort) -> Unit,
    onToggleCompact: () -> Unit,
    onRefresh: () -> Unit,
    onShiftWeek: (Int) -> Unit,
    onOpenSeries: (Long) -> Unit,
    onOpenAddDialog: () -> Unit,
    onOpenCalendar: () -> Unit,
    onOpenDiscover: () -> Unit,
    onOpenImportTxt: () -> Unit,
    onOpenStorage: () -> Unit
) {
    val palette = LocalVaultPalette.current
    var showSortMenu by remember { mutableStateOf(false) }

    val continueCandidate = remember(groups) {
        groups.maxByOrNull { it.representative.lastPlayedAt ?: 0L }
            ?.takeIf { (it.representative.lastPlayedAt ?: 0L) > 0L }
            ?: groups.firstOrNull { it.representative.watchStatus == "WATCHING" }
            ?: groups.firstOrNull()
    }
    val updatedGroups = remember(groups) { groups.filter { it.hasNewUpdate } }

    val today = remember { LocalDate.now() }
    val weekStart = remember(today, uiState.weekOffset) {
        today.minusDays((today.dayOfWeek.value - 1).toLong()).plusWeeks(uiState.weekOffset.toLong())
    }
    val weekDays = remember(weekStart) { (0..6).map { weekStart.plusDays(it.toLong()) } }
    val zone = remember { ZoneId.systemDefault() }
    val airingsByDate = remember(calendarEntries, zone) {
        calendarEntries.groupBy { Instant.ofEpochSecond(it.airingAt).atZone(zone).toLocalDate() }
    }
    val dateRangeLabel = remember(weekStart) {
        val fmt = DateTimeFormatter.ofPattern("d MMM", Locale.getDefault())
        "${weekStart.format(fmt)} – ${weekStart.plusDays(6).format(fmt)} ${weekStart.plusDays(6).year}"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgPrimary),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top Brand + Action bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    BrandMonogram(size = 38.dp)
                    Spacer(Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "Anime Vault",
                            style = MaterialTheme.typography.titleLarge,
                            color = palette.textPrimary
                        )
                        Text(
                            text = "$allGroupsCount series indexed",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textMuted
                        )
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onRefresh,
                        modifier = Modifier.testTag("refresh_button")
                    ) {
                        if (uiState.isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = palette.accent
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh metadata",
                                tint = palette.textPrimary
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    VaultPrimaryButton(
                        text = "Add",
                        onClick = onOpenAddDialog,
                        icon = { Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp)) },
                        modifier = Modifier.testTag("add_anime_button")
                    )
                }
            }
        }

        // Search Bar
        item {
            OutlinedTextField(
                value = uiState.searchQuery,
                onValueChange = onSearchChange,
                placeholder = { Text("Search by English or Romaji title…", maxLines = 1, overflow = TextOverflow.Ellipsis) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null, tint = palette.textMuted) },
                trailingIcon = {
                    if (uiState.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onSearchChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search", tint = palette.textSecondary)
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(12.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = palette.bgCard,
                    unfocusedContainerColor = palette.bgCard,
                    focusedBorderColor = palette.accent,
                    unfocusedBorderColor = palette.border,
                    focusedTextColor = palette.textPrimary,
                    unfocusedTextColor = palette.textPrimary,
                    focusedPlaceholderColor = palette.textMuted,
                    unfocusedPlaceholderColor = palette.textMuted
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("library_search_input")
            )
        }

        // Continue Watching Hero Banner or Empty Vault
        if (allGroupsCount == 0) {
            item {
                VaultPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.img_empty_vault),
                            contentDescription = "Empty anime vault illustration",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxWidth()
                                .aspectRatio(4f / 3f)
                                .clip(RoundedCornerShape(14.dp))
                                .border(1.dp, palette.border, RoundedCornerShape(14.dp))
                        )
                        Spacer(Modifier.height(16.dp))
                        Text(
                            text = "Your vault is ready",
                            style = MaterialTheme.typography.headlineSmall,
                            color = palette.textPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = "Search AniList, add a custom entry, import a watched TXT list, or scan a local video folder.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                        Spacer(Modifier.height(16.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VaultPrimaryButton(
                                text = "Add Anime",
                                onClick = onOpenAddDialog,
                                icon = { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                            VaultSecondaryButton(
                                text = "Discover",
                                onClick = onOpenDiscover,
                                icon = { Icon(Icons.Rounded.Explore, null, Modifier.size(18.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        Spacer(Modifier.height(10.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            VaultSecondaryButton(
                                text = "Import TXT",
                                onClick = onOpenImportTxt,
                                icon = { Icon(Icons.Rounded.UploadFile, null, Modifier.size(18.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                            VaultSecondaryButton(
                                text = "Scan Folder",
                                onClick = onOpenStorage,
                                icon = { Icon(Icons.Rounded.FolderOpen, null, Modifier.size(18.dp)) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        } else if (continueCandidate != null) {
            item {
                val rep = continueCandidate.representative
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(216.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .border(1.dp, palette.border, RoundedCornerShape(18.dp))
                        .clickable { onOpenSeries(rep.id) }
                        .testTag("hero_continue_card")
                ) {
                    Image(
                        painter = painterResource(id = R.drawable.img_hero_backdrop),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    if (!rep.bannerUrl.isNullOrBlank()) {
                        AsyncImage(
                            model = rep.bannerUrl,
                            contentDescription = "${continueCandidate.displayTitle} banner",
                            contentScale = ContentScale.Crop,
                            alpha = 0.52f,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.horizontalGradient(
                                    colors = listOf(Color(0xE8121315), Color(0x88121315), Color(0x33121315))
                                )
                            )
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(20.dp),
                        verticalArrangement = Arrangement.SpaceBetween
                    ) {
                        Surface(
                            color = Color(0xCC16171A),
                            shape = RoundedCornerShape(999.dp),
                            border = BorderStroke(1.dp, Color.White.copy(alpha = 0.16f))
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                            ) {
                                Box(Modifier.size(7.dp).clip(CircleShape).background(palette.accent))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    text = "CONTINUE WATCHING",
                                    style = MaterialTheme.typography.labelSmall.copy(letterSpacing = 0.8.sp),
                                    color = Color.White
                                )
                            }
                        }
                        Column {
                            Text(
                                text = continueCandidate.displayTitle,
                                style = MaterialTheme.typography.displaySmall.copy(fontSize = 24.sp),
                                color = Color.White,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = buildString {
                                    append(storageStateLabel(continueCandidate.storageState))
                                    if (continueCandidate.totalSizeBytes > 0) {
                                        append(" · ${AnimeParser.formatBytes(continueCandidate.totalSizeBytes)}")
                                    }
                                    if (!rep.lastPlayedEpisode.isNullOrBlank()) {
                                        append(" · ${rep.lastPlayedEpisode}")
                                    }
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(14.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                VaultPrimaryButton(
                                    text = if (!rep.lastPlayedEpisode.isNullOrBlank()) "Resume" else "Open Series",
                                    onClick = { onOpenSeries(rep.id) },
                                    icon = { Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp)) }
                                )
                                VaultSecondaryButton(
                                    text = "Details",
                                    onClick = { onOpenSeries(rep.id) }
                                )
                            }
                        }
                    }
                }
            }
        }

        // Weekly Broadcast Schedule
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(
                    tag = "TRACKER",
                    title = "Broadcast Schedule",
                    trailing = {
                        TextButton(onClick = onOpenCalendar) {
                            Text("Calendar", color = palette.chipText, style = MaterialTheme.typography.labelLarge)
                            Icon(
                                Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = "Open full calendar",
                                tint = palette.chipText,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = dateRangeLabel,
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { onShiftWeek(-1) }) {
                            Icon(Icons.Rounded.ChevronLeft, contentDescription = "Previous week", tint = palette.textPrimary)
                        }
                        TextButton(onClick = { onShiftWeek(0) }) {
                            Text("Today", style = MaterialTheme.typography.labelMedium, color = palette.textPrimary)
                        }
                        IconButton(onClick = { onShiftWeek(1) }) {
                            Icon(Icons.Rounded.ChevronRight, contentDescription = "Next week", tint = palette.textPrimary)
                        }
                    }
                }
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(weekDays) { date ->
                        val isToday = date == today
                        val count = airingsByDate[date]?.size ?: 0
                        val dayLabel = date.dayOfWeek.name.take(3)
                        Box(modifier = Modifier.width(108.dp)) {
                            Surface(
                                onClick = onOpenCalendar,
                                shape = RoundedCornerShape(12.dp),
                                color = palette.bgCard,
                                border = BorderStroke(
                                    width = if (isToday) 2.dp else 1.dp,
                                    color = if (isToday) palette.accent else palette.border
                                ),
                                modifier = Modifier.fillMaxWidth().padding(top = 8.dp)
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = dayLabel,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (isToday) palette.chipText else palette.textMuted
                                        )
                                        Text(
                                            text = date.dayOfMonth.toString(),
                                            style = MaterialTheme.typography.titleMedium.copy(
                                                fontFamily = JetBrainsMonoFontFamily,
                                                fontWeight = FontWeight.Bold
                                            ),
                                            color = palette.textPrimary
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = if (count == 0) "No releases" else "$count airing",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (count > 0) palette.textPrimary else palette.textMuted
                                    )
                                }
                            }
                            if (isToday) {
                                Surface(
                                    color = palette.accent,
                                    shape = RoundedCornerShape(6.dp),
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(end = 8.dp)
                                ) {
                                    Text(
                                        text = "TODAY",
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontSize = 9.sp,
                                            fontWeight = FontWeight.Bold
                                        ),
                                        color = palette.onAccent,
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // New Seasons / Updates strip
        if (updatedGroups.isNotEmpty()) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(tag = "NEW", title = "New seasons & episodes")
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        items(updatedGroups.take(10), key = { "upd_${it.representative.id}" }) { group ->
                            Column(
                                modifier = Modifier
                                    .width(126.dp)
                                    .clickable { onOpenSeries(group.representative.id) }
                            ) {
                                PosterArt(
                                    title = group.displayTitle,
                                    coverUrl = group.representative.coverUrl,
                                    badgeText = "UPDATE",
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .aspectRatio(0.72f)
                                )
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = group.displayTitle,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = palette.textPrimary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = group.representative.updateDetails ?: "New update",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.chipText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        // Filters & View Controls
        if (allGroupsCount > 0) {
            item {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(
                        tag = "ARCHIVE",
                        title = "All anime",
                        trailing = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Box {
                                    IconButton(onClick = { showSortMenu = true }) {
                                        Icon(Icons.Rounded.Sort, contentDescription = "Sort library", tint = palette.textPrimary)
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false },
                                        containerColor = palette.bgCard
                                    ) {
                                        LibrarySort.entries.forEach { option ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        option.label,
                                                        color = if (uiState.sort == option) palette.chipText else palette.textPrimary
                                                    )
                                                },
                                                onClick = {
                                                    onSortChange(option)
                                                    showSortMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                                IconButton(onClick = onToggleCompact) {
                                    Icon(
                                        imageVector = if (preferences.compactLibrary) Icons.Rounded.GridView else Icons.AutoMirrored.Rounded.ViewList,
                                        contentDescription = "Toggle grid or compact list",
                                        tint = palette.textPrimary
                                    )
                                }
                            }
                        }
                    )
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        val filters = listOf(
                            "ALL" to "All",
                            "WATCHING" to "Watching",
                            "WATCHED" to "Watched",
                            "PLAN_TO_WATCH" to "Plan",
                            "DROPPED" to "Dropped"
                        )
                        items(filters) { (key, label) ->
                            FilterChipPill(
                                label = label,
                                selected = uiState.watchFilter == key,
                                onClick = { onWatchFilterChange(key) }
                            )
                        }
                        item {
                            FilterChipPill(
                                label = "On disk",
                                selected = uiState.storageFilter == "ON_DISK",
                                onClick = {
                                    onStorageFilterChange(if (uiState.storageFilter == "ON_DISK") "ALL" else "ON_DISK")
                                }
                            )
                        }
                        item {
                            FilterChipPill(
                                label = "Reclaim",
                                selected = uiState.storageFilter == "RECLAIM",
                                onClick = {
                                    onStorageFilterChange(if (uiState.storageFilter == "RECLAIM") "ALL" else "RECLAIM")
                                }
                            )
                        }
                    }
                }
            }

            if (groups.isEmpty()) {
                item {
                    VaultPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Rounded.CalendarMonth, null, tint = palette.textMuted, modifier = Modifier.size(32.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No matching anime", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text("Try adjusting your search or filter chips.", style = MaterialTheme.typography.bodyMedium, color = palette.textSecondary)
                        }
                    }
                }
            } else if (preferences.compactLibrary) {
                items(groups, key = { it.representative.id }) { group ->
                    CompactLibraryRow(group = group, onClick = { onOpenSeries(group.representative.id) })
                }
            } else {
                items(groups.chunked(2), key = { row -> row.joinToString("_") { it.representative.id.toString() } }) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { group ->
                            PosterLibraryCard(
                                group = group,
                                onClick = { onOpenSeries(group.representative.id) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowItems.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PosterLibraryCard(
    group: SeriesGroup,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVaultPalette.current
    val rep = group.representative
    VaultPanel(onClick = onClick, modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp)) {
            PosterArt(
                title = group.displayTitle,
                coverUrl = rep.coverUrl,
                badgeText = if (group.storageState == "ON_DISK") "On disk" else null,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.72f)
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = group.displayTitle,
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = watchStatusLabel(rep.watchStatus),
                    style = MaterialTheme.typography.labelSmall,
                    color = palette.textSecondary,
                    maxLines = 1
                )
                if (rep.userRating != null) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Star, null, tint = palette.warning, modifier = Modifier.size(13.dp))
                        Spacer(Modifier.width(2.dp))
                        Text(
                            text = "${rep.userRating}",
                            style = MaterialTheme.typography.labelSmall,
                            color = palette.textPrimary
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactLibraryRow(
    group: SeriesGroup,
    onClick: () -> Unit
) {
    val palette = LocalVaultPalette.current
    val rep = group.representative
    VaultPanel(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PosterArt(
                title = group.displayTitle,
                coverUrl = rep.coverUrl,
                cornerRadius = 8.dp,
                modifier = Modifier.width(52.dp).height(70.dp)
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = group.displayTitle,
                    style = MaterialTheme.typography.titleMedium,
                    color = palette.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    StatusPill(text = watchStatusLabel(rep.watchStatus))
                    StatusPill(
                        text = storageStateLabel(group.storageState),
                        tone = if (group.storageState == "ON_DISK") palette.success else null
                    )
                }
                if (group.totalSizeBytes > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = AnimeParser.formatBytes(group.totalSizeBytes),
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }
            }
            if (rep.userRating != null) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Rounded.Star, null, tint = palette.warning, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text(
                        text = "${rep.userRating}",
                        style = MaterialTheme.typography.titleSmall,
                        color = palette.textPrimary
                    )
                }
            }
        }
    }
}
