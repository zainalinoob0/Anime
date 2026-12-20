package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.LockOpen
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.example.core.AdultContentLock
import com.example.data.repository.AppPreferences
import com.example.ui.components.SectionHeader
import com.example.ui.components.VaultPanel
import com.example.ui.components.VaultPrimaryButton
import com.example.ui.components.VaultSecondaryButton
import com.example.ui.theme.ALL_VAULT_PALETTES
import com.example.ui.theme.LocalVaultPalette
import com.example.ui.theme.VaultPalette
import kotlinx.coroutines.launch

@Composable
fun SettingsScreen(
    preferences: AppPreferences,
    libraryCount: Int,
    onSetTheme: (String) -> Unit,
    onSetTextScale: (Float) -> Unit,
    onSetBoolPref: (String, Boolean) -> Unit,
    onOpenImportTxt: () -> Unit,
    onClearCache: () -> Unit,
    onExportJson: suspend () -> String,
    onExportCsv: suspend () -> String,
    onRestoreJson: (String) -> Unit,
    onConfigureAdultPassword: (String, List<Pair<String, String>>, (Result<Unit>) -> Unit) -> Unit,
    onUnlockAdult: (String, (Boolean) -> Unit) -> Unit,
    onLockAdult: () -> Unit,
    onPostMessage: (String) -> Unit
) {
    val palette = LocalVaultPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var showSetPassword by remember { mutableStateOf(false) }
    var showUnlockDialog by remember { mutableStateOf(false) }

    val jsonSaveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val data = onExportJson()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(data.toByteArray()) }
                }.onSuccess { onPostMessage("JSON backup saved.") }
                    .onFailure { onPostMessage("Export failed: ${it.message}") }
            }
        }
    }

    val csvSaveLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                runCatching {
                    val data = onExportCsv()
                    context.contentResolver.openOutputStream(uri)?.use { it.write(data.toByteArray()) }
                }.onSuccess { onPostMessage("CSV export saved.") }
                    .onFailure { onPostMessage("Export failed: ${it.message}") }
            }
        }
    }

    val jsonRestoreLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { raw ->
                if (!raw.isNullOrBlank()) onRestoreJson(raw)
            }.onFailure {
                onPostMessage("Could not read backup file.")
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(palette.bgPrimary),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 100.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item {
            Column {
                Text("Settings", style = MaterialTheme.typography.displaySmall, color = palette.textPrimary)
                Text(
                    "Your library, theme, and backup preferences · Saved automatically",
                    style = MaterialTheme.typography.bodySmall,
                    color = palette.textSecondary
                )
            }
        }

        // Theme Previews (4 themes matching desktop Settings!)
        item {
            VaultPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(tag = "APPEARANCE", title = "Appearance & accessibility")
                    ALL_VAULT_PALETTES.chunked(2).forEach { pair ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { themeItem ->
                                ThemePreviewCard(
                                    theme = themeItem,
                                    selected = preferences.themeId == themeItem.id,
                                    onClick = { onSetTheme(themeItem.id) },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = palette.border)

                    SettingToggleRow(
                        title = "Compact library",
                        subtitle = "Show a compact list instead of the poster grid",
                        checked = preferences.compactLibrary,
                        onCheckedChange = { onSetBoolPref("compact_library", it) }
                    )
                    SettingToggleRow(
                        title = "Reduce motion",
                        subtitle = "Disable extra visual transitions",
                        checked = preferences.reduceMotion,
                        onCheckedChange = { onSetBoolPref("reduce_motion", it) }
                    )
                    SettingToggleRow(
                        title = "High contrast",
                        subtitle = "Stronger borders and outlines",
                        checked = preferences.highContrast,
                        onCheckedChange = { onSetBoolPref("high_contrast", it) }
                    )
                    SettingToggleRow(
                        title = "Decorative tags & rings",
                        subtitle = "Show /// tags and subtle poster rings",
                        checked = preferences.decorations,
                        onCheckedChange = { onSetBoolPref("decorations", it) }
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text("Text size", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            listOf(1.0f to "Default", 1.15f to "Large", 1.3f to "Extra large").forEach { (scale, label) ->
                                val selected = preferences.textScale == scale
                                Surface(
                                    onClick = { onSetTextScale(scale) },
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (selected) palette.accent.copy(alpha = 0.16f) else palette.bgRaised,
                                    border = BorderStroke(if (selected) 1.5.dp else 1.dp, if (selected) palette.accent else palette.border),
                                    modifier = Modifier.weight(1f).height(48.dp)
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.labelLarge,
                                            color = if (selected) palette.chipText else palette.textPrimary
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Metadata & Adult Access
        item {
            VaultPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SectionHeader(tag = "METADATA", title = "Metadata & mature access")
                    SettingToggleRow(
                        title = "Prefer English titles",
                        subtitle = "Fallback to Romaji when English is absent",
                        checked = preferences.preferEnglish,
                        onCheckedChange = { onSetBoolPref("prefer_english", it) }
                    )
                    SettingToggleRow(
                        title = "Auto-sync metadata",
                        subtitle = "Keep AniList airing details updated when refreshing",
                        checked = preferences.autoMetadata,
                        onCheckedChange = { onSetBoolPref("metadata_auto", it) }
                    )
                    HorizontalDivider(color = palette.border)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Mature (18+) content", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                            Text(
                                text = when {
                                    preferences.adultUnlocked && preferences.allowMature -> "Unlocked for this session"
                                    preferences.adultPasswordConfigured -> "Protected by password"
                                    else -> "Hidden by default"
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = palette.textSecondary
                            )
                        }
                        Icon(
                            imageVector = if (preferences.adultUnlocked && preferences.allowMature) Icons.Rounded.LockOpen else Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (preferences.adultUnlocked && preferences.allowMature) palette.warning else palette.textMuted
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (!preferences.adultPasswordConfigured) {
                            VaultSecondaryButton(
                                text = "Set lock & unlock",
                                onClick = { showSetPassword = true },
                                modifier = Modifier.weight(1f)
                            )
                        } else if (preferences.adultUnlocked && preferences.allowMature) {
                            VaultSecondaryButton(
                                text = "Lock now",
                                onClick = onLockAdult,
                                modifier = Modifier.weight(1f)
                            )
                        } else {
                            VaultPrimaryButton(
                                text = "Unlock",
                                onClick = { showUnlockDialog = true },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                    HorizontalDivider(color = palette.border)
                    VaultSecondaryButton(
                        text = "Import watched TXT list",
                        onClick = onOpenImportTxt,
                        icon = { Icon(Icons.Rounded.UploadFile, null, Modifier.size(18.dp)) },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // Database & Backups
        item {
            VaultPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    SectionHeader(tag = "BACKUP", title = "Database & exports")
                    Text(
                        "$libraryCount titles stored locally in Room SQLite. Media files remain untouched.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VaultPrimaryButton(
                            text = "Export JSON",
                            onClick = { jsonSaveLauncher.launch("anime_vault_backup.json") },
                            modifier = Modifier.weight(1f)
                        )
                        VaultSecondaryButton(
                            text = "Export CSV",
                            onClick = { csvSaveLauncher.launch("anime_vault_export.csv") },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        VaultSecondaryButton(
                            text = "Restore JSON",
                            onClick = { jsonRestoreLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f)
                        )
                        VaultSecondaryButton(
                            text = "Clear cache",
                            onClick = onClearCache,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            VaultPanel(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("Anime Vault · Android v1.2.2", style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
                    Text(
                        "Local-first anime collection manager powered by Room, Jetpack Compose, and AniList GraphQL.",
                        style = MaterialTheme.typography.bodySmall,
                        color = palette.textSecondary
                    )
                }
            }
        }
    }

    if (showSetPassword) {
        var pwd by remember { mutableStateOf("") }
        var a1 by remember { mutableStateOf("") }
        var a2 by remember { mutableStateOf("") }
        var a3 by remember { mutableStateOf("") }
        val qs = AdultContentLock.defaultSecurityQuestions.take(3)
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showSetPassword = false },
            containerColor = palette.bgCard,
            title = { Text("Configure mature content lock", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pwd,
                        onValueChange = { pwd = it },
                        label = { Text("Password (4+ chars)") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    OutlinedTextField(value = a1, onValueChange = { a1 = it }, label = { Text(qs[0]) }, singleLine = true)
                    OutlinedTextField(value = a2, onValueChange = { a2 = it }, label = { Text(qs[1]) }, singleLine = true)
                    OutlinedTextField(value = a3, onValueChange = { a3 = it }, label = { Text(qs[2]) }, singleLine = true)
                    err?.let { Text(it, color = palette.danger, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onConfigureAdultPassword(pwd, listOf(qs[0] to a1, qs[1] to a2, qs[2] to a3)) { res ->
                        res.onSuccess {
                            showSetPassword = false
                            onPostMessage("Mature content lock configured & unlocked.")
                        }.onFailure { err = it.message }
                    }
                }) { Text("Save", color = palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showSetPassword = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }

    if (showUnlockDialog) {
        var pwd by remember { mutableStateOf("") }
        var err by remember { mutableStateOf<String?>(null) }
        AlertDialog(
            onDismissRequest = { showUnlockDialog = false },
            containerColor = palette.bgCard,
            title = { Text("Unlock mature content", color = palette.textPrimary) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = pwd,
                        onValueChange = { pwd = it },
                        label = { Text("Password") },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true
                    )
                    err?.let { Text(it, color = palette.danger, style = MaterialTheme.typography.bodySmall) }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    onUnlockAdult(pwd) { ok ->
                        if (ok) {
                            showUnlockDialog = false
                            onPostMessage("Mature content unlocked.")
                        } else {
                            err = "Incorrect password."
                        }
                    }
                }) { Text("Unlock", color = palette.accent) }
            },
            dismissButton = {
                TextButton(onClick = { showUnlockDialog = false }) { Text("Cancel", color = palette.textSecondary) }
            }
        )
    }
}

@Composable
private fun ThemePreviewCard(
    theme: VaultPalette,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val activePalette = LocalVaultPalette.current
    val shape = RoundedCornerShape(14.dp)
    Column(
        modifier = modifier
            .clip(shape)
            .background(activePalette.bgCard)
            .border(if (selected) 2.dp else 1.dp, if (selected) activePalette.accent else activePalette.border, shape)
            .clickable(onClick = onClick)
            .padding(10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Mini swatch preview matching desktop Settings screenshot
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(theme.bgPrimary)
                .border(1.dp, theme.border, RoundedCornerShape(8.dp))
                .padding(6.dp)
        ) {
            Row(modifier = Modifier.fillMaxSize(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                Box(
                    modifier = Modifier
                        .width(12.dp)
                        .height(32.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(theme.bgCard)
                ) {
                    Box(
                        modifier = Modifier
                            .padding(2.dp)
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(theme.accent)
                    )
                }
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Box(modifier = Modifier.fillMaxWidth().height(12.dp).clip(RoundedCornerShape(3.dp)).background(theme.bgCard))
                    Box(modifier = Modifier.fillMaxWidth(0.75f).height(10.dp).clip(RoundedCornerShape(3.dp)).background(theme.bgRaised))
                }
            }
        }
        Column {
            Text(
                text = theme.label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                color = if (selected) activePalette.chipText else activePalette.textPrimary,
                maxLines = 1
            )
            Text(
                text = theme.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = activePalette.textMuted,
                maxLines = 1
            )
        }
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = LocalVaultPalette.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f).padding(end = 12.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = palette.textPrimary)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.textSecondary,
                uncheckedTrackColor = palette.bgRaised
            )
        )
    }
}
