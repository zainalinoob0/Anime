package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.FolderOpen
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.core.AnimeParser
import com.example.data.local.DownloadTaskEntity
import com.example.data.local.FranchiseEntity
import com.example.data.local.WatchedDirectoryEntity
import com.example.data.repository.DeviceStorageInfo
import com.example.data.repository.DuplicateGroup
import com.example.ui.components.FilterChipPill
import com.example.ui.components.SectionHeader
import com.example.ui.components.StatusPill
import com.example.ui.components.VaultPanel
import com.example.ui.components.VaultPrimaryButton
import com.example.ui.components.VaultSecondaryButton
import com.example.ui.components.storageStateLabel
import com.example.ui.theme.LocalVaultPalette

@Composable
fun StorageOrganizerScreen(
    deviceStorage: DeviceStorageInfo,
    franchises: List<FranchiseEntity>,
    watchedDirs: List<WatchedDirectoryEntity>,
    duplicates: List<DuplicateGroup>,
    downloads: List<DownloadTaskEntity>,
    isScanning: Boolean,
    initialTab: Int = 0,
    onAddAndScanFolder: (Uri) -> Unit,
    onRescanFolder: (WatchedDirectoryEntity) -> Unit,
    onRemoveFolder: (WatchedDirectoryEntity) -> Unit,
    onOpenSeries: (Long) -> Unit,
    onMarkFilesRemoved: (Long) -> Unit,
    onAddMagnet: (String, String, String) -> Unit,
    onDeleteDownload: (DownloadTaskEntity) -> Unit,
    onPostMessage: (String) -> Unit
) {
    val palette = LocalVaultPalette.current
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(initialTab) }
    var showAddMagnet by remember { mutableStateOf(false) }

    val folderPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            }
            onAddAndScanFolder(uri)
        }
    }

    val totalIndexedBytes = remember(franchises) { franchises.sumOf { it.totalSizeBytes } }
    val reclaimBytes = remember(franchises) {
        franchises.filter {
            it.watchStatus == "WATCHED" &&
                (it.storageState == "ON_DISK" || it.storageState == "PARTIALLY_ON_DISK")
        }.sumOf { it.totalSizeBytes }
    }
    val onDiskCount = remember(franchises) {
        franchises.count { it.storageState == "ON_DISK" || it.storageState == "PARTIALLY_ON_DISK" }
    }
    val usageFraction = if (deviceStorage.totalBytes > 0) {
        (deviceStorage.usedBytes.toFloat() / deviceStorage.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else 0f

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgPrimary),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            SectionHeader(tag = "ARCHIVE", title = "Storage & Organizer")
        }

        item {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChipPill(label = "Storage", selected = tab == 0, onClick = { tab = 0 }, modifier = Modifier.weight(1f))
                FilterChipPill(label = "Organizer", selected = tab == 1, onClick = { tab = 1 }, modifier = Modifier.weight(1f))
                FilterChipPill(label = "Downloads", count = downloads.size, selected = tab == 2, onClick = { tab = 2 }, modifier = Modifier.weight(1f))
            }
        }

        when (tab) {
            0 -> {
                // Storage Capacity Overview
                item {
                    VaultPanel(modifier = Modifier.fillMaxWidth()) {
                        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column {
                                    Text("DEVICE FREE SPACE", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                    Text(
                                        text = AnimeParser.formatBytes(deviceStorage.freeBytes),
                                        style = MaterialTheme.typography.displaySmall,
                                        color = palette.chipText
                                    )
                                }
                                Icon(Icons.Rounded.Storage, null, tint = palette.accent, modifier = Modifier.size(32.dp))
                            }
                            LinearProgressIndicator(
                                progress = { usageFraction },
                                color = palette.accent,
                                trackColor = palette.bgRaised,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(8.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                            Text(
                                text = "${AnimeParser.formatBytes(deviceStorage.usedBytes)} used of ${AnimeParser.formatBytes(deviceStorage.totalBytes)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                    }
                }

                // Quick Metrics Row
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        VaultPanel(modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("INDEXED", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                Spacer(Modifier.height(4.dp))
                                Text(AnimeParser.formatBytes(totalIndexedBytes), style = MaterialTheme.typography.titleLarge, color = palette.textPrimary)
                                Text("$onDiskCount on disk", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                        VaultPanel(modifier = Modifier.weight(1f)) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text("RECLAIMABLE", style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                Spacer(Modifier.height(4.dp))
                                Text(AnimeParser.formatBytes(reclaimBytes), style = MaterialTheme.typography.titleLarge, color = palette.chipText)
                                Text("Watched on disk", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        }
                    }
                }

                item {
                    SectionHeader(tag = "DISK", title = "Collections by size")
                }

                val sorted = franchises.sortedByDescending { it.totalSizeBytes }
                if (sorted.isEmpty()) {
                    item {
                        VaultPanel(modifier = Modifier.fillMaxWidth()) {
                            Text("No collections indexed yet. Switch to Organizer to scan a folder.", modifier = Modifier.padding(16.dp), color = palette.textSecondary)
                        }
                    }
                } else {
                    items(sorted, key = { "st_${it.id}" }) { entry ->
                        VaultPanel(onClick = { onOpenSeries(entry.id) }, modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(entry.displayTitle, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text(
                                        "${AnimeParser.formatBytes(entry.totalSizeBytes)} · ${storageStateLabel(entry.storageState)}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = palette.textSecondary
                                    )
                                }
                                if (entry.storageState == "ON_DISK") {
                                    VaultSecondaryButton(
                                        text = "Reclaim",
                                        onClick = { onMarkFilesRemoved(entry.id) },
                                        tone = palette.danger
                                    )
                                }
                            }
                        }
                    }
                }
            }

            1 -> {
                // Organizer: Watched roots + scanner + duplicates
                item {
                    VaultPrimaryButton(
                        text = if (isScanning) "Scanning folder…" else "Add & scan library folder",
                        onClick = { folderPicker.launch(null) },
                        enabled = !isScanning,
                        icon = {
                            if (isScanning) CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.onAccent)
                            else Icon(Icons.Rounded.FolderOpen, null, Modifier.size(18.dp))
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                item {
                    Text(
                        text = "Uses Android Storage Access Framework (no broad storage permissions required). Detects seasons, episodes, and duplicates automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textMuted
                    )
                }

                item {
                    SectionHeader(tag = "ROOTS", title = "Watched folders")
                }

                if (watchedDirs.isEmpty()) {
                    item {
                        VaultPanel(modifier = Modifier.fillMaxWidth()) {
                            Text("No watched folders configured yet.", modifier = Modifier.padding(16.dp), color = palette.textSecondary)
                        }
                    }
                } else {
                    items(watchedDirs, key = { it.id }) { dir ->
                        VaultPanel(modifier = Modifier.fillMaxWidth()) {
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(dir.displayName, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                    Text(
                                        text = dir.scanError ?: "Status: ${dir.availability}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = if (dir.scanError != null) palette.danger else palette.textSecondary
                                    )
                                }
                                Row {
                                    IconButton(onClick = { onRescanFolder(dir) }) {
                                        Icon(Icons.Rounded.Refresh, contentDescription = "Rescan ${dir.displayName}", tint = palette.textPrimary)
                                    }
                                    IconButton(onClick = { onRemoveFolder(dir) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove ${dir.displayName}", tint = palette.danger)
                                    }
                                }
                            }
                        }
                    }
                }

                item {
                    SectionHeader(tag = "DUPLICATES", title = "Duplicate episode review")
                }

                if (duplicates.isEmpty()) {
                    item {
                        VaultPanel(modifier = Modifier.fillMaxWidth()) {
                            Text("No duplicate episode files detected.", modifier = Modifier.padding(16.dp), color = palette.success)
                        }
                    }
                } else {
                    items(duplicates, key = { it.key }) { group ->
                        VaultPanel(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(group.title, style = MaterialTheme.typography.titleMedium, color = palette.warning)
                                group.files.forEach { file ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(file.name, style = MaterialTheme.typography.bodySmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(AnimeParser.formatBytes(file.sizeBytes), style = MaterialTheme.typography.labelSmall, color = palette.textMuted)
                                        }
                                        StatusPill(
                                            text = if (file.isKeeper) "KEEPER" else "DUPLICATE",
                                            tone = if (file.isKeeper) palette.success else palette.danger
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            2 -> {
                // Downloads Queue (Magnet Handoff)
                item {
                    VaultPrimaryButton(
                        text = "Add magnet link",
                        onClick = { showAddMagnet = true },
                        icon = { Icon(Icons.Rounded.Add, null, Modifier.size(18.dp)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    VaultPanel(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = "Note: On Android, the desktop libtorrent engine is omitted. Saved magnet links open directly in your installed torrent client app.",
                            style = MaterialTheme.typography.bodySmall,
                            color = palette.textSecondary,
                            modifier = Modifier.padding(14.dp)
                        )
                    }
                }
                if (downloads.isEmpty()) {
                    item {
                        VaultPanel(modifier = Modifier.fillMaxWidth()) {
                            Text("No saved magnet links in your queue.", modifier = Modifier.padding(16.dp), color = palette.textSecondary)
                        }
                    }
                } else {
                    items(downloads, key = { it.id }) { task ->
                        VaultPanel(modifier = Modifier.fillMaxWidth()) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(task.title, style = MaterialTheme.typography.titleMedium, color = palette.textPrimary)
                                        if (task.seasonLabel.isNotBlank()) {
                                            Text(task.seasonLabel, style = MaterialTheme.typography.bodySmall, color = palette.chipText)
                                        }
                                    }
                                    IconButton(onClick = { onDeleteDownload(task) }) {
                                        Icon(Icons.Rounded.Delete, contentDescription = "Remove magnet task", tint = palette.danger)
                                    }
                                }
                                Text(task.magnetUri, style = MaterialTheme.typography.bodySmall, color = palette.textMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                VaultSecondaryButton(
                                    text = "Open in torrent app",
                                    onClick = {
                                        runCatching {
                                            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(task.magnetUri)))
                                        }.onFailure {
                                            onPostMessage("No magnet/torrent handler app installed.")
                                        }
                                    },
                                    icon = { Icon(Icons.AutoMirrored.Rounded.OpenInNew, null, Modifier.size(16.dp)) },
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }
                    }
                }
            }
        }
    }

    if (showAddMagnet) {
        var title by remember { mutableStateOf("") }
        var season by remember { mutableStateOf("") }
        var magnet by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddMagnet = false },
            containerColor = palette.bgCard,
            title = { Text("Add magnet link", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Anime title") }, singleLine = true)
                    OutlinedTextField(value = season, onValueChange = { season = it }, label = { Text("Season / Episode (optional)") }, singleLine = true)
                    OutlinedTextField(value = magnet, onValueChange = { magnet = it }, label = { Text("magnet:?xt=...") }, maxLines = 3)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onAddMagnet(title, magnet, season)
                    showAddMagnet = false
                }) { Text("Save", color = palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showAddMagnet = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }
}
