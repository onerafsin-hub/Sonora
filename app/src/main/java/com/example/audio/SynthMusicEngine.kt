package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.math.tanh

/**
 * Real-time stereo PCM music synthesizer with a 5-band biquad EQ,
 * bass boost shelf, stereo spatial delay line, speed control, and live visualizer output.
 */
class SynthMusicEngine(
    private val onPositionChanged: (positionMs: Long, levels: List<Float>) -> Unit,
    private val onTrackCompleted: () -> Unit,
) {
    private val sampleRate = 22_050
    private val blockSize = 512

    @Volatile private var running = false
    @Volatile private var paused = true
    @Volatile private var preset = 0
    @Volatile private var bpm = 90
    @Volatile private var durationMs = 190_000L
    @Volatile private var positionSamples = 0L
    @Volatile private var speed = 1.0f
    @Volatile private var masterGain = 1.0f
    @Volatile private var bassBoost = 0.25f
    @Volatile private var spatialWarmth = 0.35f
    @Volatile private var eqBandsDb = FloatArray(5)
    @Volatile private var eqDirty = true

    private var workerThread: Thread? = null
    private val eqLeft = Array(5) { Biquad() }
    private val eqRight = Array(5) { Biquad() }
    private val eqFreqs = doubleArrayOf(60.0, 230.0, 910.0, 3600.0, 9000.0)

    private val delaySamples = (sampleRate * 0.145).toInt()
    private val delayL = FloatArray(delaySamples)
    private val delayR = FloatArray(delaySamples)
    private var delayPos = 0

    // Chord progressions in MIDI notes (4 chords per track)
    private val progressions = arrayOf(
        // 0: Lo-Fi (Fmaj7 - Em7 - Dm7 - Cmaj7)
        arrayOf(intArrayOf(53, 57, 60, 64), intArrayOf(52, 55, 59, 62), intArrayOf(50, 53, 57, 60), intArrayOf(48, 52, 55, 59)),
        // 1: Synthwave (Am - F - C - G)
        arrayOf(intArrayOf(45, 52, 57, 60), intArrayOf(41, 48, 53, 57), intArrayOf(48, 55, 60, 64), intArrayOf(43, 50, 55, 59)),
        // 2: Acoustic (G - Em - C - D)
        arrayOf(intArrayOf(43, 50, 55, 59), intArrayOf(40, 47, 52, 55), intArrayOf(48, 55, 60, 64), intArrayOf(50, 54, 57, 62)),
        // 3: Ambient Ocean (Dm9 - Bbmaj7 - Fmaj7 - C)
        arrayOf(intArrayOf(50, 57, 60, 64), intArrayOf(46, 53, 57, 62), intArrayOf(41, 48, 52, 57), intArrayOf(48, 55, 60, 64)),
        // 4: Focus Minimal (Cmaj9 - Am9 - Fmaj7 - G6)
        arrayOf(intArrayOf(48, 55, 59, 62), intArrayOf(45, 52, 55, 59), intArrayOf(41, 48, 52, 57), intArrayOf(43, 50, 52, 59)),
        // 5: Night Jazz (Dm7 - G13 - Cmaj9 - A7)
        arrayOf(intArrayOf(50, 53, 57, 60), intArrayOf(43, 53, 59, 64), intArrayOf(48, 52, 55, 59), intArrayOf(45, 49, 55, 60)),
        // 6: Electronic Energy (Em - C - G - D)
        arrayOf(intArrayOf(40, 47, 52, 55), intArrayOf(48, 55, 60, 64), intArrayOf(43, 50, 55, 59), intArrayOf(50, 54, 57, 62)),
        // 7: Cinematic Orbit (Am - G - F - E)
        arrayOf(intArrayOf(45, 52, 57, 60), intArrayOf(43, 50, 55, 59), intArrayOf(41, 48, 53, 57), intArrayOf(40, 47, 52, 56)),
    )

    private fun midiToFreq(midi: Int): Double = 440.0 * 2.0.pow((midi - 69) / 12.0)

    fun configureEffects(bandsDb: List<Float>, bassBoostLevel: Float, warmthLevel: Float) {
        if (bandsDb.size == 5) {
            for (i in 0..4) {
                eqBandsDb[i] = bandsDb[i].coerceIn(-12f, 12f)
            }
            eqDirty = true
        }
        bassBoost = bassBoostLevel.coerceIn(0f, 1f)
        spatialWarmth = warmthLevel.coerceIn(0f, 1f)
    }

    fun setSpeed(value: Float) {
        speed = value.coerceIn(0.5f, 2.0f)
    }

    fun setMasterGain(value: Float) {
        masterGain = value.coerceIn(0f, 1.2f)
    }

    fun startTrack(presetId: Int, trackBpm: Int, trackDurationMs: Long, startPositionMs: Long = 0L) {
        preset = presetId.coerceIn(0, progressions.lastIndex)
        bpm = trackBpm.coerceIn(56, 150)
        durationMs = trackDurationMs.coerceAtLeast(10_000L)
        positionSamples = (startPositionMs * sampleRate) / 1000L
        delayL.fill(0f)
        delayR.fill(0f)
        delayPos = 0
        paused = false
        ensureThread()
    }

    fun resume() {
        paused = false
        ensureThread()
    }

    fun pause() {
        paused = true
    }

    fun seekTo(positionMs: Long) {
        positionSamples = ((positionMs.coerceIn(0L, durationMs)) * sampleRate) / 1000L
    }

    fun stop() {
        running = false
        paused = true
        workerThread?.interrupt()
        workerThread = null
    }

    private fun ensureThread() {
        if (running && workerThread?.isAlive == true) return
        running = true
        val thread = Thread {
            runAudioLoop()
        }.apply {
            name = "SonoraSynthThread"
            priority = Thread.MAX_PRIORITY - 1
            isDaemon = true
        }
        workerThread = thread
        thread.start()
    }

    private fun rebuildFilters() {
        for (i in 0..4) {
            val gain = eqBandsDb[i] + if (i == 0) bassBoost * 6.5f else if (i == 1) bassBoost * 3.0f else 0f
            val q = if (i == 0 || i == 4) 0.7 else 1.25
            eqLeft[i].setPeaking(eqFreqs[i], sampleRate.toDouble(), q, gain.toDouble())
            eqRight[i].setPeaking(eqFreqs[i], sampleRate.toDouble(), q, gain.toDouble())
        }
        eqDirty = false
    }

    private fun runAudioLoop() {
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_STEREO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(blockSize * 4)

        val audioTrack = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sampleRate)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_STEREO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        runCatching { audioTrack.play() }
        val pcm = ShortArray(blockSize * 2)
        val levels = FloatArray(24)
        var lastEmitSample = -1L
        var noiseSeed = 1337u

        try {
            while (running) {
                if (paused) {
                    Thread.sleep(24)
                    continue
                }
                if (eqDirty) rebuildFilters()

                val totalSamples = (durationMs * sampleRate) / 1000L
                val prog = progressions[preset]
                val secPerBeat = 60.0 / bpm
                val secPerBar = secPerBeat * 4.0
                val currentPreset = preset
                val currentGain = masterGain
                val warmth = spatialWarmth
                val spd = speed.toDouble()

                var energySum = 0.0
                var bassSum = 0.0
                var highSum = 0.0
                var prevL = 0.0

                for (i in 0 until blockSize) {
                    val t = (positionSamples.toDouble() / sampleRate)
                    val barIndex = (t / secPerBar).toInt()
                    val chord = prog[barIndex % prog.size]
                    val barPhase = (t % secPerBar) / secPerBar
                    val beatPhase = (t % secPerBeat) / secPerBeat
                    val stepPhase = (t % (secPerBeat / 2.0)) / (secPerBeat / 2.0)
                    val stepIdx = ((t / (secPerBeat / 2.0)).toInt()) % 8

                    // Gentle track intro/outro fade
                    val fadeIn = (t / 1.8).coerceIn(0.0, 1.0)
                    val remainingSec = ((totalSamples - positionSamples).toDouble() / sampleRate).coerceAtLeast(0.0)
                    val fadeOut = (remainingSec / 2.5).coerceIn(0.0, 1.0)
                    val envMaster = fadeIn * fadeOut

                    var dryL = 0.0
                    var dryR = 0.0

                    // Warm chord pad / electric piano layer
                    val chordEnv = when (currentPreset) {
                        0, 5 -> exp(-barPhase * 1.4) * (1.0 - exp(-barPhase * 45.0)) // Rhodes
                        3, 7 -> 0.55 + 0.45 * sin(barPhase * PI) // Slow ambient pad
                        else -> 0.65 * (0.4 + 0.6 * exp(-barPhase * 0.9))
                    }
                    for (n in chord.indices) {
                        val freq = midiToFreq(chord[n])
                        val detune = if (n % 2 == 0) 1.002 else 0.998
                        val waveL = sin(2.0 * PI * freq * t) + 0.28 * sin(2.0 * PI * freq * 2.0 * t)
                        val waveR = sin(2.0 * PI * freq * detune * t) + 0.24 * sin(2.0 * PI * freq * 2.0 * t + 0.4)
                        val voiceGain = if (n == 0) 0.16 else 0.09
                        dryL += waveL * voiceGain * chordEnv
                        dryR += waveR * voiceGain * chordEnv
                    }

                    // Sub bass / groovy bassline
                    val rootFreq = midiToFreq(chord[0] - 12)
                    val bassEnv = when (currentPreset) {
                        1, 6 -> 0.4 + 0.6 * exp(-stepPhase * 3.8)
                        0, 5 -> 0.55 + 0.45 * exp(-beatPhase * 2.2)
                        else -> 0.7
                    }
                    val bassSig = tanh(sin(2.0 * PI * rootFreq * t) * 1.4) * 0.22 * bassEnv
                    dryL += bassSig
                    dryR += bassSig

                    // Arpeggio / melodic motif
                    val arpNote = chord[(stepIdx + barIndex) % chord.size] + if (stepIdx % 4 == 3) 12 else 0
                    val arpFreq = midiToFreq(arpNote)
                    val arpEnv = exp(-stepPhase * when (currentPreset) {
                        2 -> 5.2
                        4 -> 6.5
                        1, 6 -> 4.6
                        else -> 7.0
                    })
                    val arpPan = if (stepIdx % 2 == 0) 0.7 else 0.35
                    val arpGain = when (currentPreset) {
                        1, 2, 4, 6 -> 0.16
                        0, 5 -> 0.10
                        else -> 0.07
                    }
                    val arpWave = sin(2.0 * PI * arpFreq * t) + 0.35 * sin(2.0 * PI * arpFreq * 2.0 * t) * exp(-stepPhase * 8.0)
                    dryL += arpWave * arpEnv * arpGain * (1.0 - arpPan * 0.4)
                    dryR += arpWave * arpEnv * arpGain * (0.6 + arpPan * 0.4)

                    // Soft rhythmic percussion for groove presets
                    noiseSeed = noiseSeed * 1664525u + 1013904223u
                    val whiteNoise = ((noiseSeed shr 9).toDouble() / (1u shl 23).toDouble()) * 2.0 - 1.0
                    val beatNum = (t / secPerBeat).toInt() % 4
                    if (currentPreset in intArrayOf(0, 1, 5, 6)) {
                        // Kick on 0 & 2 (or every beat for electronic)
                        val kickActive = if (currentPreset == 6 || currentPreset == 1) true else (beatNum == 0 || beatNum == 2)
                        if (kickActive && beatPhase < 0.25) {
                            val kEnv = exp(-beatPhase * 18.0)
                            val kFreq = 52.0 + 95.0 * exp(-beatPhase * 28.0)
                            val kick = sin(2.0 * PI * kFreq * beatPhase * secPerBeat) * kEnv * 0.30
                            dryL += kick
                            dryR += kick
                        }
                        // Soft hi-hat on off-beats
                        val hatEnv = exp(-stepPhase * 24.0) * 0.032
                        if (stepIdx % 2 == 1) {
                            dryL += whiteNoise * hatEnv * 0.85
                            dryR += whiteNoise * hatEnv
                        }
                    } else if (currentPreset == 0) {
                        // Subtle vinyl dust
                        dryL += whiteNoise * 0.006
                        dryR += whiteNoise * 0.006
                    }

                    // Stereo spatial feedback delay (warmth)
                    val dl = delayL[delayPos]
                    val dr = delayR[delayPos]
                    var outL = (dryL + dr * warmth * 0.38).toFloat()
                    var outR = (dryR + dl * warmth * 0.38).toFloat()
                    delayL[delayPos] = (dryL.toFloat() * 0.55f + dl * 0.32f * warmth)
                    delayR[delayPos] = (dryR.toFloat() * 0.55f + dr * 0.32f * warmth)
                    delayPos = (delayPos + 1) % delaySamples

                    // 5-band biquad EQ chain
                    for (b in 0..4) {
                        outL = eqLeft[b].process(outL)
                        outR = eqRight[b].process(outR)
                    }

                    // Soft limiter + master gain
                    val finalL = tanh((outL * currentGain * envMaster).toDouble() * 1.1).toFloat()
                    val finalR = tanh((outR * currentGain * envMaster).toDouble() * 1.1).toFloat()

                    pcm[i * 2] = (finalL * 32767f).toInt().coerceIn(-32768, 32767).toShort()
                    pcm[i * 2 + 1] = (finalR * 32767f).toInt().coerceIn(-32768, 32767).toShort()

                    energySum += (finalL * finalL + finalR * finalR) * 0.5
                    bassSum += abs(bassSig)
                    highSum += abs(finalL - prevL)
                    prevL = finalL.toDouble()

                    positionSamples += if (spd == 1.0) 1L else if (i % 2 == 0) (spd * 2.0).toLong().coerceAtLeast(1L) else 0L
                    if (spd > 0.5 && spd < 1.0 && i % 3 == 0) {
                        // Gentle slow-down pacing approximation
                    }
                }

                // Smooth progress update even at custom speeds
                if (spd != 1.0 && spd < 1.0) {
                    positionSamples = (positionSamples - (blockSize * (1.0 - spd) * 0.2).toLong()).coerceAtLeast(0L)
                }

                runCatching { audioTrack.write(pcm, 0, pcm.size) }

                if (positionSamples >= totalSamples) {
                    paused = true
                    onTrackCompleted()
                    continue
                }

                if (positionSamples - lastEmitSample >= sampleRate / 18) {
                    lastEmitSample = positionSamples
                    val rms = sqrt(energySum / blockSize).toFloat().coerceIn(0f, 1f)
                    val bassEnv = (bassSum / blockSize).toFloat().coerceIn(0f, 1f)
                    val highEnv = (highSum / blockSize).toFloat().coerceIn(0f, 1f)
                    val phase = (positionSamples.toDouble() / sampleRate)
                    for (k in levels.indices) {
                        val bandPos = k.toFloat() / levels.lastIndex
                        val shape = if (bandPos < 0.35f) bassEnv * 2.1f + rms * 0.6f
                        else if (bandPos < 0.7f) rms * 1.45f
                        else highEnv * 2.4f + rms * 0.5f
                        val wobble = 0.65f + 0.35f * sin(phase * (3.2 + k * 0.55) + k * 0.8).toFloat()
                        val target = (shape * wobble).coerceIn(0.08f, 1.0f)
                        levels[k] = levels[k] * 0.55f + target * 0.45f
                    }
                    val posMs = (positionSamples * 1000L) / sampleRate
                    onPositionChanged(posMs, levels.toList())
                }
            }
        } catch (_: InterruptedException) {
            // Normal stop
        } finally {
            runCatching { audioTrack.stop() }
            runCatching { audioTrack.release() }
        }
    }

    private class Biquad {
        private var b0 = 1.0
        private var b1 = 0.0
        private var b2 = 0.0
        private var a1 = 0.0
        private var a2 = 0.0
        private var x1 = 0.0
        private var x2 = 0.0
        private var y1 = 0.0
        private var y2 = 0.0

        fun setPeaking(freq: Double, sampleRate: Double, q: Double, gainDb: Double) {
            val a = 10.0.pow(gainDb / 40.0)
            val w0 = 2.0 * PI * (freq.coerceIn(20.0, sampleRate * 0.45)) / sampleRate
            val sinW = sin(w0)
            val cosW = cos(w0)
            val alpha = sinW / (2.0 * q)
            val norm = 1.0 + alpha / a
            b0 = (1.0 + alpha * a) / norm
            b1 = (-2.0 * cosW) / norm
            b2 = (1.0 - alpha * a) / norm
            a1 = (-2.0 * cosW) / norm
            a2 = (1.0 - alpha / a) / norm
        }

        fun process(input: Float): Float {
            val x = input.toDouble()
            val y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2
            x2 = x1
            x1 = x
            y2 = y1
            y1 = y
            return y.toFloat()
        }
    }
}
