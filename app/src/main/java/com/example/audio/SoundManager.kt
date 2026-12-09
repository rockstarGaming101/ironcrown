package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

enum class MusicMode {
    NONE,
    TITLE,
    CAMPAIGN,
    BATTLE
}

object SoundManager {

    private const val SAMPLE_RATE = 22050
    private val sfxExecutor = Executors.newFixedThreadPool(3)

    @Volatile
    var isMuted: Boolean = false
        set(value) {
            field = value
            if (value) {
                stopMusicLoopOnly()
            } else if (desiredMode != MusicMode.NONE && !isAppBackgrounded) {
                ensureMusicRunning()
            }
        }

    @Volatile
    var desiredMode: MusicMode = MusicMode.NONE
        private set

    @Volatile
    private var isAppBackgrounded: Boolean = false

    private val musicRunning = AtomicBoolean(false)
    private var musicThread: Thread? = null

    fun setMusicMode(mode: MusicMode) {
        if (desiredMode == mode && (musicRunning.get() || isMuted || isAppBackgrounded || mode == MusicMode.NONE)) {
            return
        }
        desiredMode = mode
        if (mode == MusicMode.NONE || isMuted || isAppBackgrounded) {
            stopMusicLoopOnly()
        } else {
            ensureMusicRunning()
        }
    }

    fun onAppPaused() {
        isAppBackgrounded = true
        stopMusicLoopOnly()
    }

    fun onAppResumed() {
        isAppBackgrounded = false
        if (!isMuted && desiredMode != MusicMode.NONE) {
            ensureMusicRunning()
        }
    }

    private fun ensureMusicRunning() {
        if (musicRunning.compareAndSet(false, true)) {
            val thread = Thread({
                runMusicLoop()
            }, "IroncrownMusicThread").apply {
                isDaemon = true
            }
            musicThread = thread
            thread.start()
        }
    }

    private fun stopMusicLoopOnly() {
        musicRunning.set(false)
        musicThread?.interrupt()
        musicThread = null
    }

