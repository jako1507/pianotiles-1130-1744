package uz.javohir.pianotiles.audio

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import java.util.concurrent.ExecutorService
import java.util.concurrent.Executors
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.pow
import kotlin.math.sin

/**
 * Generates piano-like tones in code (no audio files needed) and plays them with AudioTrack.
 */
class PianoSynth {
    private val sampleRate: Int = 22050
    private val durationSec: Double = 0.9
    private val cache: HashMap<Int, ShortArray> = HashMap()
    private val executor: ExecutorService = Executors.newCachedThreadPool()

    @Volatile
    private var released: Boolean = false

    private fun frequency(semitone: Int): Double {
        return 261.6256 * 2.0.pow(semitone / 12.0)
    }

    private fun buildSamples(semitone: Int): ShortArray {
        val freq = frequency(semitone)
        val count = (sampleRate * durationSec).toInt()
        val out = ShortArray(count)
        for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val attack = if (t < 0.004) t / 0.004 else 1.0
            val tail = if (t > durationSec - 0.08) (durationSec - t) / 0.08 else 1.0
            val body = sin(2.0 * PI * freq * t) * exp(-3.2 * t) +
                0.45 * sin(2.0 * PI * freq * 2.0 * t) * exp(-4.5 * t) +
                0.20 * sin(2.0 * PI * freq * 3.0 * t) * exp(-6.0 * t) +
                0.08 * sin(2.0 * PI * freq * 4.0 * t) * exp(-8.0 * t)
            val v = body * attack * tail * 0.5
            val scaled = (v * Short.MAX_VALUE).toInt().coerceIn(-32767, 32767)
            out[i] = scaled.toShort()
        }
        return out
    }

    private fun samplesFor(semitone: Int): ShortArray {
        synchronized(cache) {
            val existing = cache[semitone]
            if (existing != null) return existing
            val created = buildSamples(semitone)
            cache[semitone] = created
            return created
        }
    }

    fun prepare(semitones: Set<Int>) {
        if (released) return
        try {
            executor.execute {
                for (s in semitones) {
                    samplesFor(s)
                }
            }
        } catch (e: Exception) {
            // Executor already shut down; nothing to prepare.
        }
    }

    fun play(semitone: Int) {
        if (released) return
        val samples = samplesFor(semitone)
        try {
            executor.execute {
                var track: AudioTrack? = null
                try {
                    val built = AudioTrack.Builder()
                        .setAudioAttributes(
                            AudioAttributes.Builder()
                                .setUsage(AudioAttributes.USAGE_GAME)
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
                        .setBufferSizeInBytes(samples.size * 2)
                        .setTransferMode(AudioTrack.MODE_STATIC)
                        .build()
                    track = built
                    built.write(samples, 0, samples.size)
                    built.play()
                    Thread.sleep((durationSec * 1000).toLong() + 60L)
                } catch (e: Exception) {
                    // Audio problems must never crash the game.
                } finally {
                    try {
                        track?.release()
                    } catch (e: Exception) {
                        // Ignore release errors.
                    }
                }
            }
        } catch (e: Exception) {
            // Executor already shut down.
        }
    }

    fun release() {
        released = true
        executor.shutdownNow()
    }
}
