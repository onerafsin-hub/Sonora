package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.audio.PlaybackController
import com.example.data.model.AppThemeMode
import com.example.data.model.AudioQuality
import com.example.data.model.EqualizerPreset
import com.example.data.model.LibraryFilter
import com.example.data.model.PlaybackState
import com.example.data.model.Playlist
import com.example.data.model.SleepTimerOption
import com.example.data.model.SortOrder
import com.example.data.model.Track
import com.example.data.model.UserSettings
import com.example.data.repository.MusicRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class SonoraUiState(
    val tracks: List<Track> = emptyList(),
    val onlineTrendingTracks: List<Track> = emptyList(),
    val onlineSearchResults: List<Track> = emptyList(),
    val isLoadingTrending: Boolean = false,
    val isSearchingOnline: Boolean = false,
    val onlineError: String? = null,
    val isLoadingLyrics: Boolean = false,
    val playlists: List<Playlist> = emptyList(),
    val settings: UserSettings = UserSettings(),
    val playback: PlaybackState = PlaybackState(),
    val selectedMood: String = "Tümü",
    val searchQuery: String = "",
    val libraryFilter: LibraryFilter = LibraryFilter.ALL,
    val sortOrder: SortOrder = SortOrder.RECENT,
    val activePlaylistId: String? = null,
    val isLikedCollectionOpen: Boolean = false,
    val isDownloadedCollectionOpen: Boolean = false,
    val isPlayerExpanded: Boolean = false,
    val showLyricsInPlayer: Boolean = false,
    val showQueueSheet: Boolean = false,
    val showEqSheet: Boolean = false,
    val showSleepTimerSheet: Boolean = false,
    val showCreatePlaylistDialog: Boolean = false,
    val editingPlaylist: Playlist? = null,
    val trackForActions: Track? = null,
    val trackForAddToPlaylist: Track? = null,
    val snackbarMessage: String? = null,
) {
    val activePlaylist: Playlist?
        get() = playlists.firstOrNull { it.id == activePlaylistId }

    val likedTracks: List<Track>
        get() = tracks.filter { it.isLiked }

    val downloadedTracks: List<Track>
        get() = tracks.filter { it.isDownloaded }

    val localTracks: List<Track>
        get() = tracks.filter { it.isLocalFile }

    val visibleTracks: List<Track>
        get() = if (settings.offlineMode) tracks.filter { it.isDownloaded || it.isLocalFile } else tracks

    val isDetailOpen: Boolean
        get() = activePlaylistId != null || isLikedCollectionOpen || isDownloadedCollectionOpen
}

private data class OnlineUiState(
    val trending: List<Track> = emptyList(),
    val searchResults: List<Track> = emptyList(),
    val isLoadingTrending: Boolean = false,
    val isSearching: Boolean = false,
    val error: String? = null,
    val isLoadingLyrics: Boolean = false,
)

private data class LocalUiFlags(
    val selectedMood: String = "Tümü",
    val searchQuery: String = "",
    val libraryFilter: LibraryFilter = LibraryFilter.ALL,
    val sortOrder: SortOrder = SortOrder.RECENT,
    val activePlaylistId: String? = null,
    val isLikedCollectionOpen: Boolean = false,
    val isDownloadedCollectionOpen: Boolean = false,
    val isPlayerExpanded: Boolean = false,
    val showLyricsInPlayer: Boolean = false,
    val showQueueSheet: Boolean = false,
    val showEqSheet: Boolean = false,
    val showSleepTimerSheet: Boolean = false,
    val showCreatePlaylistDialog: Boolean = false,
    val editingPlaylist: Playlist? = null,
    val trackForActions: Track? = null,
    val trackForAddToPlaylist: Track? = null,
    val snackbarMessage: String? = null,
)

