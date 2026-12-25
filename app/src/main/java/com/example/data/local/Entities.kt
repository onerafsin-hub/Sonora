package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "tracks")
data class TrackEntity(
    @PrimaryKey val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val genre: String,
    val mood: String,
    val durationMs: Long,
    val coverKey: String,
    val localUri: String? = null,
    val embeddedArtPath: String? = null,
    val artworkUrl: String? = null,
    val streamUrl: String? = null,
    val downloadedFilePath: String? = null,
    val accentStart: Long,
    val accentEnd: Long,
    val synthPreset: Int = 0,
    val bpm: Int = 92,
    val isLiked: Boolean = false,
    val isDownloaded: Boolean = false,
    val playCount: Int = 0,
    val lastPlayedAt: Long = 0L,
    val lyricsEncoded: String = "",
    val addedAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "playlists")
data class PlaylistEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String,
    val coverKey: String,
    val isUserCreated: Boolean,
    val isDownloaded: Boolean = false,
    val accentStart: Long,
    val accentEnd: Long,
    val createdAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "playlist_tracks",
    primaryKeys = ["playlistId", "trackId"],
    indices = [Index("trackId")]
)
data class PlaylistTrackCrossRef(
    val playlistId: String,
    val trackId: String,
    val position: Int = 0,
)

@Entity(tableName = "listening_history")
data class ListeningHistoryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackId: String,
    val playedAt: Long = System.currentTimeMillis(),
    val listenedSeconds: Int = 0,
)
