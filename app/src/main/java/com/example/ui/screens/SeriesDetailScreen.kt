package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Sync
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AnimeParser
import com.example.core.LocalVideoEntry
import com.example.data.local.FranchiseEntity
import com.example.data.local.SeasonEntity
import com.example.data.remote.AniListMedia
import com.example.ui.components.PosterArt
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultPanel
import com.example.ui.components.VaultPrimaryButton
import com.example.ui.components.VaultSecondaryButton
import com.example.ui.components.storageStateLabel
import com.example.ui.components.watchStatusLabel
import com.example.ui.theme.LocalVaultPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SeriesDetailScreen(
    franchise: FranchiseEntity?,
    seasons: List<SeasonEntity>,
    allFranchises: List<FranchiseEntity>,
    genres: List<String>,
    decodeVideos: (String) -> List<LocalVideoEntry>,
    aniListResults: List<AniListMedia>,
    isSearchingAniList: Boolean,
    aniListError: String?,
    onBack: () -> Unit,
    onUpdateWatchStatus: (String) -> Unit,
    onUpdateRating: (Int?) -> Unit,
    onUpdateNotes: (String) -> Unit,
    onUpdateTitle: (String) -> Unit,
    onDelete: () -> Unit,
    onMarkSeasonRemoved: (Long) -> Unit,
    onUpdateSeasonNumber: (Long, Int) -> Unit,
    onAddSeason: (Int, String, String, Int?) -> Unit,
    onRecordPlayback: (String) -> Unit,
    onSearchAniList: (String) -> Unit,
    onRematch: (AniListMedia, () -> Unit) -> Unit,
    onGroupWith: (Long) -> Unit,
    onRefreshUpdates: () -> Unit,
    onPostMessage: (String) -> Unit
) {
    val palette = LocalVaultPalette.current
    val context = LocalContext.current

    if (franchise == null) {
        Box(
            modifier = Modifier.fillMaxSize().background(palette.bgPrimary),
            contentAlignment = Alignment.Center
        ) {
            Text("Series not found.", color = palette.textSecondary)
        }
        return
    }

    var notesDraft by remember(franchise.id) { mutableStateOf(franchise.userNotes) }
    var showEditTitle by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var showRematch by remember { mutableStateOf(false) }
    var showAddSeason by remember { mutableStateOf(false) }
    var showGroupDialog by remember { mutableStateOf(false) }
    var editingSeason by remember { mutableStateOf<SeasonEntity?>(null) }
    var episodesExpanded by remember { mutableStateOf(false) }

    LaunchedEffect(franchise.userNotes) {
        if (franchise.userNotes != notesDraft) notesDraft = franchise.userNotes
    }

    val allEpisodes = remember(seasons) {
        seasons.flatMap { s -> decodeVideos(s.videoFilesJson).map { s to it } }
    }

    fun launchVideo(video: LocalVideoEntry) {
        onRecordPlayback(video.name)
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(video.uriString), "video/*")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            context.startActivity(Intent.createChooser(intent, "Play episode"))
        }.onFailure {
            onPostMessage("No video player available for this file URI.")
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgPrimary),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 40.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Top back bar
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                IconButton(onClick = onBack, modifier = Modifier.testTag("detail_back_button")) {
                    Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back", tint = palette.textPrimary)
                }
                Row {
                    IconButton(onClick = { showEditTitle = true }) {
                        Icon(Icons.Rounded.Edit, contentDescription = "Edit title", tint = palette.textPrimary)
                    }
                    IconButton(onClick = { showDeleteConfirm = true }) {
                        Icon(Icons.Rounded.Delete, contentDescription = "Delete series", tint = palette.danger)
                    }
                }
            }
        }

        // Main Hero Detail Card
        item {
            VaultPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                        PosterArt(
                            title = franchise.displayTitle,
                            coverUrl = franchise.coverUrl,
                            badgeText = if (franchise.storageState == "ON_DISK") "On disk" else null,
                            modifier = Modifier
                                .width(116.dp)
                                .aspectRatio(0.72f)
                        )
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text(
                                text = franchise.displayTitle,
                                style = MaterialTheme.typography.headlineSmall,
                                color = palette.textPrimary,
                                maxLines = 3,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (!franchise.titleRomaji.isNullOrBlank() && franchise.titleRomaji != franchise.displayTitle) {
                                Text(
                                    text = franchise.titleRomaji,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = palette.textSecondary,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                franchise.format?.let { StatusPill(text = it) }
                                StatusPill(text = "${seasons.size} season${if (seasons.size == 1) "" else "s"}")
                                val airing = seasons.any { it.airingStatus == "RELEASING" }
                                if (airing) StatusPill(text = "Airing", tone = palette.chipText, outlined = true)
                                StatusPill(
                                    text = storageStateLabel(franchise.storageState),
                                    tone = if (franchise.storageState == "ON_DISK") palette.success else null
                                )
                                if (franchise.totalSizeBytes > 0) {
                                    StatusPill(text = AnimeParser.formatBytes(franchise.totalSizeBytes))
                                }
                            }
                        }
                    }

                    if (genres.isNotEmpty()) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            genres.take(6).forEach { g ->
                                StatusPill(text = g)
                            }
                        }
                    }

                    if (franchise.synopsis.isNotBlank()) {
                        Text(
                            text = franchise.synopsis,
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }

                    // Primary Actions
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (allEpisodes.isNotEmpty()) {
                            VaultPrimaryButton(
                                text = "Play episode",
                                onClick = { launchVideo(allEpisodes.first().second) },
                                icon = { Icon(Icons.Rounded.PlayArrow, null, Modifier.size(18.dp)) }
                            )
                        }
                        VaultSecondaryButton(
                            text = "Rematch",
                            onClick = {
                                showRematch = true
                                onSearchAniList(franchise.displayTitle)
                            },
                            icon = { Icon(Icons.Rounded.Sync, null, Modifier.size(16.dp)) }
                        )
                        VaultSecondaryButton(
                            text = "Group",
                            onClick = { showGroupDialog = true },
                            icon = { Icon(Icons.Rounded.Link, null, Modifier.size(16.dp)) }
                        )
                        if (franchise.anilistId != null) {
                            VaultSecondaryButton(
                                text = "Check updates",
                                onClick = onRefreshUpdates,
                                icon = { Icon(Icons.Rounded.Refresh, null, Modifier.size(16.dp)) }
                            )
                        }
                    }
                }
            }
        }

        // Watch Status, Rating & Notes Card
        item {
            VaultPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Text(
                        text = "WATCH STATUS",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        listOf("WATCHED", "WATCHING", "PLAN_TO_WATCH", "DROPPED").forEach { st ->
                            val selected = franchise.watchStatus == st
                            Surface(
                                onClick = { onUpdateWatchStatus(st) },
                                shape = RoundedCornerShape(10.dp),
                                color = if (selected) palette.accent else palette.bgRaised,
                                border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                                modifier = Modifier.height(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 14.dp)) {
                                    Text(
                                        text = watchStatusLabel(st),
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (selected) palette.onAccent else palette.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = if (franchise.userRating != null) "YOUR RATING: ${franchise.userRating} / 10" else "YOUR RATING: Tap 1–10",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.warning
                    )
                    FlowRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        (1..10).forEach { score ->
                            val selected = franchise.userRating == score
                            Surface(
                                onClick = { onUpdateRating(if (selected) null else score) },
                                shape = RoundedCornerShape(8.dp),
                                color = if (selected) palette.accent else palette.bgRaised,
                                border = BorderStroke(1.dp, if (selected) palette.accent else palette.border),
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .size(48.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = score.toString(),
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (selected) palette.onAccent else palette.textPrimary
                                    )
                                }
                            }
                        }
                    }

                    Text(
                        text = "NOTES",
                        style = MaterialTheme.typography.labelSmall,
                        color = palette.textMuted
                    )
                    OutlinedTextField(
                        value = notesDraft,
                        onValueChange = {
                            notesDraft = it
                            onUpdateNotes(it)
                        },
                        placeholder = { Text("Add personal notes…") },
                        minLines = 2,
                        maxLines = 5,
                        shape = RoundedCornerShape(10.dp),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedContainerColor = palette.bgPrimary,
                            unfocusedContainerColor = palette.bgPrimary,
                            focusedBorderColor = palette.accent,
                            unfocusedBorderColor = palette.border,
                            focusedTextColor = palette.textPrimary,
                            unfocusedTextColor = palette.textPrimary
                        ),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Seasons & Releases
        item {
            SectionHeader(
                tag = "SEASONS",
                title = "Seasons & releases",
                trailing = {
                    TextButton(onClick = { showAddSeason = true }) {
                        Icon(Icons.Rounded.Add, null, tint = palette.chipText, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Add season", color = palette.chipText)
                    }
                }
            )
        }

        items(seasons, key = { it.id }) { season ->
            val videos = remember(season.videoFilesJson) { decodeVideos(season.videoFilesJson) }
            val health = remember(season, videos) {
                AnimeParser.analyzeSeasonHealth(
                    videoFiles = videos.map { it.name },
                    expectedTotal = season.episodesTotal,
                    episodeStart = season.episodeStart,
                    episodeEnd = season.episodeEnd,
                    folderName = season.titleDisplay,
                    relationType = season.relationType,
                    airingStatus = season.airingStatus
                )
            }
            VaultPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "S${season.seasonNumber} · ${season.titleDisplay}",
                                style = MaterialTheme.typography.titleMedium,
                                color = palette.textPrimary
                            )
                            Text(
                                text = "${health.foundCount} / ${season.episodesTotal ?: "?"} episodes · ${AnimeParser.formatBytes(season.sizeBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        StatusPill(
                            text = health.healthStatus,
                            tone = when (health.healthStatus) {
                                "Healthy" -> palette.success
                                "Missing Episodes", "Duplicate Episodes" -> palette.warning
                                else -> null
                            }
                        )
                    }
                    if (health.missingEpisodes.isNotEmpty()) {
                        Text(
                            text = "Missing: ${health.missingEpisodes.take(12).joinToString(", ")}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.warning
                        )
                    }
                    if (season.nextAiringEp != null) {
                        Text(
                            text = "Next: Episode ${season.nextAiringEp}",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.chipText
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        VaultSecondaryButton(
                            text = "Edit #",
                            onClick = { editingSeason = season }
                        )
                        if (season.storageState == "ON_DISK") {
                            VaultSecondaryButton(
                                text = "Mark removed",
                                onClick = { onMarkSeasonRemoved(season.id) },
                                tone = palette.danger
                            )
                        }
                    }
                }
            }
        }

        // Expandable Episodes Browser
        item {
            VaultPanel(
                onClick = { episodesExpanded = !episodesExpanded },
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column {
                            Text("Local episodes", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                            Text(
                                text = if (allEpisodes.isEmpty()) "No local videos indexed yet" else "${allEpisodes.size} episode files available",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Icon(
                            imageVector = if (episodesExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                            contentDescription = "Toggle episodes list",
                            tint = palette.textSecondary
                        )
                    }
                    if (episodesExpanded && allEpisodes.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        allEpisodes.forEach { (season, video) ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .clickable { launchVideo(video) }
                                    .padding(vertical = 8.dp, horizontal = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = video.name,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "S${season.seasonNumber} · ${AnimeParser.formatBytes(video.sizeBytes)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textMuted
                                    )
                                }
                                Icon(Icons.Rounded.PlayArrow, contentDescription = "Play ${video.name}", tint = palette.accent)
                            }
                        }
                    }
                }
            }
        }
    }

    if (showEditTitle) {
        var titleDraft by remember { mutableStateOf(franchise.displayTitle) }
        AlertDialog(
            onDismissRequest = { showEditTitle = false },
            containerColor = palette.bgCard,
            title = { Text("Edit title", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = titleDraft,
                    onValueChange = { titleDraft = it },
                    label = { Text("Display title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = { onUpdateTitle(titleDraft); showEditTitle = false }) {
                    Text("Save", color = palette.accent)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEditTitle = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            containerColor = palette.bgCard,
            title = { Text("Remove from library?", color = palette.textPrimary) },
            text = { Text("This deletes the library record for \"${franchise.displayTitle}\" and its season entries. Original video files on disk are not deleted.", color = palette.textSecondary) },
            confirmButton = {
                TextButton(onClick = { showDeleteConfirm = false; onDelete() }) {
                    Text("Remove", color = palette.danger)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }

    editingSeason?.let { target ->
        var numDraft by remember(target.id) { mutableStateOf(target.seasonNumber.toString()) }
        AlertDialog(
            onDismissRequest = { editingSeason = null },
            containerColor = palette.bgCard,
            title = { Text("Edit season number", color = palette.textPrimary) },
            text = {
                OutlinedTextField(
                    value = numDraft,
                    onValueChange = { numDraft = it.filter(Char::isDigit) },
                    label = { Text("Season number (1–999)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    numDraft.toIntOrNull()?.let { onUpdateSeasonNumber(target.id, it) }
                    editingSeason = null
                }) { Text("Save", color = palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { editingSeason = null }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }

    if (showAddSeason) {
        var titleDraft by remember { mutableStateOf("Season ${seasons.size + 1}") }
        var numDraft by remember { mutableStateOf((seasons.size + 1).toString()) }
        var epDraft by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSeason = false },
            containerColor = palette.bgCard,
            title = { Text("Add season", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = titleDraft, onValueChange = { titleDraft = it }, label = { Text("Title") }, singleLine = true)
                    OutlinedTextField(value = numDraft, onValueChange = { numDraft = it.filter(Char::isDigit) }, label = { Text("Season number") }, singleLine = true)
                    OutlinedTextField(value = epDraft, onValueChange = { epDraft = it.filter(Char::isDigit) }, label = { Text("Expected episodes (optional)") }, singleLine = true)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddSeason(numDraft.toIntOrNull() ?: (seasons.size + 1), titleDraft, "SEASON", epDraft.toIntOrNull())
                    showAddSeason = false
                }) { Text("Add", color = palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showAddSeason = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }

    if (showGroupDialog) {
        val candidates = allFranchises.filter { it.id != franchise.id }
        AlertDialog(
            onDismissRequest = { showGroupDialog = false },
            containerColor = palette.bgCard,
            title = { Text("Group with series", color = palette.textPrimary) },
            text = {
                LazyColumn(modifier = Modifier.height(260.dp)) {
                    items(candidates) { other ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onGroupWith(other.id); showGroupDialog = false }
                                .padding(vertical = 10.dp, horizontal = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(other.displayTitle, color = palette.textPrimary, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showGroupDialog = false }) { Text("Close", color = palette.textSecondary) }
            }
        )
    }

    if (showRematch) {
        var query by remember { mutableStateOf(franchise.displayTitle) }
        AlertDialog(
            onDismissRequest = { showRematch = false },
            containerColor = palette.bgCard,
            title = { Text("Rematch metadata (AniList)", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = query,
                            onValueChange = { query = it },
                            singleLine = true,
                            label = { Text("Search AniList") },
                            modifier = Modifier.weight(1f)
                        )
                        VaultPrimaryButton(text = "Go", onClick = { onSearchAniList(query) })
                    }
                    if (isSearchingAniList) {
                        Text("Searching AniList…", color = palette.textSecondary, style = MaterialTheme.typography.bodySmall)
                    } else if (!aniListError.isNullOrBlank()) {
                        Text(aniListError, color = palette.danger, style = MaterialTheme.typography.bodySmall)
                    }
                    LazyColumn(modifier = Modifier.height(260.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(aniListResults, key = { it.id }) { media ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                    .clickable {
                                        onRematch(media) { showRematch = false }
                                    }
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                PosterArt(
                                    title = media.displayTitle(),
                                    coverUrl = media.coverUrl,
                                    cornerRadius = 6.dp,
                                    modifier = Modifier.width(42.dp).height(58.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(media.displayTitle(), style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${media.format ?: "TV"} · ${media.seasonYear ?: "?"} · ${media.episodes ?: "?"} eps", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { showRematch = false }) { Text("Close", color = palette.textSecondary) }
            }
        )
    }
}
