package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.PlaylistAdd
import androidx.compose.material.icons.automirrored.rounded.QueueMusic
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Bedtime
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.QueuePlayNext
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.EqualizerPreset
import com.example.data.model.PlaybackState
import com.example.data.model.Playlist
import com.example.data.model.SleepTimerOption
import com.example.data.model.Track
import com.example.data.model.UserSettings

@Composable
fun TrackListItem(
    track: Track,
    isCurrent: Boolean,
    isPlaying: Boolean,
    isDownloading: Boolean,
    onPlay: () -> Unit,
    onToggleLike: () -> Unit,
    onMoreClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(
                if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
                else Color.Transparent
            )
            .clickable(onClick = onPlay)
            .padding(start = 12.dp, end = 4.dp, top = 8.dp, bottom = 8.dp)
            .testTag("track_item_${track.id}"),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(modifier = Modifier.size(52.dp), contentAlignment = Alignment.Center) {
            TrackArtwork(
                coverKey = track.coverKey,
                accentStart = track.accentStart,
                accentEnd = track.accentEnd,
                embeddedArtPath = track.embeddedArtPath,
                artworkUrl = track.artworkUrl,
                contentDescription = track.title,
                cornerRadius = 10.dp,
                iconSize = 22.dp,
                modifier = Modifier.size(52.dp)
            )
            if (isCurrent && isPlaying) {
                Box(
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(Color.Black.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.GraphicEq,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = track.title,
                style = MaterialTheme.typography.titleMedium,
                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onBackground,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.height(2.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                if (isDownloading) {
                    CircularProgressIndicator(
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(12.dp),
                        color = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(5.dp))
                } else if (track.isDownloaded) {
                    Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = stringResource(R.string.action_downloaded),
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(13.dp)
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                }
                Text(
                    text = "${track.artist} • ${formatDuration(track.durationMs)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        IconButton(onClick = onToggleLike, modifier = Modifier.testTag("like_btn_${track.id}")) {
            Icon(
                imageVector = if (track.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                contentDescription = stringResource(if (track.isLiked) R.string.action_unlike else R.string.action_like),
                tint = if (track.isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }

        IconButton(onClick = onMoreClick, modifier = Modifier.testTag("more_btn_${track.id}")) {
            Icon(
                imageVector = Icons.Rounded.MoreVert,
                contentDescription = "Daha fazla seçenek",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackActionsBottomSheet(
    track: Track,
    onDismiss: () -> Unit,
    onPlayNext: () -> Unit,
    onAddToQueue: () -> Unit,
    onAddToPlaylist: () -> Unit,
    onToggleLike: () -> Unit,
    onToggleDownload: () -> Unit,
    onShare: () -> Unit,
    onDeleteLocal: (() -> Unit)? = null,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TrackArtwork(
                    coverKey = track.coverKey,
                    accentStart = track.accentStart,
                    accentEnd = track.accentEnd,
                    embeddedArtPath = track.embeddedArtPath,
                    artworkUrl = track.artworkUrl,
                    contentDescription = track.title,
                    modifier = Modifier.size(56.dp),
                    cornerRadius = 12.dp
                )
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${track.artist} • ${track.album}",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 8.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            ActionRow(Icons.Rounded.QueuePlayNext, "Sıradaki olarak çal") {
                onPlayNext(); onDismiss()
            }
            ActionRow(Icons.AutoMirrored.Rounded.QueueMusic, "Çalma sırasına ekle") {
                onAddToQueue(); onDismiss()
            }
            ActionRow(Icons.AutoMirrored.Rounded.PlaylistAdd, "Çalma listesine ekle") {
                onAddToPlaylist(); onDismiss()
            }
            ActionRow(
                icon = if (track.isLiked) Icons.Filled.Favorite else Icons.Outlined.FavoriteBorder,
                label = if (track.isLiked) "Beğenilenlerden çıkar" else "Beğenilen Şarkılar'a ekle",
                tint = if (track.isLiked) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            ) {
                onToggleLike(); onDismiss()
            }
            ActionRow(
                icon = if (track.isDownloaded) Icons.Rounded.DownloadDone else Icons.Rounded.DownloadForOffline,
                label = if (track.isDownloaded) "Çevrimdışı indirmeyi kaldır" else "Çevrimdışı indir",
                tint = if (track.isDownloaded) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            ) {
                onToggleDownload(); onDismiss()
            }
            ActionRow(Icons.Rounded.Share, "Parçayı paylaş") {
                onShare(); onDismiss()
            }
            if (onDeleteLocal != null) {
                ActionRow(
                    icon = Icons.Rounded.DeleteOutline,
                    label = "Kitaplıktan kaldır",
                    tint = MaterialTheme.colorScheme.error
                ) {
                    onDeleteLocal(); onDismiss()
                }
            }
        }
    }
}

@Composable
private fun ActionRow(
    icon: ImageVector,
    label: String,
    tint: Color = MaterialTheme.colorScheme.onSurface,
    onClick: () -> Unit,
) {
    ListItem(
        headlineContent = { Text(label, style = MaterialTheme.typography.titleMedium, color = tint) },
        leadingContent = { Icon(icon, contentDescription = null, tint = tint, modifier = Modifier.size(24.dp)) },
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AddToPlaylistSheet(
    track: Track,
    playlists: List<Playlist>,
    onDismiss: () -> Unit,
    onSelectPlaylist: (String) -> Unit,
    onCreateNew: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 24.dp)) {
            Text("Çalma Listesine Ekle", style = MaterialTheme.typography.headlineMedium)
            Text(
                "“${track.title}” için bir liste seç",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(14.dp))

            Button(
                onClick = { onDismiss(); onCreateNew() },
                modifier = Modifier.fillMaxWidth().height(48.dp)
            ) {
                Icon(Icons.AutoMirrored.Rounded.PlaylistAdd, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Yeni Çalma Listesi Oluştur")
            }
            Spacer(modifier = Modifier.height(12.dp))

            playlists.forEach { pl ->
                val alreadyIn = pl.trackIds.contains(track.id)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .clickable(enabled = !alreadyIn) { onSelectPlaylist(pl.id) }
                        .padding(vertical = 8.dp, horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TrackArtwork(
                        coverKey = pl.coverKey,
                        accentStart = pl.accentStart,
                        accentEnd = pl.accentEnd,
                        contentDescription = pl.name,
                        modifier = Modifier.size(48.dp),
                        cornerRadius = 10.dp
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(pl.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "${pl.trackIds.size} şarkı",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (alreadyIn) {
                        Icon(
                            Icons.Rounded.CheckCircle,
                            contentDescription = "Eklendi",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CreateOrEditPlaylistDialog(
    initialName: String = "",
    initialDescription: String = "",
    title: String = "Yeni Çalma Listesi",
    confirmLabel: String = "Oluştur",
    onDismiss: () -> Unit,
    onConfirm: (String, String) -> Unit,
) {
    var name by remember { mutableStateOf(initialName) }
    var desc by remember { mutableStateOf(initialDescription) }

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title, style = MaterialTheme.typography.titleLarge) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Liste adı") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("playlist_name_input")
                )
                OutlinedTextField(
                    value = desc,
                    onValueChange = { desc = it },
                    label = { Text("Açıklama (isteğe bağlı)") },
                    maxLines = 2,
                    modifier = Modifier.fillMaxWidth().testTag("playlist_desc_input")
                )
            }
        },
        confirmButton = {
            Button(
                onClick = { onConfirm(name, desc) },
                enabled = name.isNotBlank(),
                modifier = Modifier.testTag("playlist_confirm_button")
            ) {
                Text(confirmLabel)
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("İptal") }
        }
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EqualizerBottomSheet(
    settings: UserSettings,
    onDismiss: () -> Unit,
    onSelectPreset: (EqualizerPreset) -> Unit,
    onBandChange: (Int, Float) -> Unit,
    onBassBoostChange: (Float) -> Unit,
    onWarmthChange: (Float) -> Unit,
) {
    val freqLabels = listOf("60 Hz", "230 Hz", "910 Hz", "3.6 kHz", "14 kHz")
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.GraphicEq, contentDescription = null, tint = primary)
                Spacer(modifier = Modifier.width(8.dp))
                Text("5 Bant Ekolayzır & DSP", style = MaterialTheme.typography.headlineMedium)
            }
            Spacer(modifier = Modifier.height(12.dp))

            // Preset chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                EqualizerPreset.entries.filter { it != EqualizerPreset.CUSTOM }.forEach { preset ->
                    FilterChip(
                        selected = settings.eqPreset == preset,
                        onClick = { onSelectPreset(preset) },
                        label = { Text(preset.label) },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = MaterialTheme.colorScheme.primary,
                            selectedLabelColor = MaterialTheme.colorScheme.onPrimary
                        )
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Visual EQ curve
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLowest,
                modifier = Modifier.fillMaxWidth().height(92.dp)
            ) {
                Canvas(modifier = Modifier.fillMaxWidth().height(92.dp).padding(16.dp)) {
                    val midY = size.height / 2f
                    drawLine(
                        color = Color.White.copy(alpha = 0.14f),
                        start = Offset(0f, midY),
                        end = Offset(size.width, midY),
                        strokeWidth = 1.dp.toPx()
                    )
                    val path = Path()
                    val stepX = size.width / 4f
                    settings.eqBandsDb.forEachIndexed { idx, db ->
                        val x = idx * stepX
                        val norm = (-db / 12f).coerceIn(-1f, 1f)
                        val y = midY + norm * (size.height * 0.44f)
                        if (idx == 0) path.moveTo(x, y) else {
                            val prevX = (idx - 1) * stepX
                            val prevNorm = (-settings.eqBandsDb[idx - 1] / 12f).coerceIn(-1f, 1f)
                            val prevY = midY + prevNorm * (size.height * 0.44f)
                            val cx = (prevX + x) / 2f
                            path.cubicTo(cx, prevY, cx, y, x, y)
                        }
                    }
                    drawPath(
                        path = path,
                        brush = Brush.horizontalGradient(listOf(primary, secondary)),
                        style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                    )
                    settings.eqBandsDb.forEachIndexed { idx, db ->
                        val x = idx * stepX
                        val norm = (-db / 12f).coerceIn(-1f, 1f)
                        val y = midY + norm * (size.height * 0.44f)
                        drawCircle(color = primary, radius = 5.dp.toPx(), center = Offset(x, y))
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // 5 Band Sliders
            settings.eqBandsDb.forEachIndexed { index, db ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = freqLabels[index],
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(62.dp)
                    )
                    Slider(
                        value = db,
                        onValueChange = { onBandChange(index, it) },
                        valueRange = -12f..12f,
                        colors = SliderDefaults.colors(
                            thumbColor = primary,
                            activeTrackColor = primary
                        ),
                        modifier = Modifier.weight(1f)
                    )
                    Text(
                        text = "${if (db >= 0) "+" else ""}${db.toInt()} dB",
                        style = MaterialTheme.typography.labelMedium,
                        color = primary,
                        modifier = Modifier.width(48.dp)
                    )
                }
            }

            HorizontalDivider(
                modifier = Modifier.padding(vertical = 10.dp),
                color = MaterialTheme.colorScheme.outlineVariant
            )

            // Bass Boost & Spatial Warmth
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Bas Güçlendirici", style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(120.dp))
                Slider(
                    value = settings.bassBoost,
                    onValueChange = onBassBoostChange,
                    modifier = Modifier.weight(1f)
                )
                Text("${(settings.bassBoost * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(38.dp))
            }
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text("Mekansal Sıcaklık", style = MaterialTheme.typography.titleSmall, modifier = Modifier.width(120.dp))
                Slider(
                    value = settings.spatialWarmth,
                    onValueChange = onWarmthChange,
                    modifier = Modifier.weight(1f)
                )
                Text("${(settings.spatialWarmth * 100).toInt()}%", style = MaterialTheme.typography.labelMedium, modifier = Modifier.width(38.dp))
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SleepTimerSheet(
    remainingSec: Int,
    atEndOfTrack: Boolean,
    onDismiss: () -> Unit,
    onSelect: (SleepTimerOption) -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(modifier = Modifier.padding(horizontal = 20.dp).padding(bottom = 28.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Rounded.Bedtime, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                Spacer(modifier = Modifier.width(10.dp))
                Text("Uyku Zamanlayıcı", style = MaterialTheme.typography.headlineMedium)
            }
            if (remainingSec > 0 || atEndOfTrack) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (atEndOfTrack) "Aktif: Parça sonunda duracak"
                    else "Kalan süre: ${formatDuration(remainingSec * 1000L)}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            SleepTimerOption.entries.forEach { option ->
                val isSelected = when (option) {
                    SleepTimerOption.OFF -> remainingSec == 0 && !atEndOfTrack
                    SleepTimerOption.END_OF_TRACK -> atEndOfTrack
                    else -> false
                }
                ListItem(
                    headlineContent = {
                        Text(
                            option.label,
                            style = MaterialTheme.typography.titleMedium,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                        )
                    },
                    trailingContent = if (isSelected) {
                        { Icon(Icons.Rounded.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary) }
                    } else null,
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onSelect(option) }
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueBottomSheet(
    playback: PlaybackState,
    onDismiss: () -> Unit,
    onPlayTrack: (Track) -> Unit,
    onMoveItem: (Int, Int) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onClearUpcoming: () -> Unit,
) {
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ) {
        Column(modifier = Modifier.padding(bottom = 24.dp)) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Çalma Sırası", style = MaterialTheme.typography.headlineMedium, modifier = Modifier.weight(1f))
                if (playback.queue.size > 1) {
                    TextButton(onClick = onClearUpcoming) {
                        Text("Temizle")
                    }
                }
            }

            if (playback.queue.isEmpty()) {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(32.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        stringResource(R.string.empty_queue_title),
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(modifier = Modifier.fillMaxWidth().height(380.dp)) {
                    itemsIndexed(playback.queue, key = { idx, item -> "${item.id}_$idx" }) { index, track ->
                        val isCurrent = index == playback.currentIndex
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(
                                    if (isCurrent) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
                                    else Color.Transparent
                                )
                                .clickable { onPlayTrack(track) }
                                .padding(start = 20.dp, end = 6.dp, top = 8.dp, bottom = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            TrackArtwork(
                                coverKey = track.coverKey,
                                accentStart = track.accentStart,
                                accentEnd = track.accentEnd,
                                embeddedArtPath = track.embeddedArtPath,
                                artworkUrl = track.artworkUrl,
                                contentDescription = track.title,
                                modifier = Modifier.size(44.dp),
                                cornerRadius = 8.dp
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = track.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = if (isCurrent) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = track.artist,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (index > 0) {
                                IconButton(onClick = { onMoveItem(index, index - 1) }) {
                                    Icon(Icons.Rounded.ArrowUpward, contentDescription = "Yukarı taşı", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (index < playback.queue.lastIndex) {
                                IconButton(onClick = { onMoveItem(index, index + 1) }) {
                                    Icon(Icons.Rounded.ArrowDownward, contentDescription = "Aşağı taşı", modifier = Modifier.size(18.dp))
                                }
                            }
                            if (!isCurrent) {
                                IconButton(onClick = { onRemoveItem(index) }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Sıradan çıkar", modifier = Modifier.size(18.dp))
                                }
                            } else {
                                Box(
                                    modifier = Modifier.size(48.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(28.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.2f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Rounded.PlayArrow,
                                            contentDescription = "Şimdi çalıyor",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
