package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.random.Random

object SoundManager {

    private const val SAMPLE_RATE = 22050
    private val executor = Executors.newSingleThreadExecutor()

    @Volatile
    var isMuted: Boolean = false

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
        executor.execute {
            try {
                val samples = generator()
                val byteLen = samples.size * 2
                val track = AudioTrack.Builder()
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
                    .setBufferSizeInBytes(byteLen)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()

                track.write(samples, 0, samples.size)
                track.play()
                val durationMs = (samples.size * 1000L) / SAMPLE_RATE + 60L
                Thread.sleep(durationMs)
                track.stop()
                track.release()
            } catch (_: Throwable) {
                // Gracefully ignore if audio hardware is unavailable
            }
        }
    }
}
