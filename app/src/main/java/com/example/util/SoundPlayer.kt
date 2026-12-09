package com.example.util

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.ToneGenerator
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.model.AudioSettings
import com.example.model.BgmTrack
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.TimeUnit
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

class SoundPlayer(private val context: Context) {

    @Volatile
    var sfxEnabled: Boolean = true
    @Volatile
    var sfxVolume: Float = 0.8f
    @Volatile
    var bgmEnabled: Boolean = true
    @Volatile
    var bgmVolume: Float = 0.5f
    @Volatile
    var vibrationEnabled: Boolean = true
    @Volatile
    var bgmTrackId: String = BgmTrack.SUNNY_ISLAND.id

    private val audioExecutor = Executors.newCachedThreadPool()
    private val releaseScheduler = Executors.newSingleThreadScheduledExecutor()
    private val bgmLock = Any()
    private val trackCache = ConcurrentHashMap<String, ShortArray>()

    @Volatile
    private var bgmTrack: AudioTrack? = null
    @Volatile
    private var isBgmRunning = false
    @Volatile
    private var isReleased = false

    private var toneGenerator: ToneGenerator? = null
    private val vibrator: Vibrator? by lazy {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vibratorManager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            vibratorManager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
    }

    init {
        try {
            toneGenerator = ToneGenerator(AudioManager.STREAM_MUSIC, (sfxVolume * 100).toInt())
        } catch (_: Exception) {}
    }

    fun updateSettings(settings: AudioSettings) {
        val prevBgmEnabled = this.bgmEnabled
        val prevTrackId = this.bgmTrackId
        this.sfxEnabled = settings.sfxEnabled
        this.sfxVolume = settings.sfxVolume.coerceIn(0f, 1f)
        this.bgmEnabled = settings.bgmEnabled
        this.bgmVolume = settings.bgmVolume.coerceIn(0f, 1f)
        this.vibrationEnabled = settings.vibrationEnabled
        this.bgmTrackId = BgmTrack.fromId(settings.bgmTrackId).id

        if (!bgmEnabled && prevBgmEnabled) {
            stopBgm()
        } else if (bgmEnabled && !prevBgmEnabled) {
            startBgm()
        } else if (bgmEnabled && prevTrackId != this.bgmTrackId) {
            stopBgm()
            startBgm()
        }
    }

    private fun runAudioTask(block: () -> Unit) {
        if (isReleased || audioExecutor.isShutdown) return
        try {
            audioExecutor.execute(block)
        } catch (_: RejectedExecutionException) {}
    }

    fun playCorrect() {
        if (!sfxEnabled) return
        vibrate(45)
        runAudioTask {
            val notes = listOf(523.25, 659.25, 783.99, 1046.50)
            playArpeggio(notes, 85, sfxVolume)
        }
    }

    fun playVictory() {
        if (!sfxEnabled) return
        vibrate(180)
        runAudioTask {
            val notes = listOf(392.00, 523.25, 659.25, 783.99, 880.00, 1046.50)
            playArpeggio(notes, 110, sfxVolume * 1.1f)
        }
    }

    fun playChestOpen() {
        if (!sfxEnabled) return
        vibrate(120)
        runAudioTask {
            val notes = listOf(587.33, 783.99, 987.77, 1174.66)
            playArpeggio(notes, 90, sfxVolume)
        }
    }

    fun playHint() {
        if (!sfxEnabled) return
        vibrate(35)
        runAudioTask {
            val notes = listOf(659.25, 880.00, 1174.66)
            playArpeggio(notes, 75, sfxVolume * 0.9f)
        }
    }

    fun playWrong() {
        if (!sfxEnabled) return
        vibrate(100)
        runAudioTask {
            val notes = listOf(261.63, 220.00)
            playArpeggio(notes, 120, sfxVolume * 0.7f)
        }
    }

    fun playStarDing(starIndex: Int) {
        if (!sfxEnabled) return
        vibrate(40)
        runAudioTask {
            val baseFreq = when (starIndex) {
                1 -> 523.25
                2 -> 659.25
                else -> 783.99
            }
            playToneWave(baseFreq, 180, sfxVolume)
        }
    }

    fun startBgm() {
        synchronized(bgmLock) {
            if (isReleased || !bgmEnabled || isBgmRunning) return
            isBgmRunning = true
        }
        val targetTrack = BgmTrack.fromId(bgmTrackId)
        runAudioTask {
            runBgmLoop(targetTrack)
        }
    }