    private fun runMusicLoop() {
        var track: AudioTrack? = null
        try {
            val minBuf = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            ).coerceAtLeast(4096)
            val bufferBytes = maxOf(minBuf, SAMPLE_RATE) // ~0.5s buffer

            track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_GAME)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(bufferBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            track.play()

            val chunkFrames = SAMPLE_RATE / 4 // 0.25s chunks
            val chunk = ShortArray(chunkFrames)
            var sampleCursor = 0L

            // D Dorian medieval progression frequencies (Hz)
            val campaignMelody = doubleArrayOf(
                293.66, 349.23, 440.00, 392.00, 349.23, 329.63, 293.66, 261.63,
                293.66, 392.00, 440.00, 523.25, 440.00, 392.00, 349.23, 329.63
            )
            val campaignBass = doubleArrayOf(146.83, 146.83, 130.81, 130.81, 116.54, 116.54, 130.81, 146.83)

            val battleMelody = doubleArrayOf(
                146.83, 220.00, 146.83, 261.63, 146.83, 220.00, 196.00, 174.61,
                146.83, 220.00, 293.66, 261.63, 220.00, 196.00, 174.61, 164.81
            )

            while (musicRunning.get() && !isMuted && !isAppBackgrounded && desiredMode != MusicMode.NONE) {
                val mode = desiredMode
                val noteDuration = if (mode == MusicMode.BATTLE) 0.28 else 0.50
                val bassDuration = noteDuration * 2.0

                for (i in 0 until chunkFrames) {
                    val globalT = (sampleCursor + i).toDouble() / SAMPLE_RATE
                    val noteIdx = ((globalT / noteDuration).toInt()) % campaignMelody.size
                    val noteLocalT = globalT % noteDuration
                    val bassIdx = ((globalT / bassDuration).toInt()) % campaignBass.size
                    val bassLocalT = globalT % bassDuration

                    val signal = when (mode) {
                        MusicMode.BATTLE -> {
                            val freq = battleMelody[noteIdx]
                            val harp = (sin(2.0 * PI * freq * globalT) + 0.45 * sin(2.0 * PI * freq * 2.0 * globalT)) *
                                exp(-noteLocalT * 6.5)
                            val lowPad = sin(2.0 * PI * 73.42 * globalT) * 0.42
                            // War drum pulse every beat
                            val drum = if (noteLocalT < 0.14) {
                                sin(2.0 * PI * (95.0 * exp(-noteLocalT * 10.0)) * noteLocalT) * exp(-noteLocalT * 16.0) * 0.7
                            } else 0.0
                            (harp * 0.34 + lowPad * 0.35 + drum) * 4200.0
                        }
                        MusicMode.TITLE -> {
                            val freq = campaignMelody[noteIdx]
                            val lute = (sin(2.0 * PI * freq * globalT) + 0.35 * sin(2.0 * PI * freq * 2.0 * globalT)) *
                                exp(-noteLocalT * 4.0)
                            val drone = (sin(2.0 * PI * campaignBass[bassIdx] * globalT) +
                                0.5 * sin(2.0 * PI * (campaignBass[bassIdx] * 1.5) * globalT)) * 0.30
                            (lute * 0.50 + drone) * 3800.0
                        }
                        MusicMode.CAMPAIGN -> {
                            val freq = campaignMelody[noteIdx]
                            val lute = (sin(2.0 * PI * freq * globalT) + 0.30 * sin(2.0 * PI * freq * 2.0 * globalT)) *
                                exp(-noteLocalT * 4.5)
                            val cello = sin(2.0 * PI * campaignBass[bassIdx] * globalT) *
                                (0.25 + 0.10 * sin(2.0 * PI * 0.25 * bassLocalT))
                            (lute * 0.45 + cello) * 3600.0
                        }
                        MusicMode.NONE -> 0.0
                    }
                    chunk[i] = signal.toInt().coerceIn(-32767, 32767).toShort()
                }
                sampleCursor += chunkFrames
                val written = track.write(chunk, 0, chunk.size)
                if (written < 0) break
            }
        } catch (_: Throwable) {
            // Gracefully ignore if audio hardware is unavailable
        } finally {
            musicRunning.set(false)
            try {
                track?.stop()
                track?.release()
            } catch (_: Throwable) {
            }
        }
    }

    // ---- UI & Map SFX ----

    fun playUiClick() {
        if (isMuted) return
        playAsync {
            val len = (SAMPLE_RATE * 0.045f).toInt()
            ShortArray(len) { i ->
                val t = i.toFloat() / SAMPLE_RATE
                val env = exp(-t * 68f)
                val tone = sin(2.0 * PI * (720.0 - t * 2400.0) * t).toFloat()
                (tone * env * 12000f).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
    }

    fun playTabSwitch() {
        if (isMuted) return
        playAsync {
            val len = (SAMPLE_RATE * 0.07f).toInt()
            ShortArray(len) { i ->
                val t = i.toFloat() / SAMPLE_RATE
                val env = exp(-t * 42f)
                val tone = sin(2.0 * PI * 540.0 * t).toFloat() + 0.4f * sin(2.0 * PI * 810.0 * t).toFloat()
                (tone * 0.6f * env * 11000f).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
    }

    fun playMapMarch() {
        if (isMuted) return
        playAsync {
            val len = (SAMPLE_RATE * 0.08f).toInt()
            ShortArray(len) { i ->
                val t = i.toFloat() / SAMPLE_RATE
                val env = exp(-t * 36f)
                val thump = sin(2.0 * PI * (180.0 - t * 600.0) * t).toFloat()
                val grit = (Random.nextFloat() * 2f - 1f) * 0.2f
                ((thump * 0.8f + grit) * env * 12000f).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
    }

    // ---- Combat & Campaign SFX ----

    fun playSwordSwing() {
        if (isMuted) return
        playAsync {
            val len = (SAMPLE_RATE * 0.14f).toInt()
            ShortArray(len) { i ->
                val t = i.toFloat() / SAMPLE_RATE
                val env = exp(-t * 18f)
                val whoosh = (Random.nextFloat() * 2f - 1f) * 0.45f
                val pitch = sin(2.0 * PI * (420.0 - t * 1800.0) * t).toFloat() * 0.35f
                ((whoosh + pitch) * env * 14000f).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
    }

    fun playSwordClash() {
        if (isMuted) return
        playAsync {
            val len = (SAMPLE_RATE * 0.20f).toInt()
            ShortArray(len) { i ->
                val t = i.toFloat() / SAMPLE_RATE
                val env = exp(-t * 14f)
                val ring1 = sin(2.0 * PI * 1420.0 * t).toFloat()
                val ring2 = sin(2.0 * PI * 2180.0 * t).toFloat() * 0.6f
                val burst = if (t < 0.03f) (Random.nextFloat() * 2f - 1f) * 0.6f else 0f
                (((ring1 + ring2) * 0.45f + burst) * env * 16000f).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
    }

    fun playShieldBlock() {
        if (isMuted) return
        playAsync {
            val len = (SAMPLE_RATE * 0.16f).toInt()
            ShortArray(len) { i ->
                val t = i.toFloat() / SAMPLE_RATE
                val env = exp(-t * 22f)
                val thud = sin(2.0 * PI * (135.0 - t * 240.0) * t).toFloat()
                val clack = sin(2.0 * PI * 520.0 * t).toFloat() * 0.3f
                ((thud * 0.8f + clack) * env * 18000f).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
    }

    fun playArrowShoot() {
        if (isMuted) return
        playAsync {
            val len = (SAMPLE_RATE * 0.13f).toInt()
            ShortArray(len) { i ->
                val t = i.toFloat() / SAMPLE_RATE
                val env = exp(-t * 24f)
                val twang = sin(2.0 * PI * (310.0 + sin(t * 50f) * 40.0) * t).toFloat()
                val air = (Random.nextFloat() * 2f - 1f) * 0.3f
                ((twang * 0.65f + air) * env * 13000f).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
    }

    fun playWarHorn() {
        if (isMuted) return
        playAsync {
            val len = (SAMPLE_RATE * 0.62f).toInt()
            ShortArray(len) { i ->
                val t = i.toFloat() / SAMPLE_RATE
                val attack = (t / 0.08f).coerceAtMost(1f)
                val decay = exp(-((t - 0.12f).coerceAtLeast(0f)) * 3.8f)
                val env = attack * decay
                val f1 = sin(2.0 * PI * 146.83 * t).toFloat()
                val f2 = sin(2.0 * PI * 220.0 * t).toFloat() * 0.65f
                val f3 = sin(2.0 * PI * 293.66 * t).toFloat() * 0.35f
                ((f1 + f2 + f3) * 0.45f * env * 18000f).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
    }

    fun playCoins() {
        if (isMuted) return
        playAsync {
            val len = (SAMPLE_RATE * 0.22f).toInt()
            ShortArray(len) { i ->
                val t = i.toFloat() / SAMPLE_RATE
                val clink1 = sin(2.0 * PI * 2450.0 * t).toFloat() * exp(-t * 22f)
                val clink2 = if (t > 0.06f) {
                    val t2 = t - 0.06f
                    sin(2.0 * PI * 3120.0 * t2).toFloat() * exp(-t2 * 22f)
                } else 0f
                ((clink1 + clink2) * 0.5f * 15000f).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
    }

    fun playOrderDrum() {
        if (isMuted) return
        playAsync {
            val len = (SAMPLE_RATE * 0.18f).toInt()
            ShortArray(len) { i ->
                val t = i.toFloat() / SAMPLE_RATE
                val env = exp(-t * 16f)
                val drum = sin(2.0 * PI * (110.0 * exp(-t * 6f)) * t).toFloat()
                (drum * env * 19000f).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
    }

    fun playVictoryFanfare() {
        if (isMuted) return
        playAsync {
            val notes = listOf(261.63, 329.63, 392.00, 523.25)
            val noteDur = 0.13f
            val totalLen = (SAMPLE_RATE * 0.65f).toInt()
            ShortArray(totalLen) { i ->
                val t = i.toFloat() / SAMPLE_RATE
                val idx = (t / noteDur).toInt().coerceAtMost(notes.lastIndex)
                val localT = t - idx * noteDur
                val freq = notes[idx]
                val env = exp(-localT * if (idx == notes.lastIndex) 4f else 9f)
                val wave = sin(2.0 * PI * freq * t).toFloat() + 0.4f * sin(2.0 * PI * freq * 1.5 * t).toFloat()
                (wave * 0.45f * env * 16000f).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
    }

    fun playDefeatToll() {
        if (isMuted) return
        playAsync {
            val notes = listOf(196.0, 174.6, 146.8)
            val noteDur = 0.18f
            val totalLen = (SAMPLE_RATE * 0.60f).toInt()
            ShortArray(totalLen) { i ->
                val t = i.toFloat() / SAMPLE_RATE
                val idx = (t / noteDur).toInt().coerceAtMost(notes.lastIndex)
                val localT = t - idx * noteDur
                val env = exp(-localT * 6f)
                val wave = sin(2.0 * PI * notes[idx] * t).toFloat()
                (wave * 0.6f * env * 16000f).toInt().coerceIn(-32767, 32767).toShort()
            }
        }
    }

    private fun playAsync(generator: () -> ShortArray) {
        sfxExecutor.execute {
            var track: AudioTrack? = null
            try {
                val samples = generator()
                val minBuf = AudioTrack.getMinBufferSize(
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_OUT_MONO,
                    AudioFormat.ENCODING_PCM_16BIT
                ).coerceAtLeast(2048)
                val bufferBytes = maxOf(samples.size * 2, minBuf)

                track = AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_GAME)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STREAM)
                    .build()

                track.play()
                track.write(samples, 0, samples.size)
                val durationMs = (samples.size * 1000L) / SAMPLE_RATE + 50L
                Thread.sleep(durationMs)
            } catch (_: Throwable) {
                // Gracefully ignore if audio hardware is unavailable
            } finally {
                try {
                    track?.stop()
                    track?.release()
                } catch (_: Throwable) {
                }
            }
        }
    }
}
