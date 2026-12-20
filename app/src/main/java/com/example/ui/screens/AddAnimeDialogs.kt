package com.example.ui.screens

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.UploadFile
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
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
import com.example.data.remote.AniListMedia
import com.example.ui.components.FilterChipPill
import com.example.ui.components.PosterArt
import com.example.ui.components.VaultPrimaryButton
import com.example.ui.components.VaultSecondaryButton
import com.example.ui.theme.LocalVaultPalette

@Composable
fun AddAnimeDialog(
    initialTab: Int = 0,
    searchResults: List<AniListMedia>,
    isSearching: Boolean,
    searchError: String?,
    preferEnglish: Boolean,
    onDismiss: () -> Unit,
    onSearchAniList: (String) -> Unit,
    onAddAniList: (AniListMedia) -> Unit,
    onAddCustom: (title: String, status: String, rating: Int?, notes: String, format: String) -> Unit,
    onImportTxt: (String) -> Unit
) {
    val palette = LocalVaultPalette.current
    val context = LocalContext.current
    var tab by remember { mutableIntStateOf(initialTab) }

    var searchQuery by remember { mutableStateOf("") }
    var customTitle by remember { mutableStateOf("") }
    var customStatus by remember { mutableStateOf("WATCHING") }
    var customFormat by remember { mutableStateOf("TV") }
    var customRating by remember { mutableStateOf("") }
    var customNotes by remember { mutableStateOf("") }
    var txtInput by remember { mutableStateOf("") }

    val txtPicker = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.onSuccess { text ->
                if (!text.isNullOrBlank()) txtInput = text
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = palette.bgCard,
        title = { Text("Add to Anime Vault", color = palette.textPrimary) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChipPill("AniList", tab == 0, { tab = 0 }, Modifier.weight(1f))
                    FilterChipPill("Custom", tab == 1, { tab = 1 }, Modifier.weight(1f))
                    FilterChipPill("TXT List", tab == 2, { tab = 2 }, Modifier.weight(1f))
                }

                when (tab) {
                    0 -> {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                placeholder = { Text("Search AniList…") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            VaultPrimaryButton(
                                text = "Find",
                                onClick = { onSearchAniList(searchQuery) },
                                enabled = !isSearching && searchQuery.isNotBlank()
                            )
                        }
                        if (isSearching) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CircularProgressIndicator(Modifier.size(16.dp), strokeWidth = 2.dp, color = palette.accent)
                                Spacer(Modifier.width(8.dp))
                                Text("Searching AniList…", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                            }
                        } else if (!searchError.isNullOrBlank()) {
                            Text(searchError, style = MaterialTheme.typography.bodySmall, color = palette.danger)
                        }
                        LazyColumn(
                            modifier = Modifier.height(240.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            items(searchResults, key = { it.id }) { media ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .border(1.dp, palette.border, RoundedCornerShape(10.dp))
                                        .clickable { onAddAniList(media); onDismiss() }
                                        .padding(8.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    PosterArt(
                                        title = media.displayTitle(preferEnglish),
                                        coverUrl = media.coverUrl,
                                        cornerRadius = 6.dp,
                                        modifier = Modifier.width(42.dp).height(58.dp)
                                    )
                                    Spacer(Modifier.width(10.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(media.displayTitle(preferEnglish), style = MaterialTheme.typography.titleSmall, color = palette.textPrimary, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text("${media.format ?: "TV"} · ${media.seasonYear ?: "?"} · ${media.episodes ?: "?"} eps", style = MaterialTheme.typography.bodySmall, color = palette.textSecondary)
                                    }
                                    Icon(Icons.Rounded.Add, contentDescription = "Add", tint = palette.accent)
                                }
                            }
                        }
                    }

                    1 -> {
                        OutlinedTextField(value = customTitle, onValueChange = { customTitle = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("WATCHING" to "Watching", "WATCHED" to "Watched", "PLAN_TO_WATCH" to "Plan", "DROPPED" to "Dropped")) { (k, l) ->
                                FilterChipPill(l, customStatus == k, { customStatus = k })
                            }
                        }
                        LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            items(listOf("TV", "MOVIE", "OVA", "SPECIAL", "ONA")) { f ->
                                FilterChipPill(f, customFormat == f, { customFormat = f })
                            }
                        }
                        OutlinedTextField(value = customRating, onValueChange = { customRating = it.filter(Char::isDigit).take(2) }, label = { Text("Rating 1–10 (optional)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
                        OutlinedTextField(value = customNotes, onValueChange = { customNotes = it }, label = { Text("Notes (optional)") }, maxLines = 2, modifier = Modifier.fillMaxWidth())
                        VaultPrimaryButton(
                            text = "Add custom entry",
                            enabled = customTitle.isNotBlank(),
                            onClick = {
                                val r = customRating.toIntOrNull()?.takeIf { it in 1..10 }
                                onAddCustom(customTitle, customStatus, r, customNotes, customFormat)
                                onDismiss()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    2 -> {
                        VaultSecondaryButton(
                            text = "Pick .txt file",
                            onClick = { txtPicker.launch(arrayOf("text/plain", "*/*")) },
                            icon = { Icon(Icons.Rounded.UploadFile, null, Modifier.size(18.dp)) },
                            modifier = Modifier.fillMaxWidth()
                        )
                        OutlinedTextField(
                            value = txtInput,
                            onValueChange = { txtInput = it },
                            label = { Text("Paste anime titles (one per line)") },
                            placeholder = { Text("1. Frieren\n2. Steins;Gate // masterpiece") },
                            minLines = 5,
                            maxLines = 8,
                            modifier = Modifier.fillMaxWidth()
                        )
                        VaultPrimaryButton(
                            text = "Import as Watched",
                            enabled = txtInput.isNotBlank(),
                            onClick = { onImportTxt(txtInput); onDismiss() },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close", color = palette.textSecondary) }
        }
    )
}
