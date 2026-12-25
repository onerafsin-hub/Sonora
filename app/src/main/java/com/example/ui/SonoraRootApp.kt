package com.example.ui

import android.Manifest
import android.content.Intent
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.LibraryMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.R
import com.example.data.model.Track
import com.example.ui.components.AddToPlaylistSheet
import com.example.ui.components.CreateOrEditPlaylistDialog
import com.example.ui.components.EqualizerBottomSheet
import com.example.ui.components.MiniPlayer
import com.example.ui.components.QueueBottomSheet
import com.example.ui.components.SleepTimerSheet
import com.example.ui.components.TrackActionsBottomSheet
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LibraryScreen
import com.example.ui.screens.NowPlayingSheet
import com.example.ui.screens.PlaylistDetailScreen
import com.example.ui.screens.SearchScreen
import com.example.ui.screens.SettingsScreen

enum class SonoraTab(
    val route: String,
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
) {
    HOME("home", R.string.nav_home, Icons.Filled.Home, Icons.Outlined.Home),
    SEARCH("search", R.string.nav_search, Icons.Filled.Search, Icons.Outlined.Search),
    LIBRARY("library", R.string.nav_library, Icons.Filled.LibraryMusic, Icons.Outlined.LibraryMusic),
    SETTINGS("settings", R.string.nav_settings, Icons.Filled.Settings, Icons.Outlined.Settings),
}

