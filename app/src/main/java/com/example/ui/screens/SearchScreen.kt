package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Album
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.SearchOff
import androidx.compose.material3.AssistChip
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Track
import com.example.ui.SonoraUiState
import com.example.ui.components.TrackArtwork
import com.example.ui.components.TrackListItem

private data class GenreTile(
    val title: String,
    val subtitle: String,
    val startColor: Long,
    val endColor: Long,
)

private val genreTiles = listOf(
    GenreTile("Lo-Fi", "Sıcak ritimler", 0xFF1F4E5F, 0xFF102A36),
    GenreTile("Synthwave", "Gece neonları", 0xFF0E6B5C, 0xFF0B2A38),
    GenreTile("Akustik", "Ahşap & tel", 0xFF7A4B23, 0xFF321D0E),
    GenreTile("Ambient", "Derin atmosfer", 0xFF1A4B7C, 0xFF0C223B),
    GenreTile("Elektronik", "Yüksek nabız", 0xFF8C2D47, 0xFF3A1320),
    GenreTile("Caz", "Kadife saatler", 0xFF533A7B, 0xFF23173A),
    GenreTile("Odak", "Verimli akış", 0xFF15614C, 0xFF092A21),
    GenreTile("Yerel", "Cihaz müziklerin", 0xFF2E4756, 0xFF16242E),
)