    fun stopBgm() {
        synchronized(bgmLock) {
            isBgmRunning = false
            val track = bgmTrack
            bgmTrack = null
            try {
                track?.pause()
                track?.flush()
                track?.stop()
                track?.release()
            } catch (_: Exception) {}
        }
    }

    private fun getOrSynthesizeBgm(track: BgmTrack, sampleRate: Int): ShortArray {
        return trackCache.getOrPut(track.id) {
            synthesizeBgmTrack(track, sampleRate)
        }
    }

    /**
     * Multi-voice polyphonic BGM synthesizer (Lead + Chord Arpeggio/Pad + Bass + Soft Groove)
     */
    fun synthesizeBgmTrack(track: BgmTrack, sampleRate: Int = 22050): ShortArray {
        // 32 steps (8 bars in 4/4 eighth-feel or 4 bars in sixteenth/eighth)
        val stepSeconds = 30.0 / track.bpm.toDouble() // 1 eighth note per step
        val stepSamples = (sampleRate * stepSeconds).toInt()
        val totalSteps = 32
        val totalSamples = stepSamples * totalSteps
        val mix = DoubleArray(totalSamples)

        // Note frequencies helper
        val c4 = 261.63; val d4 = 293.66; val e4 = 329.63; val f4 = 349.23
        val g4 = 392.00; val a4 = 440.00; val b4 = 493.88
        val c5 = 523.25; val d5 = 587.33; val e5 = 659.25; val f5 = 698.46
        val g5 = 783.99; val a5 = 880.00
        val c3 = 130.81; val d3 = 146.83; val e3 = 164.81; val f3 = 174.61
        val g3 = 196.00; val a3 = 220.00

        // Track-specific melodies (32 steps, 0.0 = rest/sustain) & 4-bar chords (8 steps per bar)
        val melody: DoubleArray
        val bassRoots: DoubleArray // 4 bars -> 4 roots
        val chords: Array<DoubleArray> // 4 bars -> triad frequencies
        val hasPercussion: Boolean

        when (track) {
            BgmTrack.SUNNY_ISLAND -> {
                // Bright C major island marimba melody (I - V - vi - IV)
                melody = doubleArrayOf(
                    e5, 0.0, g5, e5, c5, 0.0, d5, e5,
                    d5, 0.0, g4, b4, d5, 0.0, c5, b4,
                    c5, 0.0, e5, a4, c5, 0.0, e5, d5,
                    f5, e5, d5, c5, b4, 0.0, g4, 0.0
                )
                bassRoots = doubleArrayOf(c3, g3 / 2.0, a3 / 2.0, f3 / 2.0)
                chords = arrayOf(
                    doubleArrayOf(c4, e4, g4),
                    doubleArrayOf(g3, b4 / 2.0, d4),
                    doubleArrayOf(a3, c4, e4),
                    doubleArrayOf(f3, a3, c4)
                )
                hasPercussion = true
            }
            BgmTrack.STARRY_STUDY -> {
                // Gentle music-box waltz-like lullaby in F/C dreamy pentatonic
                melody = doubleArrayOf(
                    c5, 0.0, e5, 0.0, g5, 0.0, e5, 0.0,
                    d5, 0.0, f5, 0.0, a4, 0.0, d5, 0.0,
                    e5, 0.0, g5, 0.0, c5, 0.0, e5, 0.0,
                    d5, 0.0, c5, 0.0, g4, 0.0, 0.0, 0.0
                )
                bassRoots = doubleArrayOf(c3, d3, a3 / 2.0, g3 / 2.0)
                chords = arrayOf(
                    doubleArrayOf(c4, e4, g4),
                    doubleArrayOf(d4, f4, a4),
                    doubleArrayOf(a3, c4, e4),
                    doubleArrayOf(g3, d4, g4)
                )
                hasPercussion = false
            }
            BgmTrack.FOREST_ADVENTURE -> {
                // Playful bouncy adventure theme
                melody = doubleArrayOf(
                    g4, c5, e5, c5, g5, 0.0, e5, 0.0,
                    f5, e5, d5, c5, d5, 0.0, g4, 0.0,
                    a4, c5, e5, a5, g5, 0.0, e5, c5,
                    d5, e5, f5, d5, c5, 0.0, 0.0, 0.0
                )
                bassRoots = doubleArrayOf(c3, f3 / 2.0, a3 / 2.0, g3 / 2.0)
                chords = arrayOf(
                    doubleArrayOf(c4, e4, g4),
                    doubleArrayOf(f3, a3, c4),
                    doubleArrayOf(a3, c4, e4),
                    doubleArrayOf(g3, b4 / 2.0, d4)
                )
                hasPercussion = true
            }
            BgmTrack.CLASSICAL_STUDY -> {
                // Chinese pentatonic academy flute melody (Gong-Shang-Jue-Zhi-Yu: C-D-E-G-A)
                melody = doubleArrayOf(
                    e5, 0.0, d5, e5, g5, 0.0, e5, d5,
                    c5, 0.0, d5, 0.0, a4, 0.0, g4, 0.0,
                    a4, c5, d5, e5, g5, 0.0, a5, 0.0,
                    g5, e5, d5, c5, d5, 0.0, c5, 0.0
                )
                bassRoots = doubleArrayOf(c3, g3 / 2.0, a3 / 2.0, c3)
                chords = arrayOf(
                    doubleArrayOf(c4, g4),
                    doubleArrayOf(d4, a4),
                    doubleArrayOf(a3, e4),
                    doubleArrayOf(g3, d4)
                )
                hasPercussion = false
            }
            BgmTrack.ARCADE_BLITZ -> {
                // Energetic chiptune arpeggio race theme
                melody = doubleArrayOf(
                    c5, e5, g5, c5, e5, g5, a5, g5,
                    f5, d5, b4, d5, g5, f5, e5, d5,
                    e5, c5, a4, c5, e5, g5, f5, e5,
                    d5, f5, e5, d5, c5, 0.0, g4, 0.0
                )
                bassRoots = doubleArrayOf(c3, g3 / 2.0, a3 / 2.0, g3 / 2.0)
                chords = arrayOf(
                    doubleArrayOf(c4, e4, g4),
                    doubleArrayOf(g3, b4 / 2.0, d4),
                    doubleArrayOf(a3, c4, e4),
                    doubleArrayOf(f3, a3, d4)
                )
                hasPercussion = true
            }
        }

        // Render Lead Melody + Arpeggio Harmony + Bass + Subtle Percussion
        for (step in 0 until totalSteps) {
            val barIdx = step / 8
            val barStep = step % 8
            val startSample = step * stepSamples
            val freq = melody[step]
            val chord = chords[barIdx]
            val bassFreq = bassRoots[barIdx]
            val arpFreq = chord[step % chord.size]

            for (j in 0 until stepSamples) {
                val sampleIdx = startSample + j
                val t = sampleIdx.toDouble() / sampleRate
                val localProgress = j.toDouble() / stepSamples

                var voice = 0.0

                // 1. Lead voice with distinct timbre per track
                if (freq > 0.0) {
                    val leadEnv = when (track) {
                        BgmTrack.STARRY_STUDY -> exp(-3.5 * localProgress)
                        BgmTrack.CLASSICAL_STUDY -> {
                            val attack = (localProgress / 0.12).coerceAtMost(1.0)
                            val release = ((1.0 - localProgress) / 0.18).coerceAtMost(1.0)
                            attack * release
                        }
                        BgmTrack.ARCADE_BLITZ -> (1.0 - localProgress * 0.7)
                        else -> (1.0 - localProgress) * (1.0 - localProgress * 0.5)
                    }
                    val leadWave = when (track) {
                        BgmTrack.SUNNY_ISLAND ->
                            sin(2 * PI * freq * t) * 0.72 + sin(4 * PI * freq * t) * 0.20 + sin(6 * PI * freq * t) * 0.08
                        BgmTrack.STARRY_STUDY ->
                            sin(2 * PI * freq * t) * 0.82 + sin(4 * PI * freq * t) * 0.14 + sin(8 * PI * freq * t) * 0.04
                        BgmTrack.FOREST_ADVENTURE ->
                            sin(2 * PI * freq * t) * 0.68 + sin(4 * PI * freq * t) * 0.24 + sin(6 * PI * freq * t) * 0.08
                        BgmTrack.CLASSICAL_STUDY -> {
                            val vibrato = sin(2 * PI * 5.2 * t) * 0.004 * freq
                            sin(2 * PI * (freq + vibrato) * t) * 0.78 + sin(6 * PI * freq * t) * 0.14 + sin(10 * PI * freq * t) * 0.08
                        }
                        BgmTrack.ARCADE_BLITZ -> {
                            // Soft triangle + subtle square harmonic for cheerful chiptune feel
                            val s1 = sin(2 * PI * freq * t)
                            val s3 = sin(6 * PI * freq * t) / 3.0
                            val s5 = sin(10 * PI * freq * t) / 5.0
                            (s1 + s3 * 0.45 + s5 * 0.25) * 0.78
                        }
                    }
                    voice += leadWave * leadEnv * 0.46
                }

                // 2. Soft chord arpeggio accompaniment
                val arpEnv = exp(-4.0 * localProgress)
                val arpWave = sin(2 * PI * arpFreq * t) * 0.85 + sin(4 * PI * arpFreq * t) * 0.15
                voice += arpWave * arpEnv * 0.22

                // 3. Warm sustained chord pad on bar starts & mid-bars (soft background glue)
                var padSum = 0.0
                for (cf in chord) {
                    padSum += sin(2 * PI * cf * t)
                }
                voice += (padSum / chord.size) * 0.10

                // 4. Bass pulse on beats (steps 0, 2, 4, 6)
                if (barStep % 2 == 0) {
                    val bassEnv = exp(-3.2 * localProgress)
                    val bassWave = sin(2 * PI * bassFreq * t) * 0.8 + sin(4 * PI * bassFreq * t) * 0.2
                    voice += bassWave * bassEnv * 0.26
                }

                // 5. Light soft rhythmic tick / shaker on upbeat tracks
                if (hasPercussion && localProgress < 0.18) {
                    val isKick = (barStep == 0 || barStep == 4)
                    val percEnv = exp(-28.0 * localProgress)
                    val percWave = if (isKick) {
                        sin(2 * PI * (95.0 - 45.0 * localProgress) * t) * 0.20
                    } else {
                        // Crisp gentle woodblock tap
                        sin(2 * PI * 920.0 * t) * 0.07
                    }
                    voice += percWave * percEnv
                }

                mix[sampleIdx] = voice
            }
        }

        // Apply gentle 1-pole low-pass warmth + subtle slapback reverb tail + seamless loop crossfade
        var lpState = 0.0
        val delaySamples = (sampleRate * 0.11).toInt().coerceAtLeast(1)
        val processed = DoubleArray(totalSamples)
        for (i in 0 until totalSamples) {
            val dry = mix[i]
            lpState += 0.34 * (dry - lpState)
            val delayed = if (i >= delaySamples) mix[i - delaySamples] * 0.18 else mix[totalSamples + i - delaySamples] * 0.12
            processed[i] = lpState * 0.90 + delayed
        }
        val fadeSamples = minOf(512, totalSamples / 16)
        for (i in 0 until fadeSamples) {
            val w = i.toDouble() / fadeSamples
            val tailIdx = totalSamples - fadeSamples + i
            val blended = processed[i] * w + processed[tailIdx] * (1.0 - w)
            processed[i] = blended
        }

        // Normalize to comfortable non-clipping 16-bit PCM
        var peak = 0.001
        for (v in processed) {
            val av = abs(v)
            if (av > peak) peak = av
        }
        val gain = (0.55 / peak).coerceAtMost(0.75)
        val buffer = ShortArray(totalSamples)
        for (i in 0 until totalSamples) {
            buffer[i] = (processed[i] * gain * 32767.0).toInt().coerceIn(-32768, 32767).toShort()
        }
        return buffer
    }

