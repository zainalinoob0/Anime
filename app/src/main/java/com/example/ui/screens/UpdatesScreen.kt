package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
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
import com.example.data.local.FranchiseEntity
import com.example.ui.components.FilterChipPill
import com.example.ui.components.PosterArt
import com.example.ui.components.SectionHeader
import com.example.ui.components.VaultPanel
import com.example.ui.components.VaultPrimaryButton
import com.example.ui.components.VaultSecondaryButton
import com.example.ui.theme.LocalVaultPalette

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun UpdatesScreen(
    franchises: List<FranchiseEntity>,
    isRefreshing: Boolean,
    onRefreshMetadata: () -> Unit,
    onOpenSeries: (Long) -> Unit,
    onOpenDiscover: () -> Unit,
    onSetDisposition: (Long, String) -> Unit,
    onDismiss: (Long) -> Unit,
    onMarkWatched: (Long) -> Unit
) {
    val palette = LocalVaultPalette.current
    var filter by remember { mutableStateOf("new") }

    val itemsWithUpdates = remember(franchises) {
        franchises.filter { !it.updateDetails.isNullOrBlank() || it.hasNewUpdate }
    }
    val counts = remember(itemsWithUpdates) {
        mapOf(
            "all" to itemsWithUpdates.size,
            "new" to itemsWithUpdates.count { it.updateDisposition == "new" && it.hasNewUpdate },
            "later" to itemsWithUpdates.count { it.updateDisposition == "later" },
            "not_interested" to itemsWithUpdates.count { it.updateDisposition == "not_interested" },
            "muted" to itemsWithUpdates.count { it.updateDisposition == "muted" }
        )
    }
    val displayed = remember(itemsWithUpdates, filter) {
        when (filter) {
            "all" -> itemsWithUpdates
            "new" -> itemsWithUpdates.filter { it.updateDisposition == "new" && it.hasNewUpdate }
            else -> itemsWithUpdates.filter { it.updateDisposition == filter }
        }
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
                SectionHeader(tag = "MONITOR", title = "Updates")
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    VaultPrimaryButton(
                        text = if (isRefreshing) "Syncing…" else "Refresh metadata",
                        onClick = onRefreshMetadata,
                        enabled = !isRefreshing,
                        icon = {
                            if (isRefreshing) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.onAccent)
                            else Icon(Icons.Rounded.Refresh, null, Modifier.size(18.dp))
                        },
                        modifier = Modifier.weight(1f).testTag("refresh_metadata_button")
                    )
                    VaultSecondaryButton(
                        text = "New releases",
                        onClick = onOpenDiscover,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                val tabs = listOf(
                    "new" to "New",
                    "all" to "All",
                    "later" to "Later",
                    "not_interested" to "Not interested",
                    "muted" to "Muted"
                )
                items(tabs) { (key, label) ->
                    FilterChipPill(
                        label = label,
                        count = counts[key] ?: 0,
                        selected = filter == key,
                        onClick = { filter = key }
                    )
                }
            }
        }

        if (displayed.isEmpty()) {
            item {
                VaultPanel(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(Icons.Rounded.NotificationsActive, null, tint = palette.textMuted, modifier = Modifier.size(36.dp))
                        Spacer(Modifier.height(10.dp))
                        Text("No updates in this view", style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Tap Refresh metadata to check AniList for airing episodes and season changes.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = palette.textSecondary
                        )
                    }
                }
            }
        } else {
            items(displayed, key = { it.id }) { entry ->
                VaultPanel(modifier = Modifier.fillMaxWidth()) {
                    Row(modifier = Modifier.fillMaxWidth()) {
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(132.dp)
                                .background(palette.accent)
                        )
                        Column(
                            modifier = Modifier.weight(1f).padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                PosterArt(
                                    title = entry.displayTitle,
                                    coverUrl = entry.coverUrl,
                                    cornerRadius = 8.dp,
                                    modifier = Modifier.width(50.dp).height(68.dp)
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = if (entry.anilistId != null) "Episode update · AniList #${entry.anilistId}" else "Library update",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = palette.chipText
                                    )
                                    Text(
                                        text = entry.displayTitle,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = palette.textPrimary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = entry.updateDetails ?: "New release activity available",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                VaultPrimaryButton(
                                    text = "View changes",
                                    onClick = { onOpenSeries(entry.id) }
                                )
                                VaultSecondaryButton(
                                    text = "Later",
                                    onClick = { onSetDisposition(entry.id, "later") }
                                )
                                VaultSecondaryButton(
                                    text = "Mute",
                                    onClick = { onSetDisposition(entry.id, "muted") }
                                )
                                VaultSecondaryButton(
                                    text = "Mark watched",
                                    onClick = { onMarkWatched(entry.id) }
                                )
                                VaultSecondaryButton(
                                    text = "Dismiss",
                                    onClick = { onDismiss(entry.id) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
