package com.example.data.model

data class LyricLine(
    val timeMs: Long,
    val text: String,
)

data class Track(
    val id: String,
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
    val lyrics: List<LyricLine> = emptyList(),
    val addedAt: Long = 0L,
) {
    val isLocalFile: Boolean get() = localUri != null
    val isOnlineTrack: Boolean get() = streamUrl != null
}

data class Playlist(
    val id: String,
    val name: String,
    val description: String,
    val coverKey: String,
    val isUserCreated: Boolean,
    val isDownloaded: Boolean,
    val accentStart: Long,
    val accentEnd: Long,
    val trackIds: List<String> = emptyList(),
    val createdAt: Long = 0L,
)

enum class AudioQuality(val label: String, val detail: String, val bitrateTag: String) {
    STANDARD("Standart", "96 kbps • Veri Tasarrufu", "96k"),
    HIGH("Yüksek", "160 kbps • Dengeli Akış", "160k"),
    VERY_HIGH("Çok Yüksek", "320 kbps • Stüdyo Kalitesi", "320k"),
    LOSSLESS("Kayıpsız", "FLAC 24-bit • Hi-Fi", "FLAC")
}

enum class EqualizerPreset(val label: String, val bandsDb: List<Float>) {
    FLAT("Düz", listOf(0f, 0f, 0f, 0f, 0f)),
    BASS_BOOST("Güçlü Bas", listOf(7f, 4.5f, 0.5f, 0f, 1.5f)),
    VOCAL("Vokal Netliği", listOf(-2f, 0.5f, 4.5f, 4f, 1.5f)),
    ELECTRONIC("Elektronik", listOf(5.5f, 2f, -1f, 3f, 5f)),
    ACOUSTIC("Akustik", listOf(2.5f, 1.5f, 2f, 3.5f, 3f)),
    NIGHT("Gece Modu", listOf(3f, 1f, -1.5f, -2f, 0.5f)),
    CUSTOM("Özel", listOf(0f, 0f, 0f, 0f, 0f)),
}

enum class RepeatMode {
    OFF, ALL, ONE
}

enum class SleepTimerOption(val label: String, val minutes: Int) {
    OFF("Kapalı", 0),
    MIN_5("5 dk", 5),
    MIN_15("15 dk", 15),
    MIN_30("30 dk", 30),
    MIN_45("45 dk", 45),
    MIN_60("60 dk", 60),
    END_OF_TRACK("Parça Sonunda", -1),
}

enum class LibraryFilter(val label: String) {
    ALL("Tümü"),
    PLAYLISTS("Çalma Listeleri"),
    LIKED("Beğenilenler"),
    DOWNLOADED("İndirilenler"),
    LOCAL("Yerel Dosyalar"),
}

enum class AppThemeMode(val label: String) {
    DARK("Koyu Stüdyo"),
    SYSTEM("Sistem Teması"),
}

enum class SortOrder(val label: String) {
    RECENT("Son Eklenen"),
    TITLE("İsme Göre (A-Z)"),
    ARTIST("Sanatçıya Göre"),
    MOST_PLAYED("En Çok Dinlenen"),
}

data class UserSettings(
    val audioQuality: AudioQuality = AudioQuality.LOSSLESS,
    val eqPreset: EqualizerPreset = EqualizerPreset.FLAT,
    val eqBandsDb: List<Float> = listOf(0f, 0f, 0f, 0f, 0f),
    val bassBoost: Float = 0.25f,
    val spatialWarmth: Float = 0.35f,
    val crossfadeSeconds: Int = 4,
    val gaplessEnabled: Boolean = true,
    val offlineMode: Boolean = false,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val recentSearches: List<String> = emptyList(),
    val totalListeningSeconds: Long = 0L,
)

data class PlaybackState(
    val currentTrack: Track? = null,
    val queue: List<Track> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isShuffle: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.ALL,
    val playbackSpeed: Float = 1.0f,
    val sleepTimerRemainingSec: Int = 0,
    val sleepAtEndOfTrack: Boolean = false,
    val visualizerLevels: List<Float> = List(24) { 0.08f },
    val isDownloadingIds: Set<String> = emptySet(),
    val errorMessage: String? = null,
)
