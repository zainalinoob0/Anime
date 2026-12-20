package com.example.ui.screens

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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.remote.AniListClient
import com.example.data.remote.AniListMedia
import com.example.ui.DiscoverUiState
import com.example.ui.components.FilterChipPill
import com.example.ui.components.PosterArt
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultPanel
import com.example.ui.components.VaultPrimaryButton
import com.example.ui.components.VaultSecondaryButton
import com.example.ui.theme.LocalVaultPalette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun DiscoverScreen(
    state: DiscoverUiState,
    ownedAnilistIds: Set<Int>,
    preferEnglish: Boolean,
    onCheckLive: () -> Unit,
    onWindowChange: (upcoming: Boolean, announced: Boolean) -> Unit,
    onSortChange: (String) -> Unit,
    onGenreChange: (String?) -> Unit,
    onThemeChange: (String?) -> Unit,
    onFormatChange: (String?) -> Unit,
    onPageChange: (Int) -> Unit,
    onAddToLibrary: (AniListMedia) -> Unit
) {
    val palette = LocalVaultPalette.current
    var showGenreMenu by remember { mutableStateOf(false) }
    var showThemeMenu by remember { mutableStateOf(false) }
    var showFormatMenu by remember { mutableStateOf(false) }
    var showSortMenu by remember { mutableStateOf(false) }
    var detailMedia by remember { mutableStateOf<AniListMedia?>(null) }

    val savedLabel = remember(state.savedAt) {
        state.savedAt?.let {
            SimpleDateFormat("d MMM HH:mm", Locale.getDefault()).format(Date(it))
        } ?: "not checked yet"
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgPrimary),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SectionHeader(tag = "DISCOVER", title = "New anime releases")
                VaultPrimaryButton(
                    text = if (state.loading) "Checking AniList…" else "Check new animes",
                    onClick = onCheckLive,
                    enabled = !state.loading,
                    icon = {
                        if (state.loading) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.onAccent)
                        else Icon(Icons.Rounded.CloudDownload, null, Modifier.size(18.dp))
                    },
                    modifier = Modifier.fillMaxWidth().testTag("check_new_animes_button")
                )
            }
        }

        // Date window chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    FilterChipPill(
                        label = "Last 30 days",
                        selected = !state.upcoming && !state.announced,
                        onClick = { onWindowChange(false, false) }
                    )
                }
                item {
                    FilterChipPill(
                        label = "Upcoming 90d",
                        selected = state.upcoming && !state.announced,
                        onClick = { onWindowChange(true, false) }
                    )
                }
                item {
                    FilterChipPill(
                        label = "Announced",
                        selected = state.announced,
                        onClick = { onWindowChange(false, true) }
                    )
                }
            }
        }

        // Filter Dropdown Chips
        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    Box {
                        FilterChipPill(
                            label = state.genre ?: "All genres",
                            selected = state.genre != null,
                            onClick = { showGenreMenu = true }
                        )
                        DropdownMenu(expanded = showGenreMenu, onDismissRequest = { showGenreMenu = false }, containerColor = palette.bgCard) {
                            DropdownMenuItem(text = { Text("All genres", color = palette.textPrimary) }, onClick = { onGenreChange(null); showGenreMenu = false })
                            AniListClient.GENRES.forEach { g ->
                                DropdownMenuItem(text = { Text(g, color = palette.textPrimary) }, onClick = { onGenreChange(g); showGenreMenu = false })
                            }
                        }
                    }
                }
                item {
                    Box {
                        FilterChipPill(
                            label = state.theme ?: "All themes",
                            selected = state.theme != null,
                            onClick = { showThemeMenu = true }
                        )
                        DropdownMenu(expanded = showThemeMenu, onDismissRequest = { showThemeMenu = false }, containerColor = palette.bgCard) {
                            DropdownMenuItem(text = { Text("All themes", color = palette.textPrimary) }, onClick = { onThemeChange(null); showThemeMenu = false })
                            AniListClient.THEMES.forEach { t ->
                                DropdownMenuItem(text = { Text(t, color = palette.textPrimary) }, onClick = { onThemeChange(t); showThemeMenu = false })
                            }
                        }
                    }
                }
                item {
                    Box {
                        FilterChipPill(
                            label = state.format ?: "All formats",
                            selected = state.format != null,
                            onClick = { showFormatMenu = true }
                        )
                        DropdownMenu(expanded = showFormatMenu, onDismissRequest = { showFormatMenu = false }, containerColor = palette.bgCard) {
                            DropdownMenuItem(text = { Text("All formats", color = palette.textPrimary) }, onClick = { onFormatChange(null); showFormatMenu = false })
                            AniListClient.FORMATS.forEach { f ->
                                DropdownMenuItem(text = { Text(f, color = palette.textPrimary) }, onClick = { onFormatChange(f); showFormatMenu = false })
                            }
                        }
                    }
                }
                item {
                    Box {
                        val sortLabel = when (state.sort) {
                            "START_DATE" -> "Premiere: oldest"
                            "TITLE_ENGLISH" -> "Title A–Z"
                            "POPULARITY_DESC" -> "Popular"
                            else -> "Premiere: newest"
                        }
                        FilterChipPill(
                            label = sortLabel,
                            selected = true,
                            onClick = { showSortMenu = true }
                        )
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }, containerColor = palette.bgCard) {
                            listOf(
                                "START_DATE_DESC" to "Premiere: newest",
                                "START_DATE" to "Premiere: oldest",
                                "POPULARITY_DESC" to "Popularity",
                                "TITLE_ENGLISH" to "Title A–Z"
                            ).forEach { (key, label) ->
                                DropdownMenuItem(text = { Text(label, color = palette.textPrimary) }, onClick = { onSortChange(key); showSortMenu = false })
                            }
                        }
                    }
                }
            }
        }

        // Status line
        item {
            Column {
                Text(
                    text = "${if (state.fromCache) "Saved results" else "Live AniList"} · Page ${state.page} · ${state.items.size} titles · Last checked: $savedLabel",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textMuted
                )
                state.warningMessage?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = palette.warning)
                }
                state.errorMessage?.let {
                    Spacer(Modifier.height(4.dp))
                    Text(it, style = MaterialTheme.typography.bodySmall, color = palette.danger)
                }
            }
        }

        if (state.items.isNotEmpty()) {
            items(state.items.chunked(2), key = { row -> row.joinToString("_") { it.id.toString() } }) { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    rowItems.forEach { media ->
                        val owned = media.id in ownedAnilistIds
                        DiscoverCard(
                            media = media,
                            owned = owned,
                            preferEnglish = preferEnglish,
                            onDetails = { detailMedia = media },
                            onAdd = { onAddToLibrary(media) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    if (rowItems.size == 1) Spacer(Modifier.weight(1f))
                }
            }

            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    VaultSecondaryButton(
                        text = "Previous",
                        enabled = state.page > 1 && !state.loading,
                        onClick = { onPageChange((state.page - 1).coerceAtLeast(1)) },
                        modifier = Modifier.weight(1f)
                    )
                    VaultSecondaryButton(
                        text = "Next",
                        enabled = state.hasNextPage && !state.loading,
                        onClick = { onPageChange(state.page + 1) },
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }

    detailMedia?.let { media ->
        val owned = media.id in ownedAnilistIds
        AlertDialog(
            onDismissRequest = { detailMedia = null },
            containerColor = palette.bgCard,
            title = { Text(media.displayTitle(preferEnglish), color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Premiere: ${media.dateLabel()} · ${media.format ?: "TV"} · ${media.status ?: "UNKNOWN"}",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.chipText
                    )
                    if (media.genres.isNotEmpty()) {
                        Text(media.genres.joinToString(" · "), style = MaterialTheme.typography.labelSmall, color = palette.textSecondary)
                    }
                    Text(
                        text = media.description.ifBlank { "No synopsis available." },
                        style = MaterialTheme.typography.bodyMedium,
                        color = palette.textPrimary,
                        maxLines = 10,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            },
            confirmButton = {
                if (!owned) {
                    TextButton(onClick = { onAddToLibrary(media); detailMedia = null }) {
                        Text("+ Add to Watching", color = palette.accent)
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { detailMedia = null }) { Text("Close", color = palette.textSecondary) }
            }
        )
    }
}

@Composable
private fun DiscoverCard(
    media: AniListMedia,
    owned: Boolean,
    preferEnglish: Boolean,
    onDetails: () -> Unit,
    onAdd: () -> Unit,
    modifier: Modifier = Modifier
) {
    val palette = LocalVaultPalette.current
    VaultPanel(onClick = onDetails, modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            PosterArt(
                title = media.displayTitle(preferEnglish),
                coverUrl = media.coverUrl,
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.74f)
            )
            Text(
                text = media.displayTitle(preferEnglish),
                style = MaterialTheme.typography.titleSmall,
                color = palette.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${media.dateLabel()}\n${media.format ?: "TV"} · ${media.status ?: ""}",
                style = MaterialTheme.typography.bodySmall,
                color = palette.textMuted,
                maxLines = 2
            )
            if (owned) {
                StatusPill(
                    text = "In library",
                    tone = palette.success,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                VaultPrimaryButton(
                    text = "Add",
                    onClick = onAdd,
                    icon = { Icon(Icons.Rounded.Add, null, Modifier.size(16.dp)) },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}
