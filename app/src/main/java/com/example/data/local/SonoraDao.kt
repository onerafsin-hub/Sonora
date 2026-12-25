package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SonoraDao {
    @Query("SELECT * FROM tracks ORDER BY addedAt DESC")
    fun observeAllTracks(): Flow<List<TrackEntity>>

    @Query("SELECT COUNT(*) FROM tracks")
    suspend fun getTrackCount(): Int

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTracksIgnore(tracks: List<TrackEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertTrack(track: TrackEntity)

    @Query("DELETE FROM tracks WHERE id = :trackId")
    suspend fun deleteTrack(trackId: String)

    @Query("SELECT * FROM tracks WHERE id = :trackId LIMIT 1")
    suspend fun getTrackById(trackId: String): TrackEntity?

    @Query("UPDATE tracks SET isLiked = :liked WHERE id = :trackId")
    suspend fun setTrackLiked(trackId: String, liked: Boolean)

    @Query("UPDATE tracks SET isDownloaded = :downloaded WHERE id = :trackId")
    suspend fun setTrackDownloaded(trackId: String, downloaded: Boolean)

    @Query("UPDATE tracks SET isDownloaded = :downloaded, downloadedFilePath = :filePath WHERE id = :trackId")
    suspend fun setTrackDownloadedFile(trackId: String, downloaded: Boolean, filePath: String?)

    @Query("UPDATE tracks SET lyricsEncoded = :lyricsEncoded WHERE id = :trackId")
    suspend fun updateTrackLyrics(trackId: String, lyricsEncoded: String)

    @Query("UPDATE tracks SET playCount = playCount + 1, lastPlayedAt = :timestamp WHERE id = :trackId")
    suspend fun recordTrackPlayed(trackId: String, timestamp: Long)

    @Query("SELECT * FROM playlists ORDER BY isUserCreated DESC, createdAt DESC")
    fun observeAllPlaylists(): Flow<List<PlaylistEntity>>

    @Query("SELECT * FROM playlist_tracks ORDER BY playlistId, position ASC")
    fun observeAllPlaylistRefs(): Flow<List<PlaylistTrackCrossRef>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertPlaylistsIgnore(playlists: List<PlaylistEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertPlaylist(playlist: PlaylistEntity)

    @Query("DELETE FROM playlists WHERE id = :playlistId")
    suspend fun deletePlaylist(playlistId: String)

    @Query("UPDATE playlists SET name = :name, description = :description WHERE id = :playlistId")
    suspend fun updatePlaylistMeta(playlistId: String, name: String, description: String)

    @Query("UPDATE playlists SET isDownloaded = :downloaded WHERE id = :playlistId")
    suspend fun setPlaylistDownloaded(playlistId: String, downloaded: Boolean)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistRefs(refs: List<PlaylistTrackCrossRef>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPlaylistRef(ref: PlaylistTrackCrossRef)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId AND trackId = :trackId")
    suspend fun removeTrackFromPlaylist(playlistId: String, trackId: String)

    @Query("DELETE FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun clearPlaylistRefs(playlistId: String)

    @Query("DELETE FROM playlist_tracks WHERE trackId = :trackId")
    suspend fun removeTrackFromAllPlaylists(trackId: String)

    @Query("SELECT COALESCE(MAX(position), -1) + 1 FROM playlist_tracks WHERE playlistId = :playlistId")
    suspend fun nextPlaylistPosition(playlistId: String): Int

    @Insert
    suspend fun insertListeningHistory(entry: ListeningHistoryEntity)

    @Query("SELECT * FROM listening_history ORDER BY playedAt DESC LIMIT 50")
    fun observeRecentHistory(): Flow<List<ListeningHistoryEntity>>

    @Query("SELECT COALESCE(SUM(listenedSeconds), 0) FROM listening_history")
    fun observeTotalHistorySeconds(): Flow<Long>

    @Query("DELETE FROM listening_history")
    suspend fun clearHistory()
}