@Composable
fun SearchScreen(
    state: SonoraUiState,
    onQueryChange: (String) -> Unit,
    onSubmitQuery: (String) -> Unit,
    onClearRecentSearches: () -> Unit,
    onPlayTrack: (Track, List<Track>) -> Unit,
    onOpenPlaylist: (String) -> Unit,
    onToggleLike: (Track) -> Unit,
    onMoreTrack: (Track) -> Unit,
    modifier: Modifier = Modifier,
) {
    val focusManager = LocalFocusManager.current
    val q = state.searchQuery.trim()

    val matchingTracks = remember(state.visibleTracks, q) {
        if (q.isEmpty()) emptyList()
        else state.visibleTracks.filter { track ->
            track.title.contains(q, ignoreCase = true) ||
                track.artist.contains(q, ignoreCase = true) ||
                track.album.contains(q, ignoreCase = true) ||
                track.genre.contains(q, ignoreCase = true) ||
                track.mood.contains(q, ignoreCase = true) ||
                track.lyrics.any { it.text.contains(q, ignoreCase = true) }
        }
    }

    val matchingPlaylists = remember(state.playlists, q) {
        if (q.isEmpty()) emptyList()
        else state.playlists.filter {
            it.name.contains(q, ignoreCase = true) || it.description.contains(q, ignoreCase = true)
        }
    }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(top = 14.dp, bottom = 148.dp)
    ) {
        item {
            Text(
                text = stringResource(R.string.nav_search),
                style = MaterialTheme.typography.displaySmall,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 6.dp)
            )
        }

        // Search input
        item {
            OutlinedTextField(
                value = state.searchQuery,
                onValueChange = onQueryChange,
                placeholder = { Text(stringResource(R.string.search_hint)) },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (state.searchQuery.isNotEmpty()) {
                        IconButton(onClick = { onQueryChange("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Temizle")
                        }
                    }
                },
                singleLine = true,
                shape = RoundedCornerShape(28.dp),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                    unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                    unfocusedBorderColor = Color.Transparent
                ),
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = {
                    onSubmitQuery(state.searchQuery)
                    focusManager.clearFocus()
                }),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp)
                    .testTag("search_input")
            )
        }

        if (q.isEmpty()) {
            // Recent searches
            if (state.settings.recentSearches.isNotEmpty()) {
                item {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 12.dp, top = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Son Aramalar",
                            style = MaterialTheme.typography.titleMedium,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = onClearRecentSearches) {
                            Text("Temizle")
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        state.settings.recentSearches.forEach { term ->
                            AssistChip(
                                onClick = { onQueryChange(term) },
                                label = { Text(term) },
                                leadingIcon = {
                                    Icon(Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(16.dp))
                                }
                            )
                        }
                    }
                }
            }

            // Browse Genres Grid
            item {
                Text(
                    "Türlere Göre Keşfet",
                    style = MaterialTheme.typography.headlineMedium,
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 14.dp)
                )
            }

            items(genreTiles.chunked(2)) { pair ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    pair.forEach { tile ->
                        GenreBrowseCard(
                            tile = tile,
                            onClick = {
                                onQueryChange(tile.title)
                                onSubmitQuery(tile.title)
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        } else {
            if (matchingTracks.isEmpty() && matchingPlaylists.isEmpty() && state.onlineSearchResults.isEmpty() && !state.isSearchingOnline) {
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 64.dp, horizontal = 32.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier
                                .size(72.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Rounded.SearchOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(34.dp)
                            )
                        }
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            stringResource(R.string.empty_search_title),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            stringResource(R.string.empty_search_subtitle),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                if (state.isSearchingOnline || state.onlineSearchResults.isNotEmpty()) {
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Çevrimiçi Sonuçlar", style = MaterialTheme.typography.titleLarge)
                                Text(
                                    "Audius kataloğu • Tam şarkı akışı",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            if (state.isSearchingOnline) {
                                CircularProgressIndicator(
                                    strokeWidth = 2.dp,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }
                    items(state.onlineSearchResults, key = { "online_search_${it.id}" }) { track ->
                        TrackListItem(
                            track = track,
                            isCurrent = state.playback.currentTrack?.id == track.id,
                            isPlaying = state.playback.isPlaying,
                            isDownloading = track.id in state.playback.isDownloadingIds,
                            onPlay = {
                                onSubmitQuery(q)
                                onPlayTrack(track, state.onlineSearchResults)
                            },
                            onToggleLike = { onToggleLike(track) },
                            onMoreClick = { onMoreTrack(track) },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
                if (matchingPlaylists.isNotEmpty()) {
                    item {
                        Text(
                            "Çalma Listeleri",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                        )
                    }
                    items(matchingPlaylists, key = { "search_pl_${it.id}" }) { pl ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenPlaylist(pl.id) }
                                .padding(horizontal = 20.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(
                                coverKey = pl.coverKey,
                                accentStart = pl.accentStart,
                                accentEnd = pl.accentEnd,
                                contentDescription = pl.name,
                                modifier = Modifier.size(52.dp),
                                cornerRadius = 10.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pl.name, style = MaterialTheme.typography.titleMedium)
                                Text(
                                    "${pl.trackIds.size} şarkı • Çalma Listesi",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Icon(Icons.Rounded.Album, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                if (matchingTracks.isNotEmpty()) {
                    item {
                        Text(
                            "Şarkılar (${matchingTracks.size})",
                            style = MaterialTheme.typography.titleLarge,
                            modifier = Modifier.padding(horizontal = 20.dp, vertical = 10.dp)
                        )
                    }
                    items(matchingTracks, key = { "search_tr_${it.id}" }) { track ->
                        TrackListItem(
                            track = track,
                            isCurrent = state.playback.currentTrack?.id == track.id,
                            isPlaying = state.playback.isPlaying,
                            isDownloading = track.id in state.playback.isDownloadingIds,
                            onPlay = {
                                onSubmitQuery(q)
                                onPlayTrack(track, matchingTracks)
                            },
                            onToggleLike = { onToggleLike(track) },
                            onMoreClick = { onMoreTrack(track) },
                            modifier = Modifier.padding(horizontal = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GenreBrowseCard(
    tile: GenreTile,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(104.dp)
            .clip(RoundedCornerShape(18.dp))
            .background(
                Brush.linearGradient(
                    listOf(Color(tile.startColor), Color(tile.endColor))
                )
            )
            .clickable(onClick = onClick)
            .testTag("genre_tile_${tile.title}")
    ) {
        Box(
            modifier = Modifier
                .size(64.dp)
                .align(Alignment.BottomEnd)
                .offset(x = 12.dp, y = 14.dp)
                .rotate(24f)
                .clip(RoundedCornerShape(14.dp))
                .background(Color.White.copy(alpha = 0.14f)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                Icons.Rounded.MusicNote,
                contentDescription = null,
                tint = Color.White.copy(alpha = 0.85f),
                modifier = Modifier.size(28.dp)
            )
        }
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = tile.title,
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
            Text(
                text = tile.subtitle,
                style = MaterialTheme.typography.labelSmall,
                color = Color.White.copy(alpha = 0.78f)
            )
        }
    }
}