class SonoraViewModel(
    private val repository: MusicRepository,
    private val playbackController: PlaybackController,
) : ViewModel() {

    private val flags = MutableStateFlow(LocalUiFlags())
    private val onlineState = MutableStateFlow(OnlineUiState())
    private var searchJob: Job? = null

    val uiState: StateFlow<SonoraUiState> = combine(
        repository.tracksFlow,
        repository.playlistsFlow,
        repository.settingsFlow,
        playbackController.state,
        combine(flags, onlineState) { f, o -> f to o },
    ) { tracks, playlists, settings, playback, (f, o) ->
        val byId = tracks.associateBy { it.id }
        val syncedTrending = o.trending.map { byId[it.id] ?: it }
        val syncedSearch = o.searchResults.map { byId[it.id] ?: it }
        SonoraUiState(
            tracks = tracks,
            onlineTrendingTracks = syncedTrending,
            onlineSearchResults = syncedSearch,
            isLoadingTrending = o.isLoadingTrending,
            isSearchingOnline = o.isSearching,
            onlineError = o.error,
            isLoadingLyrics = o.isLoadingLyrics,
            playlists = playlists,
            settings = settings,
            playback = playback,
            selectedMood = f.selectedMood,
            searchQuery = f.searchQuery,
            libraryFilter = f.libraryFilter,
            sortOrder = f.sortOrder,
            activePlaylistId = f.activePlaylistId,
            isLikedCollectionOpen = f.isLikedCollectionOpen,
            isDownloadedCollectionOpen = f.isDownloadedCollectionOpen,
            isPlayerExpanded = f.isPlayerExpanded,
            showLyricsInPlayer = f.showLyricsInPlayer,
            showQueueSheet = f.showQueueSheet,
            showEqSheet = f.showEqSheet,
            showSleepTimerSheet = f.showSleepTimerSheet,
            showCreatePlaylistDialog = f.showCreatePlaylistDialog,
            editingPlaylist = f.editingPlaylist,
            trackForActions = f.trackForActions,
            trackForAddToPlaylist = f.trackForAddToPlaylist,
            snackbarMessage = f.snackbarMessage,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = SonoraUiState()
    )

    init {
        viewModelScope.launch {
            repository.ensureSeeded()
            refreshOnlineTrending("Tümü")
        }
        viewModelScope.launch {
            repository.tracksFlow.collect { tracks ->
                playbackController.syncTrackMetadata(tracks)
            }
        }
    }

    // ---- Online Audius & LRCLIB ----

    fun refreshOnlineTrending(mood: String = flags.value.selectedMood) {
        if (uiState.value.settings.offlineMode) return
        viewModelScope.launch {
            onlineState.update { it.copy(isLoadingTrending = true, error = null) }
            repository.fetchTrendingOnline(mood)
                .onSuccess { list ->
                    onlineState.update {
                        it.copy(
                            trending = list,
                            isLoadingTrending = false,
                            error = if (list.isEmpty()) "Çevrimiçi trend bulunamadı." else null
                        )
                    }
                }
                .onFailure {
                    onlineState.update {
                        it.copy(
                            isLoadingTrending = false,
                            error = "Audius kataloğuna ulaşılamadı. Bağlantınızı kontrol edin."
                        )
                    }
                }
        }
    }

    private fun triggerOnlineSearch(query: String) {
        searchJob?.cancel()
        val trimmed = query.trim()
        if (trimmed.length < 2 || uiState.value.settings.offlineMode) {
            onlineState.update { it.copy(searchResults = emptyList(), isSearching = false) }
            return
        }
        searchJob = viewModelScope.launch {
            delay(380L)
            onlineState.update { it.copy(isSearching = true) }
            repository.searchOnline(trimmed)
                .onSuccess { results ->
                    onlineState.update { it.copy(searchResults = results, isSearching = false) }
                }
                .onFailure {
                    onlineState.update { it.copy(isSearching = false) }
                }
        }
    }

    private fun ensureLyricsLoaded(track: Track) {
        if (track.lyrics.isNotEmpty() || uiState.value.settings.offlineMode) return
        viewModelScope.launch {
            onlineState.update { it.copy(isLoadingLyrics = true) }
            repository.fetchAndCacheLyrics(track)
            onlineState.update { it.copy(isLoadingLyrics = false) }
        }
    }

    // ---- Playback actions ----

    fun playTrack(track: Track, queue: List<Track>? = null) {
        val currentQueue = queue ?: uiState.value.visibleTracks.ifEmpty { listOf(track) }
        playbackController.playTrack(track, currentQueue)
        if (flags.value.showLyricsInPlayer) {
            ensureLyricsLoaded(track)
        }
    }

    fun playCollection(tracks: List<Track>, shuffle: Boolean = false) {
        if (tracks.isEmpty()) {
            showMessage("Çalınacak parça bulunamadı.")
            return
        }
        playbackController.playPlaylist(tracks, shuffle)
    }

    fun togglePlayPause() = playbackController.togglePlayPause()
    fun seekTo(ms: Long) = playbackController.seekTo(ms)
    fun skipNext() {
        playbackController.skipNext()
        if (flags.value.showLyricsInPlayer) {
            playbackController.state.value.currentTrack?.let(::ensureLyricsLoaded)
        }
    }
    fun skipPrevious() {
        playbackController.skipPrevious()
        if (flags.value.showLyricsInPlayer) {
            playbackController.state.value.currentTrack?.let(::ensureLyricsLoaded)
        }
    }
    fun toggleShuffle() = playbackController.toggleShuffle()
    fun cycleRepeatMode() = playbackController.cycleRepeatMode()
    fun setPlaybackSpeed(speed: Float) = playbackController.setPlaybackSpeed(speed)

    fun setSleepTimer(option: SleepTimerOption) {
        playbackController.setSleepTimer(option)
        flags.update { it.copy(showSleepTimerSheet = false) }
        val msg = when (option) {
            SleepTimerOption.OFF -> "Uyku zamanlayıcı kapatıldı."
            SleepTimerOption.END_OF_TRACK -> "Parça sonunda oynatma duracak."
            else -> "Uyku zamanlayıcı ${option.label} olarak ayarlandı."
        }
        showMessage(msg)
    }

    fun addToQueue(track: Track, playNext: Boolean = false) {
        playbackController.addToQueue(track, playNext)
        showMessage(if (playNext) "“${track.title}” sıradaki olarak eklendi." else "“${track.title}” sıraya eklendi.")
    }

    fun moveQueueItem(from: Int, to: Int) = playbackController.moveQueueItem(from, to)
    fun removeFromQueue(index: Int) = playbackController.removeFromQueue(index)
    fun clearUpcomingQueue() {
        playbackController.clearUpcomingQueue()
        showMessage("Yaklaşan sıra temizlendi.")
    }

    // ---- Track mutations ----

    fun toggleLike(track: Track) {
        viewModelScope.launch {
            val newLiked = !track.isLiked
            repository.setLiked(track, newLiked)
            showMessage(if (newLiked) "Beğenilen Şarkılar'a eklendi." else "Beğenilenlerden çıkarıldı.")
        }
    }

    fun toggleDownload(track: Track) {
        if (track.isDownloaded) {
            viewModelScope.launch {
                repository.removeTrackDownload(track)
                showMessage("Çevrimdışı indirme kaldırıldı.")
            }
        } else {
            playbackController.simulateDownload(track)
            showMessage(
                if (track.isOnlineTrack) "“${track.title}” cihaza indiriliyor…"
                else "“${track.title}” çevrimdışı indiriliyor…"
            )
        }
    }

    fun togglePlaylistDownload(playlist: Playlist) {
        val next = !playlist.isDownloaded
        viewModelScope.launch {
            repository.setPlaylistDownloaded(playlist.id, playlist.trackIds, next)
            showMessage(
                if (next) "“${playlist.name}” çevrimdışı için indirildi."
                else "“${playlist.name}” çevrimdışı kopyası kaldırıldı."
            )
        }
    }

    fun deleteLocalTrack(track: Track) {
        viewModelScope.launch {
            repository.deleteLocalTrack(track.id)
            showMessage("“${track.title}” kitaplıktan kaldırıldı.")
        }
    }

    fun importLocalAudio(uris: List<Uri>) {
        if (uris.isEmpty()) return
        viewModelScope.launch {
            val imported = repository.importLocalAudioUris(uris)
            if (imported.isNotEmpty()) {
                showMessage("${imported.size} yerel ses dosyası kitaplığa eklendi.")
            } else {
                showMessage("Seçilen dosya okunamadı.")
            }
        }
    }

    // ---- Playlist CRUD ----

    fun createPlaylist(name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.createPlaylist(name, description)
            flags.update { it.copy(showCreatePlaylistDialog = false) }
            showMessage("“$name” çalma listesi oluşturuldu.")
        }
    }

    fun updatePlaylist(playlist: Playlist, name: String, description: String) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repository.renamePlaylist(playlist.id, name, description)
            flags.update { it.copy(editingPlaylist = null) }
            showMessage("Çalma listesi güncellendi.")
        }
    }

    fun deletePlaylist(playlist: Playlist) {
        viewModelScope.launch {
            repository.deletePlaylist(playlist.id)
            flags.update { it.copy(activePlaylistId = null, editingPlaylist = null) }
            showMessage("“${playlist.name}” silindi.")
        }
    }

    fun addTrackToPlaylist(playlistId: String, track: Track) {
        viewModelScope.launch {
            repository.addTrackToPlaylist(playlistId, track)
            val name = uiState.value.playlists.firstOrNull { it.id == playlistId }?.name ?: "Liste"
            flags.update { it.copy(trackForAddToPlaylist = null) }
            showMessage("“${track.title}” → $name eklendi.")
        }
    }

    fun removeTrackFromPlaylist(playlistId: String, track: Track) {
        viewModelScope.launch {
            repository.removeTrackFromPlaylist(playlistId, track.id)
            showMessage("“${track.title}” listeden çıkarıldı.")
        }
    }

    // ---- Settings & Audio DSP ----

    fun setAudioQuality(q: AudioQuality) {
        viewModelScope.launch { repository.setAudioQuality(q) }
    }

    fun setEqualizerPreset(preset: EqualizerPreset) {
        viewModelScope.launch { repository.setEqualizerPreset(preset) }
    }

    fun setEqualizerBand(index: Int, db: Float) {
        viewModelScope.launch { repository.setEqualizerBand(index, db) }
    }

    fun setBassBoost(level: Float) {
        viewModelScope.launch { repository.setBassBoost(level) }
    }

    fun setSpatialWarmth(level: Float) {
        viewModelScope.launch { repository.setSpatialWarmth(level) }
    }

    fun setCrossfadeSeconds(seconds: Int) {
        viewModelScope.launch { repository.setCrossfadeSeconds(seconds) }
    }

    fun setGaplessEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.setGaplessEnabled(enabled) }
    }

    fun setOfflineMode(enabled: Boolean) {
        viewModelScope.launch {
            repository.setOfflineMode(enabled)
            showMessage(if (enabled) "Çevrimdışı mod açıldı." else "Çevrimiçi katalog açıldı.")
            if (!enabled) refreshOnlineTrending()
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch { repository.setThemeMode(mode) }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repository.clearHistory()
            showMessage("Dinleme geçmişi temizlendi.")
        }
    }

    // ---- UI State selectors ----

    fun selectMood(mood: String) {
        flags.update { it.copy(selectedMood = mood) }
        refreshOnlineTrending(mood)
    }

    fun setSearchQuery(q: String) {
        flags.update { it.copy(searchQuery = q) }
        triggerOnlineSearch(q)
    }

    fun saveRecentSearch(q: String) {
        viewModelScope.launch { repository.addRecentSearch(q) }
    }

    fun clearRecentSearches() {
        viewModelScope.launch { repository.clearRecentSearches() }
    }

    fun setLibraryFilter(filter: LibraryFilter) = flags.update { it.copy(libraryFilter = filter) }
    fun setSortOrder(order: SortOrder) = flags.update { it.copy(sortOrder = order) }

    fun openPlaylist(playlistId: String) = flags.update {
        it.copy(
            activePlaylistId = playlistId,
            isLikedCollectionOpen = false,
            isDownloadedCollectionOpen = false,
        )
    }

    fun openLikedCollection() = flags.update {
        it.copy(
            activePlaylistId = null,
            isLikedCollectionOpen = true,
            isDownloadedCollectionOpen = false,
        )
    }

    fun openDownloadedCollection() = flags.update {
        it.copy(
            activePlaylistId = null,
            isLikedCollectionOpen = false,
            isDownloadedCollectionOpen = true,
        )
    }

    fun closeDetail() = flags.update {
        it.copy(
            activePlaylistId = null,
            isLikedCollectionOpen = false,
            isDownloadedCollectionOpen = false,
        )
    }

    fun setPlayerExpanded(expanded: Boolean) = flags.update {
        it.copy(isPlayerExpanded = expanded)
    }

    fun toggleLyricsInPlayer() {
        val next = !flags.value.showLyricsInPlayer
        flags.update { it.copy(showLyricsInPlayer = next) }
        if (next) {
            playbackController.state.value.currentTrack?.let(::ensureLyricsLoaded)
        }
    }

    fun setShowQueueSheet(show: Boolean) = flags.update { it.copy(showQueueSheet = show) }
    fun setShowEqSheet(show: Boolean) = flags.update { it.copy(showEqSheet = show) }
    fun setShowSleepTimerSheet(show: Boolean) = flags.update { it.copy(showSleepTimerSheet = show) }
    fun setShowCreatePlaylistDialog(show: Boolean) = flags.update { it.copy(showCreatePlaylistDialog = show) }
    fun setEditingPlaylist(playlist: Playlist?) = flags.update { it.copy(editingPlaylist = playlist) }
    fun setTrackForActions(track: Track?) = flags.update { it.copy(trackForActions = track) }
    fun setTrackForAddToPlaylist(track: Track?) = flags.update { it.copy(trackForAddToPlaylist = track) }

    fun showMessage(msg: String) = flags.update { it.copy(snackbarMessage = msg) }
    fun clearMessage() = flags.update { it.copy(snackbarMessage = null) }
    fun dismissPlaybackError() = playbackController.dismissError()

    class Factory(
        private val repository: MusicRepository,
        private val playbackController: PlaybackController,
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return SonoraViewModel(repository, playbackController) as T
        }
    }
}
