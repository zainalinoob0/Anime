package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.core.SeriesGroup
import com.example.data.local.DownloadTaskEntity
import com.example.data.local.FranchiseEntity
import com.example.data.local.ReleaseCalendarEntity
import com.example.data.local.SeasonEntity
import com.example.data.local.WatchedDirectoryEntity
import com.example.data.remote.AniListMedia
import com.example.data.repository.AppPreferences
import com.example.data.repository.DeviceStorageInfo
import com.example.data.repository.DuplicateGroup
import com.example.data.repository.VaultRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class LibrarySort(val label: String) {
    TITLE("Title A–Z"),
    RATING("Highest Rated"),
    SIZE("Largest Size"),
    ADDED("Recently Added"),
    STATUS("Watch Status")
}

data class DiscoverUiState(
    val loading: Boolean = false,
    val upcoming: Boolean = false,
    val announced: Boolean = false,
    val sort: String = "START_DATE_DESC",
    val genre: String? = null,
    val theme: String? = null,
    val format: String? = null,
    val page: Int = 1,
    val items: List<AniListMedia> = emptyList(),
    val hasNextPage: Boolean = false,
    val fromCache: Boolean = false,
    val savedAt: Long? = null,
    val errorMessage: String? = null,
    val warningMessage: String? = null
)

data class VaultUiState(
    val searchQuery: String = "",
    val watchFilter: String = "ALL",
    val storageFilter: String = "ALL",
    val sort: LibrarySort = LibrarySort.TITLE,
    val isRefreshing: Boolean = false,
    val isSearchingAniList: Boolean = false,
    val aniListSearchResults: List<AniListMedia> = emptyList(),
    val aniListSearchError: String? = null,
    val statusBanner: String? = null,
    val isScanningFolder: Boolean = false,
    val weekOffset: Int = 0
)

class VaultViewModel(val repository: VaultRepository) : ViewModel() {

    private val _uiState = MutableStateFlow(VaultUiState())
    val uiState: StateFlow<VaultUiState> = _uiState.asStateFlow()

    private val _discoverState = MutableStateFlow(DiscoverUiState())
    val discoverState: StateFlow<DiscoverUiState> = _discoverState.asStateFlow()

