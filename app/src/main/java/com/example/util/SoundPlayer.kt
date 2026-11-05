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
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.sin

class SoundPlayer(private val context: Context) {

    var sfxEnabled: Boolean = true
    var sfxVolume: Float = 0.8f
    var bgmEnabled: Boolean = true
    var bgmVolume: Float = 0.5f
    var vibrationEnabled: Boolean = true

    private val audioExecutor = Executors.newCachedThreadPool()
    private var bgmTrack: AudioTrack? = null
    @Volatile
    private var isBgmRunning = false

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
        this.sfxEnabled = settings.sfxEnabled
        this.sfxVolume = settings.sfxVolume.coerceIn(0f, 1f)
        this.bgmEnabled = settings.bgmEnabled
        this.bgmVolume = settings.bgmVolume.coerceIn(0f, 1f)
        this.vibrationEnabled = settings.vibrationEnabled

        if (bgmEnabled && !prevBgmEnabled) {
            startBgm()
        } else if (!bgmEnabled && prevBgmEnabled) {
            stopBgm()
        }
    }

    /**
     * Lively, uplifting Major 7th chord arpeggio for correct answer (C5 - E5 - G5 - C6)
     */
    fun playCorrect() {
        if (!sfxEnabled) return
        vibrate(45)
        audioExecutor.execute {
            // Frequencies: C5(523.25), E5(659.25), G5(783.99), C6(1046.50)
            val notes = listOf(523.25, 659.25, 783.99, 1046.50)
            val noteDurationMs = 85
            playArpeggio(notes, noteDurationMs, sfxVolume)
        }
    }

    /**
     * Grand celebratory victory fanfare for level completion and rewards
     */
    fun playVictory() {
        if (!sfxEnabled) return
        vibrate(180)
        audioExecutor.execute {
            // Fanfare notes: G4(392), C5(523), E5(659), G5(784), C6(1046)
            val notes = listOf(392.00, 523.25, 659.25, 783.99, 880.00, 1046.50)
            val noteDurationMs = 110
            playArpeggio(notes, noteDurationMs, sfxVolume * 1.1f)
        }
    }

    /**
     * Sparkling chest open fanfare
     */
    fun playChestOpen() {
        if (!sfxEnabled) return
        vibrate(120)
        audioExecutor.execute {
            val notes = listOf(587.33, 783.99, 987.77, 1174.66)
            playArpeggio(notes, 90, sfxVolume)
        }
    }

    /**
     * Sparkling bell chime for hints
     */
    fun playHint() {
        if (!sfxEnabled) return
        vibrate(35)
        audioExecutor.execute {
            val notes = listOf(659.25, 880.00, 1174.66)
            playArpeggio(notes, 75, sfxVolume * 0.9f)
        }
    }

    /**
     * Gentle, soft double tone for wrong answer (encouraging, not harsh)
     */
    fun playWrong() {
        if (!sfxEnabled) return
        vibrate(100)
        audioExecutor.execute {
            val notes = listOf(261.63, 220.00)
            playArpeggio(notes, 120, sfxVolume * 0.7f)
        }
    }

    /**
     * Star rating reveal chime with pitch based on star index (1, 2, 3)
     */
    fun playStarDing(starIndex: Int) {
        if (!sfxEnabled) return
        vibrate(40)
        audioExecutor.execute {
            val baseFreq = when (starIndex) {
                1 -> 523.25 // C5
                2 -> 659.25 // E5
                else -> 783.99 // G5
            }
            playToneWave(baseFreq, 180, sfxVolume)
        }
    }

    /**
     * Start soft, cheerful background study music in loop
     */
    fun startBgm() {
        if (!bgmEnabled || isBgmRunning) return
        isBgmRunning = true
        audioExecutor.execute {
            runBgmLoop()
        }
    }

    fun stopBgm() {
        isBgmRunning = false
        try {
            bgmTrack?.stop()
            bgmTrack?.release()
            bgmTrack = null
        } catch (_: Exception) {}
    }

    /**
     * Procedural synthesis of a gentle, cheerful pentatonic background music loop (C4, D4, E4, G4, A4)
     */
    private fun runBgmLoop() {
        val sampleRate = 22050
        // Cheerful melody notes (frequencies in Hz)
        val melody = listOf(
            261.63, 329.63, 392.00, 329.63,
            293.66, 392.00, 440.00, 392.00,
            329.63, 392.00, 523.25, 440.00,
            392.00, 329.63, 293.66, 261.63
        )

        val noteDurationSeconds = 0.38
        val totalSamplesPerNote = (sampleRate * noteDurationSeconds).toInt()
        val totalSamples = totalSamplesPerNote * melody.size
        val audioBuffer = ShortArray(totalSamples)

        for (i in melody.indices) {
            val freq = melody[i]
            val startIndex = i * totalSamplesPerNote
            for (j in 0 until totalSamplesPerNote) {
                val t = j.toDouble() / sampleRate
                // Soft bell-like decay envelope
                val progress = j.toDouble() / totalSamplesPerNote
                val envelope = (1.0 - progress) * (1.0 - progress)
                // Fundamental + soft overtone
                val sampleValue = (sin(2 * PI * freq * t) * 0.75 + sin(4 * PI * freq * t) * 0.25) * envelope
                val scaledSample = (sampleValue * 32767 * 0.25).toInt().coerceIn(-32768, 32767)
                audioBuffer[startIndex + j] = scaledSample.toShort()
            }
        }

        try {
            val minBufferSize = AudioTrack.getMinBufferSize(
                sampleRate,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )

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
                    .setBufferSizeInBytes(totalSamples * 2)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()
            } else {
                @Suppress("DEPRECATION")
                AudioTrack(
                    AudioManager.STREAM_MUSIC,
                    sampleRate,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    totalSamples * 2,
                    AudioTrack.MODE_STREAM
                )
            }

            bgmTrack = track
            track.play()

            while (isBgmRunning && bgmEnabled) {
                val currentVol = (bgmVolume * 0.8f).coerceIn(0f, 1f)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                    track.setVolume(currentVol)
                } else {
                    @Suppress("DEPRECATION")
                    track.setStereoVolume(currentVol, currentVol)
                }
                track.write(audioBuffer, 0, audioBuffer.size)
            }
            track.stop()
            track.release()
            bgmTrack = null
        } catch (_: Exception) {}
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
                // Mix with existing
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
            // Release after track finishes
            audioExecutor.execute {
                try {
                    Thread.sleep((audioBuffer.size * 1000L / sampleRate) + 50)
                    track.stop()
                    track.release()
                } catch (_: Exception) {}
            }
        } catch (_: Exception) {
            // Fallback to ToneGenerator
            toneGenerator?.startTone(ToneGenerator.TONE_PROP_BEEP2, 150)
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
        stopBgm()
        try {
            toneGenerator?.release()
            toneGenerator = null
            audioExecutor.shutdownNow()
        } catch (_: Exception) {}
    }
}
