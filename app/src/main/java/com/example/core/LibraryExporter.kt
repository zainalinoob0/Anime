package com.example.core

import com.example.data.local.FranchiseEntity
import com.example.data.local.SeasonEntity
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
data class ExportedFranchise(
    val franchise: FranchiseEntity,
    val seasons: List<SeasonEntity>
)

@Serializable
data class LibraryBackupPayload(
    val app: String = "Anime Vault",
    val version: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val items: List<ExportedFranchise>
)

object LibraryExporter {
    private val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }

    fun toJson(franchises: List<FranchiseEntity>, allSeasons: List<SeasonEntity>): String {
        val grouped = allSeasons.groupBy { it.franchiseId }
        val payload = LibraryBackupPayload(
            items = franchises.map { f ->
                ExportedFranchise(franchise = f, seasons = grouped[f.id].orEmpty())
            }
        )
        return json.encodeToString(payload)
    }

    fun fromJson(raw: String): LibraryBackupPayload = json.decodeFromString(raw)

    fun toCsv(franchises: List<FranchiseEntity>): String {
        val sb = StringBuilder()
        val headers = listOf(
            "ID", "AniList ID", "Display Title", "English Title", "Romaji Title",
            "Japanese Title", "Genres", "Watch Status", "Storage State",
            "Size (GB)", "User Rating", "Notes", "Root Folder", "Created At"
        )
        sb.appendLine(headers.joinToString(",") { AnimeParser.safeCsvCell(it) })
        for (f in franchises) {
            val sizeGb = String.format(java.util.Locale.US, "%.2f", f.totalSizeBytes / (1024.0 * 1024.0 * 1024.0))
            val genresText = runCatching {
                json.decodeFromString<List<String>>(f.genres).joinToString(", ")
            }.getOrDefault(f.genres)
            val row = listOf(
                f.id.toString(),
                f.anilistId?.toString().orEmpty(),
                f.displayTitle,
                f.titleEn.orEmpty(),
                f.titleRomaji.orEmpty(),
                f.titleNative.orEmpty(),
                genresText,
                f.watchStatus,
                f.storageState,
                sizeGb,
                f.userRating?.toString().orEmpty(),
                f.userNotes,
                f.rootFolderPath.orEmpty(),
                f.createdAt.toString()
            )
            sb.appendLine(row.joinToString(",") { AnimeParser.safeCsvCell(it) })
        }
        return sb.toString()
    }
}