    val preferences: StateFlow<AppPreferences> = repository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val franchises: StateFlow<List<FranchiseEntity>> = repository.franchisesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val seriesGroups: StateFlow<List<SeriesGroup>> = repository.seriesGroupsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSeasons: StateFlow<List<SeasonEntity>> = repository.allSeasonsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val watchedDirs: StateFlow<List<WatchedDirectoryEntity>> = repository.watchedDirsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val calendarEntries: StateFlow<List<ReleaseCalendarEntity>> = repository.calendarFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val downloads: StateFlow<List<DownloadTaskEntity>> = repository.downloadsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val duplicates: StateFlow<List<DuplicateGroup>> = combine(franchises, allSeasons) { f, s ->
        repository.detectDuplicates(f, s)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val filteredLibrary: StateFlow<List<SeriesGroup>> = combine(seriesGroups, _uiState) { groups, ui ->
        val q = ui.searchQuery.trim().lowercase()
        val filtered = groups.filter { g ->
            val rep = g.representative
            val matchesQuery = q.isEmpty() ||
                g.displayTitle.lowercase().contains(q) ||
                (rep.titleRomaji?.lowercase()?.contains(q) == true) ||
                (rep.titleNative?.lowercase()?.contains(q) == true)
            val matchesWatch = ui.watchFilter == "ALL" || rep.watchStatus == ui.watchFilter
            val matchesStorage = when (ui.storageFilter) {
                "ON_DISK" -> g.storageState == "ON_DISK" || g.storageState == "PARTIALLY_ON_DISK"
                "RECLAIM" -> rep.watchStatus == "WATCHED" &&
                    (g.storageState == "ON_DISK" || g.storageState == "PARTIALLY_ON_DISK") &&
                    g.totalSizeBytes > 0
                else -> true
            }
            matchesQuery && matchesWatch && matchesStorage
        }
        when (ui.sort) {
            LibrarySort.TITLE -> filtered.sortedBy { it.displayTitle.lowercase() }
            LibrarySort.RATING -> filtered.sortedByDescending { it.representative.userRating ?: -1 }
            LibrarySort.SIZE -> filtered.sortedByDescending { it.totalSizeBytes }
            LibrarySort.ADDED -> filtered.sortedByDescending { it.representative.createdAt }
            LibrarySort.STATUS -> filtered.sortedBy { it.representative.watchStatus }
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val deviceStorage: DeviceStorageInfo get() = repository.deviceStorageInfo()

    init {
        viewModelScope.launch {
            loadDiscover(forceRefresh = false)
        }
    }

    fun updateSearch(query: String) { _uiState.value = _uiState.value.copy(searchQuery = query) }
    fun setWatchFilter(status: String) { _uiState.value = _uiState.value.copy(watchFilter = status) }
    fun setStorageFilter(state: String) { _uiState.value = _uiState.value.copy(storageFilter = state) }
    fun setSort(sort: LibrarySort) { _uiState.value = _uiState.value.copy(sort = sort) }
    fun shiftWeek(delta: Int) {
        _uiState.value = _uiState.value.copy(weekOffset = if (delta == 0) 0 else _uiState.value.weekOffset + delta)
    }
    fun clearBanner() { _uiState.value = _uiState.value.copy(statusBanner = null) }
    fun postMessage(msg: String) { _uiState.value = _uiState.value.copy(statusBanner = msg) }

    fun searchAniList(query: String) {
        if (query.isBlank()) return
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isSearchingAniList = true, aniListSearchError = null)
            val allow = preferences.value.allowMature && preferences.value.adultUnlocked
            val results = repository.api.searchAnime(query, allowMature = allow)
            _uiState.value = _uiState.value.copy(
                isSearchingAniList = false,
                aniListSearchResults = results,
                aniListSearchError = if (results.isEmpty()) repository.api.lastError ?: "No matching anime found." else null
            )
        }
    }

    fun clearAniListSearch() {
        _uiState.value = _uiState.value.copy(aniListSearchResults = emptyList(), aniListSearchError = null)
    }

    fun addFromAniList(media: AniListMedia, watchStatus: String = "WATCHING", onDone: ((Long) -> Unit)? = null) {
        viewModelScope.launch {
            val (fid, created) = repository.addFromAniList(media, watchStatus)
            postMessage(if (created) "Added \"${media.displayTitle(preferences.value.preferEnglish)}\" to library." else "Already in library.")
            onDone?.invoke(fid)
        }
    }

    fun addCustomEntry(title: String, status: String, rating: Int?, notes: String, format: String, genres: List<String>, onDone: (() -> Unit)? = null) {
        viewModelScope.launch {
            runCatching {
                repository.addCustomFranchise(title, status, rating, notes, genres, format)
            }.onSuccess {
                postMessage("Added \"$title\" to library.")
                onDone?.invoke()
            }.onFailure {
                postMessage(it.message ?: "Could not add entry.")
            }
        }
    }

    fun refreshMetadata() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isRefreshing = true)
            repository.refreshMetadataAndCalendar()
                .onSuccess { count ->
                    postMessage(if (count > 0) "Synced metadata · $count update${if (count == 1) "" else "s"} found." else "Library metadata and calendar synced.")
                }
                .onFailure { err ->
                    postMessage(err.message ?: "Could not reach AniList.")
                }
            _uiState.value = _uiState.value.copy(isRefreshing = false)
        }
    }

    fun rematchFranchise(fid: Long, media: AniListMedia, onDone: () -> Unit) {
        viewModelScope.launch {
            runCatching { repository.rematchFranchise(fid, media) }
                .onSuccess {
                    postMessage("Rematched to \"${media.displayTitle(preferences.value.preferEnglish)}\".")
                    onDone()
                }
                .onFailure { postMessage(it.message ?: "Rematch failed.") }
        }
    }

    fun updateWatchStatus(fid: Long, status: String) = viewModelScope.launch { repository.updateWatchStatus(fid, status) }
    fun updateRating(fid: Long, rating: Int?) = viewModelScope.launch { repository.updateRating(fid, rating) }
    fun updateNotes(fid: Long, notes: String) = viewModelScope.launch { repository.updateNotes(fid, notes) }
    fun updateTitle(fid: Long, title: String) = viewModelScope.launch { repository.updateTitle(fid, title) }
    fun deleteFranchise(fid: Long, onDone: () -> Unit = {}) = viewModelScope.launch {
        repository.deleteFranchise(fid)
        postMessage("Removed entry from library.")
        onDone()
    }
    fun markFranchiseFilesRemoved(fid: Long) = viewModelScope.launch {
        repository.markFranchiseFilesRemoved(fid)
        postMessage("Marked local files removed.")
    }
    fun markSeasonRemoved(seasonId: Long) = viewModelScope.launch {
        repository.markSeasonRemoved(seasonId)
        postMessage("Season marked as removed.")
    }
    fun updateSeasonNumber(seasonId: Long, num: Int) = viewModelScope.launch {
        runCatching { repository.updateSeasonNumber(seasonId, num) }
            .onSuccess { postMessage("Updated season number to S$num.") }
            .onFailure { postMessage(it.message ?: "Invalid season number.") }
    }
    fun addSeason(fid: Long, number: Int, title: String, type: String, episodes: Int?) = viewModelScope.launch {
        repository.addSeason(fid, number, title, type, episodes)
        postMessage("Added $title.")
    }
    fun recordPlayback(fid: Long, label: String) = viewModelScope.launch { repository.recordPlayback(fid, label) }
    fun groupWithSeries(sourceId: Long, targetId: Long) = viewModelScope.launch {
        repository.groupWithSeries(sourceId, targetId)
        postMessage("Series grouped together.")
    }
    fun resetSeriesGrouping(fid: Long) = viewModelScope.launch {
        repository.resetSeriesGrouping(fid)
        postMessage("Series grouping reset.")
    }

    fun setUpdateDisposition(fid: Long, disposition: String) = viewModelScope.launch {
        repository.setUpdateDisposition(fid, disposition)
    }
    fun dismissUpdate(fid: Long) = viewModelScope.launch { repository.dismissUpdate(fid) }
    fun markWatchedAndClearUpdate(fid: Long) = viewModelScope.launch { repository.markWatchedAndClearUpdate(fid) }

    // Discover
    fun updateDiscoverFilters(
        upcoming: Boolean = _discoverState.value.upcoming,
        announced: Boolean = _discoverState.value.announced,
        sort: String = _discoverState.value.sort,
        genre: String? = _discoverState.value.genre,
        theme: String? = _discoverState.value.theme,
        format: String? = _discoverState.value.format,
        page: Int = 1,
        forceRefresh: Boolean = false
    ) {
        _discoverState.value = _discoverState.value.copy(
            upcoming = upcoming,
            announced = announced,
            sort = sort,
            genre = genre,
            theme = theme,
            format = format,
            page = page
        )
        loadDiscover(forceRefresh = forceRefresh)
    }

    fun loadDiscover(forceRefresh: Boolean) {
        val st = _discoverState.value
        viewModelScope.launch {
            _discoverState.value = st.copy(loading = true, errorMessage = null, warningMessage = null)
            repository.discoverReleasesCached(
                upcoming = st.upcoming,
                announced = st.announced,
                page = st.page,
                sort = st.sort,
                genre = st.genre,
                theme = st.theme,
                mediaFormat = st.format,
                forceRefresh = forceRefresh
            ).onSuccess { res ->
                _discoverState.value = _discoverState.value.copy(
                    loading = false,
                    items = res.items,
                    hasNextPage = res.hasNextPage,
                    fromCache = res.fromCache,
                    savedAt = res.savedAt,
                    warningMessage = res.warning
                )
            }.onFailure { err ->
                _discoverState.value = _discoverState.value.copy(
                    loading = false,
                    errorMessage = if (!forceRefresh) "No saved results for these filters yet. Tap \"Check new animes\" to fetch from AniList."
                    else (err.message ?: "Could not check AniList.")
                )
            }
        }
    }

    // Folders & scanning
    fun addAndScanFolder(uri: Uri) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isScanningFolder = true)
            val dir = repository.addWatchedDirectory(uri)
            repository.scanDirectory(dir)
                .onSuccess { count -> postMessage("Scanned \"${dir.displayName}\" · indexed $count video file${if (count == 1) "" else "s"}.") }
                .onFailure { postMessage(it.message ?: "Scan failed.") }
            _uiState.value = _uiState.value.copy(isScanningFolder = false)
        }
    }

    fun rescanDirectory(dir: WatchedDirectoryEntity) {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isScanningFolder = true)
            repository.scanDirectory(dir)
                .onSuccess { count -> postMessage("Rescanned \"${dir.displayName}\" · $count videos found.") }
                .onFailure { postMessage(it.message ?: "Rescan failed.") }
            _uiState.value = _uiState.value.copy(isScanningFolder = false)
        }
    }

    fun removeDirectory(dir: WatchedDirectoryEntity) = viewModelScope.launch {
        repository.removeWatchedDirectory(dir)
        postMessage("Removed folder \"${dir.displayName}\".")
    }

    // TXT Import
    fun importWatchedTxt(text: String, ignoreDuplicates: Boolean = true, onDone: ((String) -> Unit)? = null) {
        viewModelScope.launch {
            val summary = repository.importWatchedTxt(text, ignoreDuplicates)
            val msg = "Imported ${summary.added} title${if (summary.added == 1) "" else "s"} (${summary.skippedDuplicates} skipped)."
            postMessage(msg)
            onDone?.invoke(msg)
        }
    }

    // Downloads queue
    fun addMagnetTask(title: String, magnetUri: String, franchiseId: Long? = null, seasonLabel: String = "") {
        viewModelScope.launch {
            runCatching { repository.addDownloadTask(title, magnetUri, franchiseId, seasonLabel) }
                .onSuccess { postMessage("Saved magnet link to queue.") }
                .onFailure { postMessage(it.message ?: "Invalid magnet link.") }
        }
    }
    fun updateDownloadStatus(id: Long, status: String) = viewModelScope.launch { repository.updateDownloadStatus(id, status) }
    fun deleteDownloadTask(task: DownloadTaskEntity) = viewModelScope.launch { repository.deleteDownloadTask(task) }

    // Preferences
    fun setTheme(themeId: String) = viewModelScope.launch { repository.setTheme(themeId) }
    fun setTextScale(scale: Float) = viewModelScope.launch { repository.setTextScale(scale) }
    fun setBoolPref(key: String, value: Boolean) = viewModelScope.launch { repository.setBoolPref(key, value) }
    fun clearDiscoveryCache() = viewModelScope.launch {
        repository.clearDiscoveryCache()
        postMessage("Discovery cache cleared.")
    }

    // Adult content lock
    fun configureAdultPassword(password: String, qa: List<Pair<String, String>>, onResult: (Result<Unit>) -> Unit) {
        viewModelScope.launch {
            val res = runCatching { repository.configureAdultPassword(password, qa) }
            onResult(res)
        }
    }
    fun unlockAdult(password: String, onResult: (Boolean) -> Unit) = viewModelScope.launch {
        onResult(repository.unlockAdult(password))
    }
    fun lockAdult() = viewModelScope.launch {
        repository.lockAdult()
        postMessage("Mature content locked.")
    }
    suspend fun getSecurityQuestions(): List<String> = repository.getSecurityQuestions()
    fun resetAdultPassword(answers: List<String>, newPwd: String, onResult: (Result<Boolean>) -> Unit) {
        viewModelScope.launch {
            onResult(runCatching { repository.resetAdultPasswordWithAnswers(answers, newPwd) })
        }
    }

    // Backups
    suspend fun buildJsonBackup(): String = repository.exportLibraryJson()
    suspend fun buildCsvExport(): String = repository.exportLibraryCsv()
    fun restoreJsonBackup(raw: String) = viewModelScope.launch {
        runCatching { repository.restoreLibraryJson(raw) }
            .onSuccess { count -> postMessage("Restored $count series from backup.") }
            .onFailure { postMessage("Restore failed: ${it.message}") }
    }

    class Factory(private val repository: VaultRepository) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return VaultViewModel(repository) as T
        }
    }
}
