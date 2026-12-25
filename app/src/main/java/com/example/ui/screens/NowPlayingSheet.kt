package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Lyrics
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.RepeatOne
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.AudioQuality
import com.example.data.model.PlaybackState
import com.example.data.model.RepeatMode
import com.example.data.model.Track
import com.example.ui.components.LiveVisualizer
import com.example.ui.components.TrackArtwork
import com.example.ui.components.formatDuration

@Composable
fun NowPlayingSheet(
    playback: PlaybackState,
    audioQuality: AudioQuality,
    showLyrics: Boolean,
    isLoadingLyrics: Boolean = false,
    onCollapse: () -> Unit,
    onToggleLyrics: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekTo: (Long) -> Unit,
    onPrev: () -> Unit,
    onNext: () -> Unit,
    onToggleShuffle: () -> Unit,
    onCycleRepeat: () -> Unit,
    onToggleLike: (Track) -> Unit,
    onToggleDownload: (Track) -> Unit,
    onOpenQueue: () -> Unit,
    onOpenEq: () -> Unit,
    onOpenSleepTimer: () -> Unit,
    onSetSpeed: (Float) -> Unit,
    onShare: (Track) -> Unit,
    onMoreTrack: (Track) -> Unit,
) {
    BackHandler(onBack = onCollapse)
    val track = playback.currentTrack ?: return

    var isSeeking by remember { mutableStateOf(false) }
    var seekFraction by remember { mutableFloatStateOf(0f) }
    var showSpeedMenu by remember { mutableStateOf(false) }

    val progressFraction = if (isSeeking) seekFraction
    else if (playback.durationMs > 0L) (playback.positionMs.toFloat() / playback.durationMs.toFloat()).coerceIn(0f, 1f)
    else 0f

    val artScale by animateFloatAsState(
        targetValue = if (playback.isPlaying) 1.0f else 0.90f,
        animationSpec = spring(dampingRatio = 0.65f, stiffness = 260f),
        label = "artworkScale"
    )

    val activeLyricIndex = remember(track.id, playback.positionMs) {
        if (track.lyrics.isEmpty()) -1
        else track.lyrics.indexOfLast { it.timeMs <= playback.positionMs }.coerceAtLeast(0)
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color(0xFF070B0D)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        colors = listOf(
                            Color(track.accentStart),
                            Color(track.accentEnd).copy(alpha = 0.95f),
                            Color(0xFF080B0D)
                        )
                    )
                )
                .statusBarsPadding()
                .navigationBarsPadding()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Top Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onCollapse, modifier = Modifier.testTag("player_collapse_button")) {
                        Icon(
                            Icons.Rounded.KeyboardArrowDown,
                            contentDescription = stringResource(R.string.action_close_player),
                            tint = Color.White,
                            modifier = Modifier.size(30.dp)
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = "ŞİMDİ ÇALIYOR",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White.copy(alpha = 0.72f)
                        )
                        Text(
                            text = "${audioQuality.label} • ${audioQuality.bitrateTag}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    IconButton(onClick = { onMoreTrack(track) }) {
                        Icon(Icons.Rounded.MoreVert, contentDescription = "Seçenekler", tint = Color.White)
                    }
                }

                // Switcher chip: Artwork vs Lyrics
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.padding(vertical = 4.dp)
                ) {
                    FilterChip(
                        selected = !showLyrics,
                        onClick = { if (showLyrics) onToggleLyrics() },
                        label = { Text("Kapak & Dalga") },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = Color.White.copy(alpha = 0.2f),
                            selectedLabelColor = Color.White,
                            labelColor = Color.White.copy(alpha = 0.65f)
                        ),
                        border = null
                    )
                    FilterChip(
                        selected = showLyrics,
                        onClick = { if (!showLyrics) onToggleLyrics() },
                        label = { Text("Şarkı Sözleri") },
                        leadingIcon = { Icon(Icons.Rounded.Lyrics, contentDescription = null, modifier = Modifier.size(16.dp)) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.25f),
                            selectedLabelColor = MaterialTheme.colorScheme.primary,
                            selectedLeadingIconColor = MaterialTheme.colorScheme.primary,
                            labelColor = Color.White.copy(alpha = 0.65f),
                            iconColor = Color.White.copy(alpha = 0.65f)
                        ),
                        border = null,
                        modifier = Modifier.testTag("player_lyrics_toggle")
                    )
                }

                // Center Dynamic Content (Artwork + Visualizer OR Synced Lyrics)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    AnimatedContent(targetState = showLyrics, label = "playerContent") { lyricsMode ->
                        if (!lyricsMode) {
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center,
                                modifier = Modifier.fillMaxSize()
                            ) {
                                TrackArtwork(
                                    coverKey = track.coverKey,
                                    accentStart = track.accentStart,
                                    accentEnd = track.accentEnd,
                                    embeddedArtPath = track.embeddedArtPath,
                                    artworkUrl = track.artworkUrl,
                                    contentDescription = track.title,
                                    cornerRadius = 26.dp,
                                    iconSize = 72.dp,
                                    modifier = Modifier
                                        .fillMaxWidth(0.86f)
                                        .aspectRatio(1f)
                                        .scale(artScale)
                                )
                                Spacer(modifier = Modifier.height(18.dp))
                                LiveVisualizer(
                                    levels = playback.visualizerLevels,
                                    isPlaying = playback.isPlaying,
                                    modifier = Modifier
                                        .fillMaxWidth(0.86f)
                                        .height(34.dp)
                                )
                            }
                        } else {
                            SyncedLyricsView(
                                track = track,
                                activeIndex = activeLyricIndex,
                                isLoading = isLoadingLyrics,
                                onSeekTo = onSeekTo
                            )
                        }
                    }
                }

                // Track Metadata + Like + Download
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = track.title,
                            style = MaterialTheme.typography.headlineLarge,
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${track.artist} • ${track.album}",
                            style = MaterialTheme.typography.bodyMedium,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { onToggleDownload(track) }) {
                        Icon(
                            imageVector = if (track.isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.DownloadForOffline,
                            contentDescription = stringResource(R.string.action_download),
                            tint = if (track.isDownloaded) MaterialTheme.colorScheme.primary else Color.White
                        )
                    }
                    IconButton(
                        onClick = { onToggleLike(track) },
                        modifier = Modifier.testTag("player_like_button")
                    ) {
                        Icon(
                            imageVector = if (track.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.action_like),
                            tint = if (track.isLiked) MaterialTheme.colorScheme.primary else Color.White,
                            modifier = Modifier.size(28.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(6.dp))

                // Interactive Seekbar
                Slider(
                    value = progressFraction,
                    onValueChange = {
                        isSeeking = true
                        seekFraction = it
                    },
                    onValueChangeFinished = {
                        isSeeking = false
                        onSeekTo((seekFraction * playback.durationMs).toLong())
                    },
                    colors = SliderDefaults.colors(
                        thumbColor = Color.White,
                        activeTrackColor = MaterialTheme.colorScheme.primary,
                        inactiveTrackColor = Color.White.copy(alpha = 0.22f)
                    ),
                    modifier = Modifier.fillMaxWidth().testTag("player_seek_slider")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    val elapsedMs = (progressFraction * playback.durationMs).toLong()
                    Text(
                        text = formatDuration(elapsedMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                    Text(
                        text = formatDuration(playback.durationMs),
                        style = MaterialTheme.typography.labelMedium,
                        color = Color.White.copy(alpha = 0.78f)
                    )
                }

                Spacer(modifier = Modifier.height(8.dp))

                // Main Transport Controls
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onToggleShuffle,
                        modifier = Modifier.testTag("player_shuffle_button")
                    ) {
                        Icon(
                            Icons.Rounded.Shuffle,
                            contentDescription = stringResource(R.string.action_shuffle),
                            tint = if (playback.isShuffle) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(24.dp)
                        )
                    }

                    IconButton(
                        onClick = onPrev,
                        modifier = Modifier.size(56.dp).testTag("player_prev_button")
                    ) {
                        Icon(
                            Icons.Rounded.SkipPrevious,
                            contentDescription = stringResource(R.string.action_previous),
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primary,
                        onClick = onTogglePlay,
                        modifier = Modifier.size(74.dp).testTag("player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (playback.isPlaying) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                                contentDescription = stringResource(if (playback.isPlaying) R.string.action_pause else R.string.action_play),
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(40.dp)
                            )
                        }
                    }

                    IconButton(
                        onClick = onNext,
                        modifier = Modifier.size(56.dp).testTag("player_next_button")
                    ) {
                        Icon(
                            Icons.Rounded.SkipNext,
                            contentDescription = stringResource(R.string.action_next),
                            tint = Color.White,
                            modifier = Modifier.size(38.dp)
                        )
                    }

                    IconButton(
                        onClick = onCycleRepeat,
                        modifier = Modifier.testTag("player_repeat_button")
                    ) {
                        Icon(
                            imageVector = if (playback.repeatMode == RepeatMode.ONE) Icons.Rounded.RepeatOne else Icons.Rounded.Repeat,
                            contentDescription = stringResource(R.string.action_repeat),
                            tint = if (playback.repeatMode != RepeatMode.OFF) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.75f),
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(10.dp))

                // Utility Action Row
                Row(
                    modifier = Modifier.fillMaxWidth().padding(bottom = 10.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onOpenEq, modifier = Modifier.testTag("player_eq_button")) {
                        Icon(Icons.Rounded.GraphicEq, contentDescription = stringResource(R.string.action_equalizer), tint = Color.White.copy(alpha = 0.85f))
                    }

                    Box {
                        IconButton(onClick = onOpenSleepTimer, modifier = Modifier.testTag("player_sleep_button")) {
                            Icon(
                                Icons.Rounded.Bedtime,
                                contentDescription = stringResource(R.string.action_sleep_timer),
                                tint = if (playback.sleepTimerRemainingSec > 0 || playback.sleepAtEndOfTrack)
                                    MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.85f)
                            )
                        }
                    }

                    Box {
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = Color.White.copy(alpha = 0.12f),
                            onClick = { showSpeedMenu = true },
                            modifier = Modifier.height(48.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Icon(Icons.Rounded.Speed, contentDescription = "Oynatma hızı", tint = Color.White, modifier = Modifier.size(16.dp))
                                Text(
                                    text = "${playback.playbackSpeed}x",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = Color.White
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showSpeedMenu,
                            onDismissRequest = { showSpeedMenu = false }
                        ) {
                            listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { spd ->
                                DropdownMenuItem(
                                    text = { Text("${spd}x") },
                                    onClick = {
                                        onSetSpeed(spd)
                                        showSpeedMenu = false
                                    }
                                )
                            }
                        }
                    }

                    IconButton(onClick = { onShare(track) }) {
                        Icon(Icons.Rounded.Share, contentDescription = stringResource(R.string.action_share), tint = Color.White.copy(alpha = 0.85f))
                    }

                    IconButton(onClick = onOpenQueue, modifier = Modifier.testTag("player_queue_button")) {
                        Icon(Icons.AutoMirrored.Rounded.QueueMusic, contentDescription = stringResource(R.string.action_queue), tint = Color.White.copy(alpha = 0.85f))
                    }
                }
            }
        }
    }
}