    private fun runBgmLoop(bgmPreset: BgmTrack) {
        val sampleRate = 22050
        val audioBuffer = getOrSynthesizeBgm(bgmPreset, sampleRate)

        try {
            val minBuf = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)
            val bufferSizeBytes = (audioBuffer.size * 2).coerceAtLeast(minBuf)

            val track = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferSizeBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    bufferSizeBytes,
                    AudioTrack.MODE_STREAM
                )
            }

            synchronized(bgmLock) {
                if (!isBgmRunning || isReleased || bgmTrackId != bgmPreset.id) {
                    try {
                        track.release()
                    } catch (_: Exception) {}
                    return
                }
                bgmTrack = track
                track.play()
            }

            while (isBgmRunning && bgmEnabled && !isReleased && bgmTrackId == bgmPreset.id) {
                val activeTrack = synchronized(bgmLock) { bgmTrack } ?: break
                val currentVol = (bgmVolume * 0.85f).coerceIn(0f, 1f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    activeTrack.setVolume(currentVol)
                } else {
                    @Suppress("DEPRECATION")
                    activeTrack.setStereoVolume(currentVol, currentVol)
                }
                val written = activeTrack.write(audioBuffer, 0, audioBuffer.size)
                if (written < 0) break
            }
        } catch (_: Exception) {
        } finally {
            synchronized(bgmLock) {
                val track = bgmTrack
                bgmTrack = null
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Exception) {}
            }
        }
    }

    private fun playArpeggio(notes: List<Double>, noteDurationMs: Int, volume: Float) {
        val sampleRate = 22050
        val totalDurationMs = noteDurationMs * notes.size + 120
        val totalSamples = (sampleRate * totalDurationMs / 1000)
        val audioBuffer = ShortArray(totalSamples)
        val noteDurationSamples = (sampleRate * noteDurationMs / 1000)

        for (i in notes.indices) {
            val freq = notes[i]
            val noteStartIndex = i * noteDurationSamples
            val decaySamples = (sampleRate * 0.18).toInt()

            for (j in 0 until decaySamples) {
                val targetIndex = noteStartIndex + j
                if (targetIndex >= totalSamples) break
                val t = j.toDouble() / sampleRate
                val progress = j.toDouble() / decaySamples
                val envelope = (1.0 - progress) * (1.0 - progress)
                val sampleValue = (sin(2 * PI * freq * t) * 0.8 + sin(4 * PI * freq * t) * 0.2) * envelope
                val intSample = (sampleValue * 32767 * volume).toInt().coerceIn(-32768, 32767)
                val mixed = (audioBuffer[targetIndex] + intSample).coerceIn(-32768, 32767)
                audioBuffer[targetIndex] = mixed.toShort()
            }
        }

        playPcmData(audioBuffer, sampleRate, volume)
    }

    private fun playToneWave(freq: Double, durationMs: Int, volume: Float) {
        val sampleRate = 22050
        val totalSamples = (sampleRate * durationMs / 1000)
        val audioBuffer = ShortArray(totalSamples)

        for (j in 0 until totalSamples) {
            val t = j.toDouble() / sampleRate
            val progress = j.toDouble() / totalSamples
            val envelope = (1.0 - progress)
            val sampleValue = sin(2 * PI * freq * t) * envelope
            val intSample = (sampleValue * 32767 * volume).toInt().coerceIn(-32768, 32767)
            audioBuffer[j] = intSample.toShort()
        }

        playPcmData(audioBuffer, sampleRate, volume)
    }

    private fun playPcmData(audioBuffer: ShortArray, sampleRate: Int, volume: Float) {
        try {
            val track = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(sampleRate)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(audioBuffer.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    audioBuffer.size * 2,
                    AudioTrack.MODE_STATIC
                )
            }

            track.write(audioBuffer, 0, audioBuffer.size)
            val effectiveVol = volume.coerceIn(0f, 1f)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                track.setVolume(effectiveVol)
            } else {
                @Suppress("DEPRECATION")
                track.setStereoVolume(effectiveVol, effectiveVol)
            }
            track.play()
            val delayMs = (audioBuffer.size * 1000L / sampleRate) + 80L
            if (!isReleased && !releaseScheduler.isShutdown) {
                try {
                    releaseScheduler.schedule({
                        try {
                            track.stop()
                            track.release()
                        } catch (_: Exception) {}
                    }, delayMs, TimeUnit.MILLISECONDS)
                } catch (_: RejectedExecutionException) {
                    try {
                        track.stop()
                        track.release()
                    } catch (_: Exception) {}
                }
            } else {
                try {
                    track.stop()
                    track.release()
                } catch (_: Exception) {}
            }
        } catch (_: Exception) {
            try {
                toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 150)
            } catch (_: Exception) {}
        }
    }

    private fun vibrate(durationMs: Long) {
        if (!vibrationEnabled) return
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                vibrator?.vibrate(VibrationEffect.createOneShot(durationMs, VibrationEffect.DEFAULT_AMPLITUDE))
            } else {
                @Suppress("DEPRECATION")
                vibrator?.vibrate(durationMs)
            }
        } catch (_: Exception) {}
    }

    fun release() {
        isReleased = true
        stopBgm()
        try {
            toneGenerator?.release()
            toneGenerator = null
            audioExecutor.shutdownNow()
            releaseScheduler.shutdownNow()
        } catch (_: Exception) {}
    }
}
