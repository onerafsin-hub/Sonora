package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.local.ListeningHistoryEntity
import com.example.data.local.PlaylistEntity
import com.example.data.local.PlaylistTrackCrossRef
import com.example.data.local.PreferencesManager
import com.example.data.local.SeedData
import com.example.data.local.SonoraDao
import com.example.data.local.TrackEntity
import com.example.data.model.AppThemeMode
import com.example.data.model.AudioQuality
import com.example.data.model.EqualizerPreset
import com.example.data.model.LyricLine
import com.example.data.model.Playlist
import com.example.data.model.Track
import com.example.data.model.UserSettings
import com.example.data.remote.LrcParser
import com.example.data.remote.NetworkModule
import com.example.data.remote.toTrack
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import okhttp3.Request
import java.io.File
import java.util.UUID

class MusicRepository(
    private val context: Context,
    private val dao: SonoraDao,
    val preferences: PreferencesManager,
) {
    val tracksFlow: Flow<List<Track>> = dao.observeAllTracks().combine(
        kotlinx.coroutines.flow.flowOf(Unit)
    ) { entities, _ ->
        entities.map { it.toDomain() }
    }

    val playlistsFlow: Flow<List<Playlist>> = combine(
        dao.observeAllPlaylists(),
        dao.observeAllPlaylistRefs(),
    ) { playlists, refs ->
        val byPlaylist = refs.groupBy { it.playlistId }
        playlists.map { entity ->
            entity.toDomain(
                trackIds = byPlaylist[entity.id]
                    ?.sortedBy { it.position }
                    ?.map { it.trackId }
                    ?: emptyList()
            )
        }
    }

    val settingsFlow: Flow<UserSettings> = combine(
        preferences.settingsFlow,
        dao.observeTotalHistorySeconds(),
    ) { settings, totalSec ->
        settings.copy(totalListeningSeconds = totalSec)
    }

    suspend fun ensureSeeded() = withContext(Dispatchers.IO) {
        if (dao.getTrackCount() == 0) {
            dao.insertTracksIgnore(SeedData.tracks)
            dao.insertPlaylistsIgnore(SeedData.playlists)
            dao.insertPlaylistRefs(SeedData.playlistRefs)
        }
    }

    // ---- Online Audius Catalog ----

    suspend fun fetchTrendingOnline(genre: String? = null): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val existingMap = tracksFlow.first().associateBy { it.id }
                val audiusGenre = genre?.takeIf { it.isNotBlank() && it != "Tümü" }?.let { mapMoodToAudiusGenre(it) }
                val response = NetworkModule.audiusApi.getTrendingTracks(
                    genre = audiusGenre,
                    limit = 20
                )
                response.data.mapNotNull { dto ->
                    dto.toTrack(existing = existingMap["audius_${dto.id.trim()}"])
                }
            }
        }

    suspend fun searchOnline(query: String): Result<List<Track>> =
        withContext(Dispatchers.IO) {
            val trimmed = query.trim()
            if (trimmed.length < 2) return@withContext Result.success(emptyList())
            runCatching {
                val existingMap = tracksFlow.first().associateBy { it.id }
                val response = NetworkModule.audiusApi.searchTracks(
                    query = trimmed,
                    limit = 20
                )
                response.data.mapNotNull { dto ->
                    dto.toTrack(existing = existingMap["audius_${dto.id.trim()}"])
                }
            }
        }

    suspend fun ensureTrackPersisted(track: Track) = withContext(Dispatchers.IO) {
        if (dao.getTrackById(track.id) == null) {
            dao.upsertTrack(track.toEntity())
        }
    }

    suspend fun downloadOnlineTrack(track: Track): Result<String> = withContext(Dispatchers.IO) {
        val url = track.streamUrl ?: return@withContext Result.failure(IllegalStateException("Akış bağlantısı yok"))
        runCatching {
            ensureTrackPersisted(track)
            val dir = File(context.filesDir, "downloads").apply { mkdirs() }
            val outFile = File(dir, "${track.id}.mp3")
            val request = Request.Builder().url(url).build()
            NetworkModule.okHttpClient.newCall(request).execute().use { response ->
                if (!response.isSuccessful) error("İndirme başarısız (HTTP ${response.code})")
                val body = response.body ?: error("Boş yanıt")
                outFile.outputStream().use { output ->
                    body.byteStream().copyTo(output)
                }
            }
            dao.setTrackDownloadedFile(track.id, downloaded = true, filePath = outFile.absolutePath)
            outFile.absolutePath
        }
    }

    suspend fun removeTrackDownload(track: Track) = withContext(Dispatchers.IO) {
        track.downloadedFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.setTrackDownloadedFile(track.id, downloaded = false, filePath = null)
    }

    // ---- LRCLIB Synced Lyrics ----

    suspend fun fetchAndCacheLyrics(track: Track): Result<List<LyricLine>> = withContext(Dispatchers.IO) {
        runCatching {
            val durationSec = (track.durationMs / 1000L).toInt().takeIf { it > 0 }
            val direct = runCatching {
                NetworkModule.lrclibApi.getLyrics(
                    trackName = track.title,
                    artistName = track.artist,
                    durationSeconds = durationSec
                )
            }.getOrNull()

            val chosen = direct ?: NetworkModule.lrclibApi
                .searchLyrics("${track.title} ${track.artist}")
                .firstOrNull { !it.syncedLyrics.isNullOrBlank() || !it.plainLyrics.isNullOrBlank() }

            val lines = when {
                chosen == null -> emptyList()
                !chosen.syncedLyrics.isNullOrBlank() -> LrcParser.parseSynced(chosen.syncedLyrics)
                !chosen.plainLyrics.isNullOrBlank() -> LrcParser.parsePlain(chosen.plainLyrics, track.durationMs)
                else -> emptyList()
            }

            if (lines.isNotEmpty()) {
                ensureTrackPersisted(track)
                dao.updateTrackLyrics(track.id, SeedData.encodeLyrics(lines))
            }
            lines
        }
    }

    private fun mapMoodToAudiusGenre(mood: String): String? = when (mood.lowercase()) {
        "lo-fi", "chill", "odak" -> "Lo-Fi"
        "synthwave", "elektronik", "enerji" -> "Electronic"
        "akustik" -> "Acoustic"
        "ambient", "gece" -> "Ambient"
        "caz" -> "Jazz"
        else -> null
    }

    // ---- Local Room CRUD ----

    suspend fun setLiked(track: Track, liked: Boolean) = withContext(Dispatchers.IO) {
        ensureTrackPersisted(track)
        dao.setTrackLiked(track.id, liked)
    }

    suspend fun setTrackDownloaded(track: Track, downloaded: Boolean) = withContext(Dispatchers.IO) {
        ensureTrackPersisted(track)
        dao.setTrackDownloaded(track.id, downloaded)
    }

    suspend fun setPlaylistDownloaded(playlistId: String, trackIds: List<String>, downloaded: Boolean) =
        withContext(Dispatchers.IO) {
            dao.setPlaylistDownloaded(playlistId, downloaded)
            if (downloaded) {
                trackIds.forEach { dao.setTrackDownloaded(it, true) }
            }
        }

    suspend fun recordPlayed(track: Track) = withContext(Dispatchers.IO) {
        ensureTrackPersisted(track)
        dao.recordTrackPlayed(track.id, System.currentTimeMillis())
    }

    suspend fun recordListeningSeconds(trackId: String, seconds: Int) = withContext(Dispatchers.IO) {
        if (seconds > 0) {
            dao.insertListeningHistory(
                ListeningHistoryEntity(
                    trackId = trackId,
                    playedAt = System.currentTimeMillis(),
                    listenedSeconds = seconds
                )
            )
        }
    }

    suspend fun createPlaylist(name: String, description: String): String = withContext(Dispatchers.IO) {
        val id = "pl_user_${UUID.randomUUID().toString().take(8)}"
        val accents = listOf(
            0xFF0E573B to 0xFF0A1410,
            0xFF1B3A4B to 0xFF091219,
            0xFF4B2B5C to 0xFF120C17,
            0xFF5A371B to 0xFF150E09,
        )
        val (start, end) = accents.random()
        val covers = listOf("lofi", "synth", "acoustic", "hero", "grad_emerald", "grad_plum")
        dao.upsertPlaylist(
            PlaylistEntity(
                id = id,
                name = name.trim(),
                description = description.trim().ifBlank { "Özel çalma listen" },
                coverKey = covers.random(),
                isUserCreated = true,
                isDownloaded = false,
                accentStart = start,
                accentEnd = end,
                createdAt = System.currentTimeMillis()
            )
        )
        id
    }

    suspend fun renamePlaylist(playlistId: String, name: String, description: String) =
        withContext(Dispatchers.IO) {
            dao.updatePlaylistMeta(playlistId, name.trim(), description.trim())
        }

    suspend fun deletePlaylist(playlistId: String) = withContext(Dispatchers.IO) {
        dao.clearPlaylistRefs(playlistId)
        dao.deletePlaylist(playlistId)
    }

    suspend fun addTrackToPlaylist(playlistId: String, track: Track) = withContext(Dispatchers.IO) {
        ensureTrackPersisted(track)
        val pos = dao.nextPlaylistPosition(playlistId)
        dao.insertPlaylistRef(PlaylistTrackCrossRef(playlistId, track.id, pos))
    }

    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String) = withContext(Dispatchers.IO) {
        dao.removeTrackFromPlaylist(playlistId, trackId)
    }

    suspend fun deleteLocalTrack(trackId: String) = withContext(Dispatchers.IO) {
        dao.getTrackById(trackId)?.downloadedFilePath?.let { path ->
            runCatching { File(path).delete() }
        }
        dao.removeTrackFromAllPlaylists(trackId)
        dao.deleteTrack(trackId)
    }

    suspend fun importLocalAudioUris(uris: List<Uri>): List<Track> = withContext(Dispatchers.IO) {
        val imported = mutableListOf<Track>()
        val coversDir = File(context.filesDir, "covers").apply { mkdirs() }

        for (uri in uris) {
            runCatching {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        uri,
                        Intent.FLAG_GRANT_READ_URI_PERMISSION
                    )
                }

                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(context, uri)
                    val rawTitle = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
                    val rawArtist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
                    val rawAlbum = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
                    val rawGenre = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_GENRE)
                    val rawDuration = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                        ?.toLongOrNull() ?: 180_000L

                    val id = "local_${UUID.randomUUID().toString().take(10)}"
                    val fallbackName = resolveFileName(uri).substringBeforeLast('.').ifBlank { "Yerel Parça" }
                    val artBytes = retriever.embeddedPicture
                    val artPath = if (artBytes != null && artBytes.isNotEmpty()) {
                        val file = File(coversDir, "$id.jpg")
                        file.writeBytes(artBytes)
                        file.absolutePath
                    } else null

                    val entity = TrackEntity(
                        id = id,
                        title = rawTitle?.takeIf { it.isNotBlank() } ?: fallbackName,
                        artist = rawArtist?.takeIf { it.isNotBlank() } ?: "Yerel Sanatçı",
                        album = rawAlbum?.takeIf { it.isNotBlank() } ?: "Cihaz Kütüphanesi",
                        genre = rawGenre?.takeIf { it.isNotBlank() } ?: "Yerel",
                        mood = "Chill",
                        durationMs = rawDuration.coerceAtLeast(1000L),
                        coverKey = "grad_emerald",
                        localUri = uri.toString(),
                        embeddedArtPath = artPath,
                        accentStart = 0xFF144D3D,
                        accentEnd = 0xFF0A1214,
                        isLiked = false,
                        isDownloaded = true,
                        lyricsEncoded = "",
                        addedAt = System.currentTimeMillis()
                    )
                    dao.upsertTrack(entity)
                    imported.add(entity.toDomain())
                } finally {
                    runCatching { retriever.release() }
                }
            }
        }
        imported
    }

    private fun resolveFileName(uri: Uri): String {
        return runCatching {
            context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor ->
                    if (cursor.moveToFirst()) cursor.getString(0) else null
                }
        }.getOrNull() ?: "Parça"
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        dao.clearHistory()
    }

    suspend fun setAudioQuality(q: AudioQuality) = preferences.setAudioQuality(q)
    suspend fun setEqualizerPreset(p: EqualizerPreset) = preferences.setEqualizerPreset(p)
    suspend fun setEqualizerBand(index: Int, db: Float) = preferences.setEqualizerBand(index, db)
    suspend fun setBassBoost(level: Float) = preferences.setBassBoost(level)
    suspend fun setSpatialWarmth(level: Float) = preferences.setSpatialWarmth(level)
    suspend fun setCrossfadeSeconds(seconds: Int) = preferences.setCrossfadeSeconds(seconds)
    suspend fun setGaplessEnabled(enabled: Boolean) = preferences.setGaplessEnabled(enabled)
    suspend fun setOfflineMode(enabled: Boolean) = preferences.setOfflineMode(enabled)
    suspend fun setThemeMode(mode: AppThemeMode) = preferences.setThemeMode(mode)
    suspend fun addRecentSearch(query: String) = preferences.addRecentSearch(query)
    suspend fun clearRecentSearches() = preferences.clearRecentSearches()

    private fun TrackEntity.toDomain() = Track(
        id = id,
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        mood = mood,
        durationMs = durationMs,
        coverKey = coverKey,
        localUri = localUri,
        embeddedArtPath = embeddedArtPath,
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        downloadedFilePath = downloadedFilePath,
        accentStart = accentStart,
        accentEnd = accentEnd,
        synthPreset = synthPreset,
        bpm = bpm,
        isLiked = isLiked,
        isDownloaded = isDownloaded,
        playCount = playCount,
        lastPlayedAt = lastPlayedAt,
        lyrics = SeedData.decodeLyrics(lyricsEncoded),
        addedAt = addedAt,
    )

    private fun Track.toEntity() = TrackEntity(
        id = id,
        title = title,
        artist = artist,
        album = album,
        genre = genre,
        mood = mood,
        durationMs = durationMs,
        coverKey = coverKey,
        localUri = localUri,
        embeddedArtPath = embeddedArtPath,
        artworkUrl = artworkUrl,
        streamUrl = streamUrl,
        downloadedFilePath = downloadedFilePath,
        accentStart = accentStart,
        accentEnd = accentEnd,
        synthPreset = synthPreset,
        bpm = bpm,
        isLiked = isLiked,
        isDownloaded = isDownloaded,
        playCount = playCount,
        lastPlayedAt = lastPlayedAt,
        lyricsEncoded = SeedData.encodeLyrics(lyrics),
        addedAt = addedAt,
    )

    private fun PlaylistEntity.toDomain(trackIds: List<String>) = Playlist(
        id = id,
        name = name,
        description = description,
        coverKey = coverKey,
        isUserCreated = isUserCreated,
        isDownloaded = isDownloaded,
        accentStart = accentStart,
        accentEnd = accentEnd,
        trackIds = trackIds,
        createdAt = createdAt,
    )
}