@Composable
fun SonoraRootApp(
    viewModel: SonoraViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    var currentTab by rememberSaveable { mutableStateOf(SonoraTab.HOME) }
    var askedNotificationPermission by rememberSaveable { mutableStateOf(false) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
        onResult = { /* Graceful: playback works in-app regardless of notification permission */ }
    )

    val audioPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments(),
        onResult = { uris ->
            if (uris.isNotEmpty()) viewModel.importLocalAudio(uris)
        }
    )

    fun maybeRequestNotifications() {
        if (!askedNotificationPermission && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            askedNotificationPermission = true
            runCatching {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    fun shareTrack(track: Track) {
        val shareText = "Şimdi dinliyorum: ${track.title} — ${track.artist} (Sonora)"
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, shareText)
        }
        runCatching {
            context.startActivity(Intent.createChooser(intent, "Parçayı paylaş"))
        }
    }

    LaunchedEffect(state.snackbarMessage) {
        state.snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearMessage()
        }
    }

    LaunchedEffect(state.playback.errorMessage) {
        state.playback.errorMessage?.let { err ->
            snackbarHostState.showSnackbar(err)
            viewModel.dismissPlaybackError()
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        val isWideScreen = maxWidth >= 600.dp

        Row(modifier = Modifier.fillMaxSize()) {
            // Adaptive NavigationRail for tablets / landscape foldables
            if (isWideScreen) {
                NavigationRail(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLowest,
                    modifier = Modifier.statusBarsPadding().windowInsetsPadding(WindowInsets.navigationBars)
                ) {
                    SonoraTab.entries.forEach { tab ->
                        val selected = currentTab == tab && !state.isDetailOpen
                        NavigationRailItem(
                            selected = selected,
                            onClick = {
                                viewModel.closeDetail()
                                currentTab = tab
                            },
                            icon = {
                                Icon(
                                    imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                    contentDescription = stringResource(tab.labelRes)
                                )
                            },
                            label = { Text(stringResource(tab.labelRes)) },
                            modifier = Modifier.testTag("nav_tab_${tab.route}")
                        )
                    }
                }
            }

            // Main content area
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                when {
                    state.isLikedCollectionOpen -> {
                        PlaylistDetailScreen(
                            title = "Beğenilen Şarkılar",
                            description = "Kalp bıraktığın tüm parçalar tek bir yerde.",
                            coverKey = "grad_emerald",
                            accentStart = 0xFF0E6B52,
                            accentEnd = 0xFF0A1416,
                            tracks = state.likedTracks,
                            isDownloaded = false,
                            currentTrackId = state.playback.currentTrack?.id,
                            isPlaying = state.playback.isPlaying,
                            downloadingIds = state.playback.isDownloadingIds,
                            onBack = viewModel::closeDetail,
                            onPlayAll = {
                                maybeRequestNotifications()
                                viewModel.playCollection(state.likedTracks, false)
                            },
                            onShuffleAll = {
                                maybeRequestNotifications()
                                viewModel.playCollection(state.likedTracks, true)
                            },
                            onPlayTrack = { track ->
                                maybeRequestNotifications()
                                viewModel.playTrack(track, state.likedTracks)
                            },
                            onToggleLike = viewModel::toggleLike,
                            onMoreTrack = { viewModel.setTrackForActions(it) }
                        )
                    }

                    state.isDownloadedCollectionOpen -> {
                        PlaylistDetailScreen(
                            title = "Çevrimdışı İndirilenler",
                            description = "İnternetsiz dinlemeye hazır şarkılar ve yerel dosyalar.",
                            coverKey = "grad_ocean",
                            accentStart = 0xFF0E4B5C,
                            accentEnd = 0xFF091217,
                            tracks = state.downloadedTracks,
                            isDownloaded = true,
                            currentTrackId = state.playback.currentTrack?.id,
                            isPlaying = state.playback.isPlaying,
                            downloadingIds = state.playback.isDownloadingIds,
                            onBack = viewModel::closeDetail,
                            onPlayAll = {
                                maybeRequestNotifications()
                                viewModel.playCollection(state.downloadedTracks, false)
                            },
                            onShuffleAll = {
                                maybeRequestNotifications()
                                viewModel.playCollection(state.downloadedTracks, true)
                            },
                            onPlayTrack = { track ->
                                maybeRequestNotifications()
                                viewModel.playTrack(track, state.downloadedTracks)
                            },
                            onToggleLike = viewModel::toggleLike,
                            onMoreTrack = { viewModel.setTrackForActions(it) }
                        )
                    }

                    state.activePlaylist != null -> {
                        val pl = state.activePlaylist!!
                        val trackMap = remember(state.tracks) { state.tracks.associateBy { it.id } }
                        val plTracks = remember(pl.trackIds, trackMap) {
                            pl.trackIds.mapNotNull { trackMap[it] }
                        }
                        PlaylistDetailScreen(
                            title = pl.name,
                            description = pl.description,
                            coverKey = pl.coverKey,
                            accentStart = pl.accentStart,
                            accentEnd = pl.accentEnd,
                            tracks = plTracks,
                            isDownloaded = pl.isDownloaded,
                            playlist = pl,
                            currentTrackId = state.playback.currentTrack?.id,
                            isPlaying = state.playback.isPlaying,
                            downloadingIds = state.playback.isDownloadingIds,
                            onBack = viewModel::closeDetail,
                            onPlayAll = {
                                maybeRequestNotifications()
                                viewModel.playCollection(plTracks, false)
                            },
                            onShuffleAll = {
                                maybeRequestNotifications()
                                viewModel.playCollection(plTracks, true)
                            },
                            onPlayTrack = { track ->
                                maybeRequestNotifications()
                                viewModel.playTrack(track, plTracks)
                            },
                            onToggleLike = viewModel::toggleLike,
                            onMoreTrack = { viewModel.setTrackForActions(it) },
                            onToggleDownloadPlaylist = { viewModel.togglePlaylistDownload(pl) },
                            onEditPlaylist = { viewModel.setEditingPlaylist(pl) },
                            onDeletePlaylist = { viewModel.deletePlaylist(pl) }
                        )
                    }

                    else -> {
                        when (currentTab) {
                            SonoraTab.HOME -> HomeScreen(
                                state = state,
                                onSelectMood = viewModel::selectMood,
                                onRefreshOnline = { viewModel.refreshOnlineTrending() },
                                onPlayTrack = { track, queue ->
                                    maybeRequestNotifications()
                                    viewModel.playTrack(track, queue)
                                },
                                onPlayCollection = { tracks, shuffle ->
                                    maybeRequestNotifications()
                                    viewModel.playCollection(tracks, shuffle)
                                },
                                onOpenPlaylist = viewModel::openPlaylist,
                                onOpenLiked = viewModel::openLikedCollection,
                                onToggleLike = viewModel::toggleLike,
                                onMoreTrack = { viewModel.setTrackForActions(it) },
                                onOpenEq = { viewModel.setShowEqSheet(true) }
                            )

                            SonoraTab.SEARCH -> SearchScreen(
                                state = state,
                                onQueryChange = viewModel::setSearchQuery,
                                onSubmitQuery = viewModel::saveRecentSearch,
                                onClearRecentSearches = viewModel::clearRecentSearches,
                                onPlayTrack = { track, queue ->
                                    maybeRequestNotifications()
                                    viewModel.playTrack(track, queue)
                                },
                                onOpenPlaylist = viewModel::openPlaylist,
                                onToggleLike = viewModel::toggleLike,
                                onMoreTrack = { viewModel.setTrackForActions(it) }
                            )

                            SonoraTab.LIBRARY -> LibraryScreen(
                                state = state,
                                onSelectFilter = viewModel::setLibraryFilter,
                                onSelectSort = viewModel::setSortOrder,
                                onCreatePlaylist = { viewModel.setShowCreatePlaylistDialog(true) },
                                onImportAudio = { audioPickerLauncher.launch(arrayOf("audio/*")) },
                                onOpenPlaylist = viewModel::openPlaylist,
                                onOpenLiked = viewModel::openLikedCollection,
                                onOpenDownloaded = viewModel::openDownloadedCollection,
                                onPlayTrack = { track, queue ->
                                    maybeRequestNotifications()
                                    viewModel.playTrack(track, queue)
                                },
                                onToggleLike = viewModel::toggleLike,
                                onMoreTrack = { viewModel.setTrackForActions(it) }
                            )

                            SonoraTab.SETTINGS -> SettingsScreen(
                                state = state,
                                onSelectQuality = viewModel::setAudioQuality,
                                onOpenEq = { viewModel.setShowEqSheet(true) },
                                onCrossfadeChange = viewModel::setCrossfadeSeconds,
                                onGaplessChange = viewModel::setGaplessEnabled,
                                onOfflineModeChange = viewModel::setOfflineMode,
                                onThemeModeChange = viewModel::setThemeMode,
                                onClearHistory = viewModel::clearHistory
                            )
                        }
                    }
                }

                // Bottom docked stack: Snackbar + MiniPlayer + NavigationBar
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                ) {
                    SnackbarHost(
                        hostState = snackbarHostState,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                    )

                    MiniPlayer(
                        playback = state.playback,
                        onOpenPlayer = { viewModel.setPlayerExpanded(true) },
                        onTogglePlay = {
                            maybeRequestNotifications()
                            viewModel.togglePlayPause()
                        },
                        onNext = viewModel::skipNext,
                        onToggleLike = viewModel::toggleLike,
                        modifier = if (isWideScreen) Modifier.windowInsetsPadding(WindowInsets.navigationBars) else Modifier
                    )

                    if (!isWideScreen) {
                        NavigationBar(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.96f),
                            windowInsets = WindowInsets.navigationBars
                        ) {
                            SonoraTab.entries.forEach { tab ->
                                val selected = currentTab == tab && !state.isDetailOpen
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        viewModel.closeDetail()
                                        currentTab = tab
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                            contentDescription = stringResource(tab.labelRes)
                                        )
                                    },
                                    label = { Text(stringResource(tab.labelRes)) },
                                    colors = NavigationBarItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f)
                                    ),
                                    modifier = Modifier.testTag("nav_tab_${tab.route}")
                                )
                            }
                        }
                    }
                }
            }
        }

        // Full-Screen Immersive Now Playing Sheet
        AnimatedVisibility(
            visible = state.isPlayerExpanded && state.playback.currentTrack != null,
            enter = slideInVertically(initialOffsetY = { it }) + fadeIn(),
            exit = slideOutVertically(targetOffsetY = { it }) + fadeOut(),
        ) {
            NowPlayingSheet(
                playback = state.playback,
                audioQuality = state.settings.audioQuality,
                showLyrics = state.showLyricsInPlayer,
                isLoadingLyrics = state.isLoadingLyrics,
                onCollapse = { viewModel.setPlayerExpanded(false) },
                onToggleLyrics = viewModel::toggleLyricsInPlayer,
                onTogglePlay = {
                    maybeRequestNotifications()
                    viewModel.togglePlayPause()
                },
                onSeekTo = viewModel::seekTo,
                onPrev = viewModel::skipPrevious,
                onNext = viewModel::skipNext,
                onToggleShuffle = viewModel::toggleShuffle,
                onCycleRepeat = viewModel::cycleRepeatMode,
                onToggleLike = viewModel::toggleLike,
                onToggleDownload = viewModel::toggleDownload,
                onOpenQueue = { viewModel.setShowQueueSheet(true) },
                onOpenEq = { viewModel.setShowEqSheet(true) },
                onOpenSleepTimer = { viewModel.setShowSleepTimerSheet(true) },
                onSetSpeed = viewModel::setPlaybackSpeed,
                onShare = ::shareTrack,
                onMoreTrack = { viewModel.setTrackForActions(it) }
            )
        }

        // Modals & Bottom Sheets
        state.trackForActions?.let { track ->
            TrackActionsBottomSheet(
                track = track,
                onDismiss = { viewModel.setTrackForActions(null) },
                onPlayNext = { viewModel.addToQueue(track, playNext = true) },
                onAddToQueue = { viewModel.addToQueue(track, playNext = false) },
                onAddToPlaylist = { viewModel.setTrackForAddToPlaylist(track) },
                onToggleLike = { viewModel.toggleLike(track) },
                onToggleDownload = { viewModel.toggleDownload(track) },
                onShare = { shareTrack(track) },
                onDeleteLocal = if (track.isLocalFile) {
                    { viewModel.deleteLocalTrack(track) }
                } else null
            )
        }

        state.trackForAddToPlaylist?.let { track ->
            AddToPlaylistSheet(
                track = track,
                playlists = state.playlists,
                onDismiss = { viewModel.setTrackForAddToPlaylist(null) },
                onSelectPlaylist = { plId -> viewModel.addTrackToPlaylist(plId, track) },
                onCreateNew = { viewModel.setShowCreatePlaylistDialog(true) }
            )
        }

        if (state.showCreatePlaylistDialog) {
            CreateOrEditPlaylistDialog(
                onDismiss = { viewModel.setShowCreatePlaylistDialog(false) },
                onConfirm = { name, desc -> viewModel.createPlaylist(name, desc) }
            )
        }

        state.editingPlaylist?.let { pl ->
            CreateOrEditPlaylistDialog(
                initialName = pl.name,
                initialDescription = pl.description,
                title = "Listeyi Düzenle",
                confirmLabel = "Kaydet",
                onDismiss = { viewModel.setEditingPlaylist(null) },
                onConfirm = { name, desc -> viewModel.updatePlaylist(pl, name, desc) }
            )
        }

        if (state.showEqSheet) {
            EqualizerBottomSheet(
                settings = state.settings,
                onDismiss = { viewModel.setShowEqSheet(false) },
                onSelectPreset = viewModel::setEqualizerPreset,
                onBandChange = viewModel::setEqualizerBand,
                onBassBoostChange = viewModel::setBassBoost,
                onWarmthChange = viewModel::setSpatialWarmth
            )
        }

        if (state.showSleepTimerSheet) {
            SleepTimerSheet(
                remainingSec = state.playback.sleepTimerRemainingSec,
                atEndOfTrack = state.playback.sleepAtEndOfTrack,
                onDismiss = { viewModel.setShowSleepTimerSheet(false) },
                onSelect = viewModel::setSleepTimer
            )
        }

        if (state.showQueueSheet) {
            QueueBottomSheet(
                playback = state.playback,
                onDismiss = { viewModel.setShowQueueSheet(false) },
                onPlayTrack = { track ->
                    maybeRequestNotifications()
                    viewModel.playTrack(track, state.playback.queue)
                },
                onMoveItem = viewModel::moveQueueItem,
                onRemoveItem = viewModel::removeFromQueue,
                onClearUpcoming = viewModel::clearUpcomingQueue
            )
        }
    }
}
