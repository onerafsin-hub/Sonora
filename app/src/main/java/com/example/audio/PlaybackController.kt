package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.PlaybackParams
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.net.Uri
import android.os.Build
import com.example.data.model.PlaybackState
import com.example.data.model.RepeatMode
import com.example.data.model.SleepTimerOption
import com.example.data.model.Track
import com.example.data.model.UserSettings
import com.example.data.repository.MusicRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.math.sin

class PlaybackController(
    private val context: Context,
    private val repository: MusicRepository,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private val _state = MutableStateFlow(PlaybackState())
    val state: StateFlow<PlaybackState> = _state.asStateFlow()

    private var mediaPlayer: MediaPlayer? = null
    private var sysEqualizer: Equalizer? = null
    private var sysBassBoost: BassBoost? = null
    private var localPollJob: Job? = null
    private var sleepTimerJob: Job? = null
    private var listeningTickAccumulator = 0
    private var lastSettings = UserSettings()

    private val synthEngine = SynthMusicEngine(
        onPositionChanged = { posMs, levels ->
            _state.update {
                val track = it.currentTrack
                if (track != null && !track.isLocalFile && !track.isOnlineTrack) {
                    it.copy(positionMs = posMs, visualizerLevels = levels)
                } else it
            }
        },
        onTrackCompleted = {
            scope.launch { handleTrackCompleted() }
        }
    )

    init {
        scope.launch {
            repository.settingsFlow.collect { settings ->
                lastSettings = settings
                applyEffects(settings)
            }
        }
        startListeningStatsTicker()
    }

    private fun startListeningStatsTicker() {
        scope.launch {
            while (true) {
                delay(1000L)
                val current = _state.value
                if (current.isPlaying && current.currentTrack != null) {
                    listeningTickAccumulator++
                    if (listeningTickAccumulator >= 10) {
                        val trackId = current.currentTrack.id
                        listeningTickAccumulator = 0
                        repository.recordListeningSeconds(trackId, 10)
                    }
                }
            }
        }
    }

    fun syncTrackMetadata(tracks: List<Track>) {
        val byId = tracks.associateBy { it.id }
        _state.update { st ->
            val updatedQueue = st.queue.map { byId[it.id] ?: it }
            val updatedCurrent = st.currentTrack?.let { byId[it.id] ?: it }
            st.copy(
                currentTrack = updatedCurrent,
                queue = updatedQueue,
                currentIndex = if (updatedCurrent != null) {
                    updatedQueue.indexOfFirst { it.id == updatedCurrent.id }
                } else -1
            )
        }
    }

    fun playTrack(track: Track, newQueue: List<Track>? = null) {
        val targetQueue = newQueue?.takeIf { it.isNotEmpty() } ?: _state.value.queue.ifEmpty { listOf(track) }
        val index = targetQueue.indexOfFirst { it.id == track.id }.coerceAtLeast(0)
        startPlayback(track, targetQueue, index, startPosMs = 0L)
    }

    fun playPlaylist(tracks: List<Track>, shuffle: Boolean = false) {
        if (tracks.isEmpty()) return
        val queue = if (shuffle) tracks.shuffled() else tracks
        _state.update { it.copy(isShuffle = shuffle) }
        startPlayback(queue.first(), queue, 0, startPosMs = 0L)
    }

    private fun startPlayback(track: Track, queue: List<Track>, index: Int, startPosMs: Long) {
        releaseMediaPlayer()
        synthEngine.pause()

        _state.update {
            it.copy(
                currentTrack = track,
                queue = queue,
                currentIndex = index,
                isPlaying = true,
                positionMs = startPosMs,
                durationMs = track.durationMs,
                errorMessage = null,
            )
        }

        scope.launch { repository.recordPlayed(track) }

        when {
            track.downloadedFilePath != null && java.io.File(track.downloadedFilePath).exists() -> {
                playMediaSource(track, filePath = track.downloadedFilePath, startPosMs = startPosMs)
            }
            track.isLocalFile && track.localUri != null -> {
                playMediaSource(track, contentUri = track.localUri, startPosMs = startPosMs)
            }
            track.isOnlineTrack && track.streamUrl != null -> {
                playMediaSource(track, streamUrl = track.streamUrl, startPosMs = startPosMs)
            }
            else -> {
                synthEngine.configureEffects(lastSettings.eqBandsDb, lastSettings.bassBoost, lastSettings.spatialWarmth)
                synthEngine.setSpeed(_state.value.playbackSpeed)
                synthEngine.setMasterGain(1.0f)
                synthEngine.startTrack(track.synthPreset, track.bpm, track.durationMs, startPosMs)
            }
        }

        PlaybackService.sync(context, true)
    }

    private fun playMediaSource(
        track: Track,
        contentUri: String? = null,
        streamUrl: String? = null,
        filePath: String? = null,
        startPosMs: Long = 0L,
    ) {
        runCatching {
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                when {
                    filePath != null -> setDataSource(filePath)
                    contentUri != null -> setDataSource(context, Uri.parse(contentUri))
                    streamUrl != null -> setDataSource(streamUrl)
                    else -> error("Geçersiz ses kaynağı")
                }
                setOnPreparedListener { player ->
                    runCatching {
                        attachSystemAudioEffects(player.audioSessionId)
                        if (startPosMs > 0L) player.seekTo(startPosMs.toInt())
                        applySpeedToMediaPlayer(player, _state.value.playbackSpeed)
                        player.start()
                        _state.update {
                            it.copy(
                                isPlaying = true,
                                durationMs = player.duration.toLong().takeIf { d -> d > 0L } ?: track.durationMs
                            )
                        }
                        startLocalPolling()
                    }
                }
                setOnCompletionListener {
                    scope.launch { handleTrackCompleted() }
                }
                setOnErrorListener { _, _, _ ->
                    _state.update {
                        it.copy(
                            isPlaying = false,
                            errorMessage = if (streamUrl != null)
                                "Çevrimiçi akış açılamadı. İnternet bağlantınızı kontrol edin."
                            else "Bu ses dosyası oynatılamadı."
                        )
                    }
                    true
                }
                prepareAsync()
            }
            mediaPlayer = mp
        }.onFailure {
            _state.update {
                it.copy(
                    isPlaying = false,
                    errorMessage = "Ses kaynağı yüklenemedi."
                )
            }
        }
    }

    private fun attachSystemAudioEffects(sessionId: Int) {
        runCatching {
            sysEqualizer?.release()
            sysBassBoost?.release()
            sysEqualizer = Equalizer(0, sessionId).apply { enabled = true }
            sysBassBoost = BassBoost(0, sessionId).apply { enabled = true }
            applyEffects(lastSettings)
        }
    }

    private fun startLocalPolling() {
        localPollJob?.cancel()
        localPollJob = scope.launch {
            var tick = 0
            while (mediaPlayer != null) {
                val mp = mediaPlayer ?: break
                val playing = runCatching { mp.isPlaying }.getOrDefault(false)
                if (playing) {
                    val pos = runCatching { mp.currentPosition.toLong() }.getOrDefault(0L)
                    tick++
                    val levels = List(24) { idx ->
                        val wave = sin(tick * 0.42 + idx * 0.55) * 0.32 + 0.52
                        wave.toFloat().coerceIn(0.12f, 0.96f)
                    }
                    _state.update { it.copy(positionMs = pos, visualizerLevels = levels) }
                }
                delay(120L)
            }
        }
    }

    fun togglePlayPause() {
        val current = _state.value
        val track = current.currentTrack ?: return
        if (current.isPlaying) {
            pause()
        } else {
            val usesMediaPlayer = track.isLocalFile || track.isOnlineTrack || track.downloadedFilePath != null
            if (usesMediaPlayer) {
                if (mediaPlayer != null) {
                    runCatching { mediaPlayer?.start() }
                    _state.update { it.copy(isPlaying = true) }
                    PlaybackService.sync(context, true)
                } else {
                    startPlayback(track, current.queue, current.currentIndex.coerceAtLeast(0), current.positionMs)
                }
            } else {
                synthEngine.resume()
                _state.update { it.copy(isPlaying = true) }
                PlaybackService.sync(context, true)
            }
        }
    }

    fun pause() {
        synthEngine.pause()
        runCatching {
            if (mediaPlayer?.isPlaying == true) mediaPlayer?.pause()
        }
        _state.update {
            it.copy(
                isPlaying = false,
                visualizerLevels = List(24) { 0.08f }
            )
        }
        PlaybackService.sync(context, false)
    }

    fun seekTo(positionMs: Long) {
        val current = _state.value
        val track = current.currentTrack
        val clamped = positionMs.coerceIn(0L, current.durationMs.coerceAtLeast(1L))
        val usesMediaPlayer = track != null && (track.isLocalFile || track.isOnlineTrack || track.downloadedFilePath != null)
        if (usesMediaPlayer) {
            runCatching { mediaPlayer?.seekTo(clamped.toInt()) }
        } else {
            synthEngine.seekTo(clamped)
        }
        _state.update { it.copy(positionMs = clamped) }
    }

    fun skipNext() {
        val current = _state.value
        if (current.queue.isEmpty()) return
        val nextIndex = if (current.isShuffle && current.queue.size > 1) {
            val candidates = current.queue.indices.filter { it != current.currentIndex }
            candidates.random()
        } else {
            (current.currentIndex + 1) % current.queue.size
        }
        startPlayback(current.queue[nextIndex], current.queue, nextIndex, 0L)
    }

    fun skipPrevious() {
        val current = _state.value
        if (current.queue.isEmpty()) return
        if (current.positionMs > 4_000L) {
            seekTo(0L)
            return
        }
        val prevIndex = if (current.currentIndex <= 0) current.queue.lastIndex else current.currentIndex - 1
        startPlayback(current.queue[prevIndex], current.queue, prevIndex, 0L)
    }

    private fun handleTrackCompleted() {
        val current = _state.value
        if (current.sleepAtEndOfTrack) {
            _state.update { it.copy(sleepAtEndOfTrack = false, sleepTimerRemainingSec = 0) }
            pause()
            return
        }
        when (current.repeatMode) {
            RepeatMode.ONE -> {
                val track = current.currentTrack ?: return
                startPlayback(track, current.queue, current.currentIndex.coerceAtLeast(0), 0L)
            }
            RepeatMode.ALL -> skipNext()
            RepeatMode.OFF -> {
                if (current.currentIndex < current.queue.lastIndex) {
                    skipNext()
                } else {
                    pause()
                    seekTo(0L)
                }
            }
        }
    }

    fun toggleShuffle() {
        _state.update { it.copy(isShuffle = !it.isShuffle) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.5f, 2.0f)
        synthEngine.setSpeed(clamped)
        mediaPlayer?.let { applySpeedToMediaPlayer(it, clamped) }
        _state.update { it.copy(playbackSpeed = clamped) }
    }

    private fun applySpeedToMediaPlayer(mp: MediaPlayer, speed: Float) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            runCatching {
                val params: PlaybackParams = mp.playbackParams
                params.speed = speed
                mp.playbackParams = params
            }
        }
    }

    fun addToQueue(track: Track, playNext: Boolean = false) {
        _state.update { st ->
            val mutable = st.queue.toMutableList()
            val existingIdx = mutable.indexOfFirst { it.id == track.id }
            if (existingIdx >= 0 && existingIdx != st.currentIndex) {
                mutable.removeAt(existingIdx)
            }
            val currentIdx = mutable.indexOfFirst { it.id == st.currentTrack?.id }
            if (mutable.isEmpty()) {
                mutable.add(track)
                return@update st.copy(queue = mutable, currentIndex = 0)
            }
            if (playNext && currentIdx >= 0) {
                val insertAt = (currentIdx + 1).coerceAtMost(mutable.size)
                if (mutable.none { it.id == track.id }) {
                    mutable.add(insertAt, track)
                }
            } else {
                if (mutable.none { it.id == track.id }) {
                    mutable.add(track)
                }
            }
            val newCurrentIdx = mutable.indexOfFirst { it.id == st.currentTrack?.id }
            st.copy(queue = mutable, currentIndex = newCurrentIdx)
        }
    }

    fun moveQueueItem(fromIndex: Int, toIndex: Int) {
        _state.update { st ->
            if (fromIndex !in st.queue.indices || toIndex !in st.queue.indices || fromIndex == toIndex) {
                return@update st
            }
            val mutable = st.queue.toMutableList()
            val item = mutable.removeAt(fromIndex)
            mutable.add(toIndex, item)
            val newCurrentIdx = mutable.indexOfFirst { it.id == st.currentTrack?.id }
            st.copy(queue = mutable, currentIndex = newCurrentIdx)
        }
    }

    fun removeFromQueue(index: Int) {
        _state.update { st ->
            if (index !in st.queue.indices || index == st.currentIndex) return@update st
            val mutable = st.queue.toMutableList()
            mutable.removeAt(index)
            val newCurrentIdx = mutable.indexOfFirst { it.id == st.currentTrack?.id }
            st.copy(queue = mutable, currentIndex = newCurrentIdx)
        }
    }

    fun clearUpcomingQueue() {
        _state.update { st ->
            val current = st.currentTrack ?: return@update st.copy(queue = emptyList(), currentIndex = -1)
            st.copy(queue = listOf(current), currentIndex = 0)
        }
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepTimerJob?.cancel()
        synthEngine.setMasterGain(1.0f)
        runCatching { mediaPlayer?.setVolume(1f, 1f) }
        when (option) {
            SleepTimerOption.OFF -> {
                _state.update { it.copy(sleepTimerRemainingSec = 0, sleepAtEndOfTrack = false) }
            }
            SleepTimerOption.END_OF_TRACK -> {
                _state.update { it.copy(sleepTimerRemainingSec = 0, sleepAtEndOfTrack = true) }
            }
            else -> {
                val totalSec = option.minutes * 60
                _state.update { it.copy(sleepTimerRemainingSec = totalSec, sleepAtEndOfTrack = false) }
                sleepTimerJob = scope.launch {
                    var remaining = totalSec
                    while (remaining > 0) {
                        delay(1000L)
                        remaining--
                        // Smooth fade-out during the last 10 seconds
                        if (remaining <= 10) {
                            val gain = (remaining / 10f).coerceIn(0f, 1f)
                            synthEngine.setMasterGain(gain)
                            runCatching { mediaPlayer?.setVolume(gain, gain) }
                        }
                        _state.update { it.copy(sleepTimerRemainingSec = remaining) }
                    }
                    pause()
                    synthEngine.setMasterGain(1.0f)
                    runCatching { mediaPlayer?.setVolume(1f, 1f) }
                }
            }
        }
    }

    fun simulateDownload(track: Track) {
        if (track.isDownloaded) {
            scope.launch { repository.removeTrackDownload(track) }
            return
        }
        _state.update { it.copy(isDownloadingIds = it.isDownloadingIds + track.id) }
        scope.launch {
            if (track.isOnlineTrack && track.streamUrl != null) {
                repository.downloadOnlineTrack(track)
                    .onFailure {
                        _state.update { st ->
                            st.copy(errorMessage = "Çevrimdışı indirme başarısız oldu. Bağlantınızı kontrol edin.")
                        }
                    }
            } else {
                delay(700L)
                repository.setTrackDownloaded(track, true)
            }
            _state.update { it.copy(isDownloadingIds = it.isDownloadingIds - track.id) }
        }
    }

    private fun applyEffects(settings: UserSettings) {
        synthEngine.configureEffects(settings.eqBandsDb, settings.bassBoost, settings.spatialWarmth)
        runCatching {
            sysEqualizer?.let { eq ->
                val bandCount = eq.numberOfBands.toInt()
                val minLevel = eq.bandLevelRange[0].toInt()
                val maxLevel = eq.bandLevelRange[1].toInt()
                for (i in 0 until bandCount.coerceAtMost(5)) {
                    val norm = (settings.eqBandsDb[i] / 12f).coerceIn(-1f, 1f)
                    val level = if (norm >= 0) (norm * maxLevel).toInt() else (-norm * minLevel).toInt()
                    eq.setBandLevel(i.toShort(), level.toShort())
                }
            }
            sysBassBoost?.setStrength((settings.bassBoost * 1000).toInt().coerceIn(0, 1000).toShort())
        }
    }

    fun dismissError() {
        _state.update { it.copy(errorMessage = null) }
    }

    private fun releaseMediaPlayer() {
        localPollJob?.cancel()
        localPollJob = null
        runCatching { sysEqualizer?.release() }
        sysEqualizer = null
        runCatching { sysBassBoost?.release() }
        sysBassBoost = null
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
    }

    fun release() {
        sleepTimerJob?.cancel()
        releaseMediaPlayer()
        synthEngine.stop()
    }
}
