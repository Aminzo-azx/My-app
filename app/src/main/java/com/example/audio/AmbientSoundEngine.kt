package com.example.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import com.example.data.local.AmbientMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import kotlin.math.PI
import kotlin.math.sin
import kotlin.random.Random

/**
 * 100% offline low-volume procedural ambient synthesizer running strictly while collected in a
 * lifecycle-bound coroutine (blue mystical flame gentle crackle/hum or steady soft rainfall).
 */
suspend fun streamAmbientSound(mode: AmbientMode) {
    if (mode == AmbientMode.OFF) return
    withContext(Dispatchers.Default) {
        val sampleRate = 22_050
        val minBuf = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(2048)

        val track = runCatching {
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
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf * 2)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return@withContext

        val chunk = ShortArray(1024)
        val rng = Random(42)
        // Pink-noise state registers (Paul Kellet approximation)
        var b0 = 0.0
        var b1 = 0.0
        var b2 = 0.0
        var lowPass = 0.0
        var crackleEnv = 0.0
        var sampleCounter = 0L

        try {
            track.play()
            while (currentCoroutineContext().isActive) {
                for (i in chunk.indices) {
                    val white = rng.nextDouble() * 2.0 - 1.0
                    b0 = 0.99765 * b0 + white * 0.0990460
                    b1 = 0.96300 * b1 + white * 0.2965164
                    b2 = 0.57000 * b2 + white * 1.0526913
                    val pink = (b0 + b1 + b2 + white * 0.1848) * 0.14
                    val seconds = sampleCounter.toDouble() / sampleRate
                    sampleCounter++

                    val sample = when (mode) {
                        AmbientMode.BLUE_FLAME -> {
                            // Mirrors the 14-second calm ignite -> burn -> subside flame cycle
                            val cycle = (seconds % 14.0) / 14.0
                            val envelope = (0.35 + 0.65 * sin(cycle * PI).coerceAtLeast(0.0))
                            lowPass += 0.035 * (pink - lowPass)
                            val softSway = 0.8 + 0.2 * sin(seconds * 1.7)
                            if (rng.nextDouble() < 0.00055 * envelope) {
                                crackleEnv = 0.22 + rng.nextDouble() * 0.25
                            }
                            crackleEnv *= 0.962
                            val crackle = (white * crackleEnv) * 0.45
                            (lowPass * 1.45 * softSway * envelope + crackle) * 0.28
                        }
                        AmbientMode.RAIN -> {
                            val breeze = 0.82 + 0.18 * sin(seconds * 0.42)
                            lowPass += 0.20 * (pink - lowPass)
                            if (rng.nextDouble() < 0.0014) {
                                crackleEnv = 0.10 + rng.nextDouble() * 0.10
                            }
                            crackleEnv *= 0.92
                            val droplet = white * crackleEnv * 0.28
                            (lowPass * breeze + droplet) * 0.22
                        }
                        AmbientMode.OFF -> 0.0
                    }

                    chunk[i] = (sample.coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
                }
                val written = track.write(chunk, 0, chunk.size, AudioTrack.WRITE_BLOCKING)
                if (written < 0) break
            }
        } catch (e: CancellationException) {
            throw e
        } finally {
            runCatching {
                if (track.playState == AudioTrack.PLAYSTATE_PLAYING) {
                    track.pause()
                    track.flush()
                    track.stop()
                }
                track.release()
            }
        }
    }
}
