package com.f5vcv.vcvsms2cw

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Process
import android.util.Log
import kotlin.math.sin
import kotlin.math.PI

object MorsePlayer {
    private const val TAG = "MorsePlayer"
    private const val SAMPLE_RATE = 44100

    // Public API: non-blocking — starts a dedicated high-priority audio thread that runs playback synchronously.
    fun playMorse(morse: String, wpm: Int, frequency: Int) {
        val t = Thread {
            try {
                // elevate this thread to urgent-audio for reliable scheduling
                try {
                    Process.setThreadPriority(Process.THREAD_PRIORITY_URGENT_AUDIO)
                } catch (t: Throwable) {
                    Log.w(TAG, "Could not set thread priority: ${t.message}")
                }

                playMorseBlocking(morse, wpm, frequency)
            } catch (e: Throwable) {
                Log.w(TAG, "Audio thread failed: ${e.message}")
            }
        }
        t.name = "MorseAudioThread"
        t.start()
    }

    // Synchronous playback; intended to be called from a dedicated (audio-priority) thread.
    private fun playMorseBlocking(morse: String, wpm: Int, frequency: Int) {
        try {
            val unitDuration = (1200 / wpm) // milliseconds per dot (PARIS standard)
            val dot = generateTone(frequency, unitDuration)
            val dash = generateTone(frequency, unitDuration * 3)
            val interElementSilence = ShortArray((SAMPLE_RATE * unitDuration / 1000.0).toInt()) { 0 }

            // Build final buffer efficiently using Int total size first
            var estimatedSize = 0
            morse.forEach { symbol ->
                when (symbol) {
                    '.' -> estimatedSize += dot.size + interElementSilence.size
                    '-' -> estimatedSize += dash.size + interElementSilence.size
                    ' ' -> estimatedSize += (SAMPLE_RATE * unitDuration * 3 / 1000.0).toInt() // letter gap
                    '/' -> estimatedSize += (SAMPLE_RATE * unitDuration * 7 / 1000.0).toInt() // word gap
                }
            }

            val out = ShortArray(estimatedSize.coerceAtLeast(0))
            var pos = 0

            fun append(shorts: ShortArray) {
                val len = shorts.size
                System.arraycopy(shorts, 0, out, pos, len)
                pos += len
            }

            morse.forEach { symbol ->
                when (symbol) {
                    '.' -> {
                        append(dot)
                        append(interElementSilence)
                    }
                    '-' -> {
                        append(dash)
                        append(interElementSilence)
                    }
                    ' ' -> {
                        val silenceLen = (SAMPLE_RATE * unitDuration * 3 / 1000.0).toInt()
                        append(ShortArray(silenceLen) { 0 })
                    }
                    '/' -> {
                        val silenceLen = (SAMPLE_RATE * unitDuration * 7 / 1000.0).toInt()
                        append(ShortArray(silenceLen) { 0 })
                    }
                }
            }

            // If we over-estimated, pos will be <= out.size; create finalBuffer sized to actual data
            val finalBuffer = if (pos == out.size) out else out.copyOf(pos)

            Log.d(TAG, "Final buffer samples: ${finalBuffer.size}")

            // AudioTrack setup
            val minBufBytes = AudioTrack.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_OUT_MONO,
                AudioFormat.ENCODING_PCM_16BIT
            )
            val bufferSizeInBytes = maxOf(minBufBytes, 8192)

            val audioTrack = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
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
                .setBufferSizeInBytes(bufferSizeInBytes)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()

            audioTrack.play()

            // Write in short-array chunks using blocking writes
            val samplesPerWrite = 2048
            var offset = 0
            while (offset < finalBuffer.size) {
                val len = minOf(samplesPerWrite, finalBuffer.size - offset)
                val written = audioTrack.write(finalBuffer, offset, len)
                if (written <= 0) {
                    Log.w(TAG, "AudioTrack.write returned $written at offset $offset")
                    break
                }
                offset += written
            }

            // Finish up
            try { audioTrack.stop() } catch (_: Throwable) { /* ignore */ }
            audioTrack.release()
            Log.d(TAG, "Playback finished")
        } catch (e: Exception) {
            Log.e(TAG, "Playback error", e)
        }
    }

    // Generate a sine-wave tone as ShortArray (PCM 16-bit)
    private fun generateTone(freq: Int, durationMs: Int): ShortArray {
        val count = (SAMPLE_RATE * durationMs / 1000.0).toInt().coerceAtLeast(1)
        val buffer = ShortArray(count)
        val amplitude = 10000
        val angular = 2.0 * PI * freq / SAMPLE_RATE
        for (i in 0 until count) {
            buffer[i] = (sin(i * angular) * amplitude).toInt().toShort()
        }
        return buffer
    }
}
