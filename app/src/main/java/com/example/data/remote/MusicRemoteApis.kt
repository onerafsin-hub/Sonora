package com.example.data.remote

import com.example.data.model.LyricLine
import com.example.data.model.Track
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlin.math.abs

// ---- Audius DTOs ----

data class AudiusListResponse(
    val data: List<AudiusTrackDto> = emptyList()
)

data class AudiusTrackDto(
    val id: String = "",
    val title: String? = null,
    val genre: String? = null,
    val mood: String? = null,
    val duration: Long? = null,
    @Json(name = "play_count") val playCount: Long? = null,
    val artwork: Map<String, String>? = null,
    val user: AudiusUserDto? = null,
)

data class AudiusUserDto(
    val name: String? = null,
    val handle: String? = null,
)

interface AudiusApi {
    @GET("tracks/trending")
    suspend fun getTrendingTracks(
        @Query("app_name") appName: String = "Sonora",
        @Query("time") time: String = "week",
        @Query("genre") genre: String? = null,
        @Query("limit") limit: Int = 20,
    ): AudiusListResponse

    @GET("tracks/search")
    suspend fun searchTracks(
        @Query("query") query: String,
        @Query("app_name") appName: String = "Sonora",
        @Query("limit") limit: Int = 20,
    ): AudiusListResponse

    @GET("tracks/{id}/stream")
    suspend fun streamPlaceholder(@Path("id") id: String)
}

// ---- LRCLIB DTOs ----

data class LrclibResponseDto(
    val id: Long? = null,
    val trackName: String? = null,
    val artistName: String? = null,
    val instrumental: Boolean? = null,
    val plainLyrics: String? = null,
    val syncedLyrics: String? = null,
)

interface LrclibApi {
    @GET("get")
    suspend fun getLyrics(
        @Query("track_name") trackName: String,
        @Query("artist_name") artistName: String,
        @Query("duration") durationSeconds: Int? = null,
    ): LrclibResponseDto

    @GET("search")
    suspend fun searchLyrics(
        @Query("q") query: String,
    ): List<LrclibResponseDto>
}

// ---- Network Module ----

object NetworkModule {
    const val AUDIUS_BASE_URL = "https://api.audius.co/v1/"
    const val LRCLIB_BASE_URL = "https://lrclib.net/api/"
    const val AUDIUS_APP_NAME = "Sonora"

    val okHttpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(25, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .addInterceptor { chain ->
                val req = chain.request().newBuilder()
                    .header("User-Agent", "SonoraAndroid/1.0")
                    .header("Accept", "application/json")
                    .build()
                chain.proceed(req)
            }
            .build()
    }

    private val moshi: Moshi by lazy {
        Moshi.Builder()
            .add(KotlinJsonAdapterFactory())
            .build()
    }

    val audiusApi: AudiusApi by lazy {
        Retrofit.Builder()
            .baseUrl(AUDIUS_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(AudiusApi::class.java)
    }

    val lrclibApi: LrclibApi by lazy {
        Retrofit.Builder()
            .baseUrl(LRCLIB_BASE_URL)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(LrclibApi::class.java)
    }

    fun audiusStreamUrl(trackId: String): String =
        "${AUDIUS_BASE_URL}tracks/$trackId/stream?app_name=$AUDIUS_APP_NAME"
}

// ---- Mappers ----

private val onlinePalettePairs = listOf(
    0xFF0D4F4A to 0xFF09131F,
    0xFF1B3A4B to 0xFF0A141C,
    0xFF3E2B5C to 0xFF100E1B,
    0xFF5A371B to 0xFF14100D,
    0xFF0E573B to 0xFF091410,
    0xFF6B2537 to 0xFF150C14,
)

fun AudiusTrackDto.toTrack(existing: Track? = null): Track? {
    val cleanId = id.trim()
    val cleanTitle = title?.trim().orEmpty()
    if (cleanId.isEmpty() || cleanTitle.isEmpty()) return null

    val paletteIdx = abs(cleanId.hashCode()) % onlinePalettePairs.size
    val (accentStart, accentEnd) = onlinePalettePairs[paletteIdx]
    val artUrl = artwork?.get("480x480")
        ?: artwork?.get("1000x1000")
        ?: artwork?.get("150x150")
    val artistName = user?.name?.takeIf { it.isNotBlank() }
        ?: user?.handle?.takeIf { it.isNotBlank() }
        ?: "Bağımsız Sanatçı"

    return Track(
        id = "audius_$cleanId",
        title = cleanTitle,
        artist = artistName,
        album = genre?.takeIf { it.isNotBlank() } ?: "Audius",
        genre = genre?.takeIf { it.isNotBlank() } ?: "Elektronik",
        mood = mood?.takeIf { it.isNotBlank() } ?: "Chill",
        durationMs = ((duration ?: 180L).coerceAtLeast(10L)) * 1000L,
        coverKey = "grad_emerald",
        artworkUrl = artUrl,
        streamUrl = NetworkModule.audiusStreamUrl(cleanId),
        downloadedFilePath = existing?.downloadedFilePath,
        accentStart = existing?.accentStart ?: accentStart,
        accentEnd = existing?.accentEnd ?: accentEnd,
        isLiked = existing?.isLiked ?: false,
        isDownloaded = existing?.isDownloaded ?: false,
        playCount = existing?.playCount ?: ((playCount ?: 0L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()),
        lastPlayedAt = existing?.lastPlayedAt ?: 0L,
        lyrics = existing?.lyrics ?: emptyList(),
        addedAt = existing?.addedAt ?: System.currentTimeMillis(),
    )
}

object LrcParser {
    private val lineRegex = Regex("""\[(\d{1,2}):(\d{2})(?:\.(\d{1,3}))?]\s*(.*)""")

    fun parseSynced(synced: String): List<LyricLine> {
        val result = mutableListOf<LyricLine>()
        synced.lineSequence().forEach { raw ->
            val match = lineRegex.matchEntire(raw.trim()) ?: return@forEach
            val min = match.groupValues[1].toLongOrNull() ?: 0L
            val sec = match.groupValues[2].toLongOrNull() ?: 0L
            val fracStr = match.groupValues[3]
            val fracMs = when (fracStr.length) {
                0 -> 0L
                1 -> (fracStr.toLongOrNull() ?: 0L) * 100L
                2 -> (fracStr.toLongOrNull() ?: 0L) * 10L
                else -> (fracStr.take(3).toLongOrNull() ?: 0L)
            }
            val text = match.groupValues[4].trim()
            if (text.isNotEmpty()) {
                result.add(LyricLine((min * 60L + sec) * 1000L + fracMs, text))
            }
        }
        return result.sortedBy { it.timeMs }
    }

    fun parsePlain(plain: String, durationMs: Long): List<LyricLine> {
        val lines = plain.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.isEmpty()) return emptyList()
        val step = (durationMs.coerceAtLeast(30_000L) / lines.size).coerceAtLeast(2_000L)
        return lines.mapIndexed { idx, text -> LyricLine(idx * step, text) }
    }
}