@Composable
private fun SyncedLyricsView(
    track: Track,
    activeIndex: Int,
    isLoading: Boolean = false,
    onSeekTo: (Long) -> Unit,
) {
    if (track.lyrics.isEmpty() && isLoading) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    "Senkronize sözler aranıyor (LRCLIB)…",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.78f)
                )
            }
        }
        return
    }

    if (track.lyrics.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Icon(
                    Icons.Rounded.Lyrics,
                    contentDescription = null,
                    tint = Color.White.copy(alpha = 0.5f),
                    modifier = Modifier.size(48.dp)
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    "Bu parça için senkronize şarkı sözü bulunmuyor.",
                    style = MaterialTheme.typography.bodyLarge,
                    color = Color.White.copy(alpha = 0.72f),
                    textAlign = TextAlign.Center
                )
            }
        }
        return
    }

    val listState = rememberLazyListState()
    LaunchedEffect(activeIndex) {
        if (activeIndex >= 0) {
            runCatching { listState.animateScrollToItem((activeIndex - 2).coerceAtLeast(0)) }
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .clip(RoundedCornerShape(22.dp))
            .background(Color.Black.copy(alpha = 0.25f))
            .padding(horizontal = 20.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
        item { Spacer(modifier = Modifier.height(20.dp)) }
        itemsIndexed(track.lyrics) { index, line ->
            val isActive = index == activeIndex
            val isPast = index < activeIndex
            Text(
                text = line.text,
                style = if (isActive) MaterialTheme.typography.headlineMedium else MaterialTheme.typography.titleLarge,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                color = when {
                    isActive -> MaterialTheme.colorScheme.primary
                    isPast -> Color.White.copy(alpha = 0.50f)
                    else -> Color.White.copy(alpha = 0.72f)
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .clickable { onSeekTo(line.timeMs) }
                    .padding(vertical = 4.dp)
            )
        }
        item { Spacer(modifier = Modifier.height(28.dp)) }
    }
}
