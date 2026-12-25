package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.data.model.AppThemeMode
import com.example.data.model.AudioQuality
import com.example.data.model.EqualizerPreset
import com.example.data.model.UserSettings
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.sonoraDataStore: DataStore<Preferences> by preferencesDataStore(name = "sonora_settings")

class PreferencesManager(private val context: Context) {

    private object Keys {
        val AUDIO_QUALITY = stringPreferencesKey("audio_quality")
        val EQ_PRESET = stringPreferencesKey("eq_preset")
        val EQ_BANDS = stringPreferencesKey("eq_bands")
        val BASS_BOOST = floatPreferencesKey("bass_boost")
        val SPATIAL_WARMTH = floatPreferencesKey("spatial_warmth")
        val CROSSFADE_SEC = intPreferencesKey("crossfade_sec")
        val GAPLESS = booleanPreferencesKey("gapless")
        val OFFLINE_MODE = booleanPreferencesKey("offline_mode")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val RECENT_SEARCHES = stringPreferencesKey("recent_searches")
    }

    val settingsFlow: Flow<UserSettings> = context.sonoraDataStore.data.map { prefs ->
        val quality = prefs[Keys.AUDIO_QUALITY]?.let {
            runCatching { AudioQuality.valueOf(it) }.getOrNull()
        } ?: AudioQuality.LOSSLESS

        val eqPreset = prefs[Keys.EQ_PRESET]?.let {
            runCatching { EqualizerPreset.valueOf(it) }.getOrNull()
        } ?: EqualizerPreset.FLAT

        val eqBands = prefs[Keys.EQ_BANDS]?.split(",")
            ?.mapNotNull { it.toFloatOrNull() }
            ?.takeIf { it.size == 5 }
            ?: eqPreset.bandsDb

        val themeMode = prefs[Keys.THEME_MODE]?.let {
            runCatching { AppThemeMode.valueOf(it) }.getOrNull()
        } ?: AppThemeMode.DARK

        val recentSearches = prefs[Keys.RECENT_SEARCHES]
            ?.split("||")
            ?.map { it.trim() }
            ?.filter { it.isNotEmpty() }
            ?: emptyList()

        UserSettings(
            audioQuality = quality,
            eqPreset = eqPreset,
            eqBandsDb = eqBands,
            bassBoost = prefs[Keys.BASS_BOOST] ?: 0.25f,
            spatialWarmth = prefs[Keys.SPATIAL_WARMTH] ?: 0.35f,
            crossfadeSeconds = prefs[Keys.CROSSFADE_SEC] ?: 4,
            gaplessEnabled = prefs[Keys.GAPLESS] ?: true,
            offlineMode = prefs[Keys.OFFLINE_MODE] ?: false,
            themeMode = themeMode,
            recentSearches = recentSearches,
        )
    }

    suspend fun setAudioQuality(quality: AudioQuality) {
        context.sonoraDataStore.edit { it[Keys.AUDIO_QUALITY] = quality.name }
    }

    suspend fun setEqualizerPreset(preset: EqualizerPreset) {
        context.sonoraDataStore.edit { prefs ->
            prefs[Keys.EQ_PRESET] = preset.name
            if (preset != EqualizerPreset.CUSTOM) {
                prefs[Keys.EQ_BANDS] = preset.bandsDb.joinToString(",")
            }
        }
    }

    suspend fun setEqualizerBand(index: Int, db: Float) {
        context.sonoraDataStore.edit { prefs ->
            val current = prefs[Keys.EQ_BANDS]?.split(",")
                ?.mapNotNull { it.toFloatOrNull() }
                ?.takeIf { it.size == 5 }
                ?.toMutableList()
                ?: MutableList(5) { 0f }
            if (index in 0..4) {
                current[index] = db.coerceIn(-12f, 12f)
            }
            prefs[Keys.EQ_PRESET] = EqualizerPreset.CUSTOM.name
            prefs[Keys.EQ_BANDS] = current.joinToString(",")
        }
    }

    suspend fun setBassBoost(level: Float) {
        context.sonoraDataStore.edit { it[Keys.BASS_BOOST] = level.coerceIn(0f, 1f) }
    }

    suspend fun setSpatialWarmth(level: Float) {
        context.sonoraDataStore.edit { it[Keys.SPATIAL_WARMTH] = level.coerceIn(0f, 1f) }
    }

    suspend fun setCrossfadeSeconds(seconds: Int) {
        context.sonoraDataStore.edit { it[Keys.CROSSFADE_SEC] = seconds.coerceIn(0, 12) }
    }

    suspend fun setGaplessEnabled(enabled: Boolean) {
        context.sonoraDataStore.edit { it[Keys.GAPLESS] = enabled }
    }

    suspend fun setOfflineMode(enabled: Boolean) {
        context.sonoraDataStore.edit { it[Keys.OFFLINE_MODE] = enabled }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.sonoraDataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun addRecentSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.length < 2) return
        context.sonoraDataStore.edit { prefs ->
            val existing = prefs[Keys.RECENT_SEARCHES]
                ?.split("||")
                ?.map { it.trim() }
                ?.filter { it.isNotEmpty() && !it.equals(trimmed, ignoreCase = true) }
                ?: emptyList()
            val updated = (listOf(trimmed) + existing).take(8)
            prefs[Keys.RECENT_SEARCHES] = updated.joinToString("||")
        }
    }

    suspend fun clearRecentSearches() {
        context.sonoraDataStore.edit { it.remove(Keys.RECENT_SEARCHES) }
    }
}
