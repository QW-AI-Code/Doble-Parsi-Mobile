/*
 * Doble Parsi V1.2.0 - live AI dubbing for Android
 * Source and releases: github.com/QW-AI-Code
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi.audio

import android.media.AudioAttributes
import android.media.AudioDeviceInfo
import android.media.AudioFormat
import android.media.AudioTrack

/**
 * Continuous ring buffer dub playback — the AudioTrack twin of audio/dub-player-worklet.js.
 *
 * One AudioTrack, one continuous stream: per chunk playback objects click at every
 * chunk boundary. Underruns fade to silence over a couple of milliseconds instead of
 * producing a hard edge, and the buffer is capped so latency cannot grow forever.
 *
 * The track is marked ALLOW_CAPTURE_BY_NONE so our own dub is never re-captured and
 * fed back into the model.
 *
 * Output routing (1.2.0):
 *  • phone speaker  -> alarm stream, so the media stream (the original) can be muted
 *    for real without silencing the dub.
 *  • headset / earphones / Bluetooth -> voice-communication usage, explicitly routed
 *    to that device with setPreferredDevice. The alarm stream is always duplicated to
 *    the loudspeaker by Android, which is why the dub used to leak out of the phone
 *    while earphones were plugged in. The voice stream is routed to the personal
 *    device only and still has its own volume, independent of the muted media stream.
 *  • the route can change live ([setRoute]): the track is rebuilt seamlessly.
 */
class DubPlayer(
    private val sampleRate: Int = 48000,
    private val prebufferMs: Int = 180,
    private val maxBufferMs: Int = 9000,
    private val fadeMs: Int = 2,
    private val onActiveChanged: (Boolean) -> Unit,
    private val onPlayed: ((FloatArray, Int) -> Unit)? = null
) {

    private val ringFrames = 1 shl 19
    private val ring = FloatRingBuffer(ringFrames)
    private val prebufferFrames = maxOf(64, prebufferMs * sampleRate / 1000)
    private val maxFrames = minOf(ringFrames - 1, maxBufferMs * sampleRate / 1000)
    private val fadeFrames = maxOf(8, fadeMs * sampleRate / 1000)
    private val rampStep = 1f / fadeFrames

    private val blockFrames = sampleRate / 50 // 20 ms
    private val trackLock = Any()
    @Volatile private var track: AudioTrack? = null
    @Volatile private var route: AudioDeviceInfo? = null
    private var thread: Thread? = null

    @Volatile private var running = false
    @Volatile private var draining = false
    @Volatile private var streaming = false
    @Volatile private var active = false
    @Volatile private var volume = 1f
    private var gain = 0f
    var droppedFrames: Long = 0
        private set

    val bufferedFrames: Int get() = ring.available

    /** Starts playback on [output] (null = phone speaker). */
    fun start(output: AudioDeviceInfo? = null) {
        if (running) return
        val created = createTrack(output)
        synchronized(trackLock) {
            route = output
            track = created
        }
        running = true
        thread = Thread({ loop() }, "dub-player").apply {
            priority = Thread.MAX_PRIORITY
            start()
        }
    }

    /**
     * Moves the dub to another output while it plays (headset plugged in / removed).
     * A no-op when the output did not change.
     */
    fun setRoute(output: AudioDeviceInfo?) {
        synchronized(trackLock) {
            if (!running) {
                route = output
                return
            }
            val current = route
            val unchanged = (current == null && output == null) ||
                (current != null && output != null && current.id == output.id)
            if (unchanged && track != null) return
            val next = try {
                createTrack(output)
            } catch (_: Throwable) {
                return
            }
            val old = track
            route = output
            track = next
            releaseTrack(old)
        }
    }

    private fun createTrack(output: AudioDeviceInfo?): AudioTrack {
        val personal = AudioRoute.isPersonal(output)
        val attributes = AudioAttributes.Builder()
            .setUsage(
                if (personal) AudioAttributes.USAGE_VOICE_COMMUNICATION // headset only, own volume
                else AudioAttributes.USAGE_ALARM // own stream: survives muting the media stream
            )
            .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
            .setAllowedCapturePolicy(AudioAttributes.ALLOW_CAPTURE_BY_NONE)
            .build()

        val format = AudioFormat.Builder()
            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
            .setSampleRate(sampleRate)
            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
            .build()

        val minBytes = AudioTrack.getMinBufferSize(
            sampleRate,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(blockFrames * 2 * 4)

        val created = AudioTrack.Builder()
            .setAudioAttributes(attributes)
            .setAudioFormat(format)
            .setTransferMode(AudioTrack.MODE_STREAM)
            .setBufferSizeInBytes(minBytes * 2)
            .setPerformanceMode(AudioTrack.PERFORMANCE_MODE_NONE)
            .build()

        // Explicit routing: with earphones in, the dub goes to them and nowhere else.
        if (personal) runCatching { created.setPreferredDevice(output) }
        created.setVolume(volume)
        created.play()
        return created
    }

    private fun releaseTrack(old: AudioTrack?) {
        if (old == null) return
        try {
            old.pause()
            old.flush()
            old.stop()
        } catch (_: Throwable) {
        }
        runCatching { old.release() }
    }

    fun setVolume(value: Float) {
        volume = value.coerceIn(0f, 1f)
        synchronized(trackLock) { runCatching { track?.setVolume(volume) } }
    }

    /** Push freshly decoded model audio, already resampled to the track rate. */
    fun push(samples: FloatArray, length: Int = samples.size) {
        droppedFrames += ring.write(samples, length, maxFrames)
    }

    /**
     * Pushes [ms] of silence into the stream.
     *
     * Only used when the user deliberately nudges the dub behind the original; the
     * default is 0 ms, i.e. the dub starts exactly with the original audio.
     */
    fun pushSilence(ms: Int) {
        if (ms <= 0) return
        val frames = ms * sampleRate / 1000
        if (frames <= 0) return
        val block = FloatArray(minOf(frames, 1 shl 15))
        var remaining = frames
        while (remaining > 0) {
            val take = minOf(remaining, block.size)
            ring.write(block, take, maxFrames)
            remaining -= take
        }
    }

    fun reset() {
        ring.clear()
        streaming = false
        gain = 0f
    }

    fun drain() {
        draining = true
    }

    /** True once the tail has been played out. */
    fun isDrained(): Boolean = ring.available == 0 && !streaming

    fun stop() {
        running = false
        thread?.join(500)
        thread = null
        synchronized(trackLock) {
            releaseTrack(track)
            track = null
        }
        setActive(false)
    }

    private fun loop() {
        val block = FloatArray(blockFrames)
        val shorts = ShortArray(blockFrames)
        val silenceSleepMs = 5L

        while (running) {
            if (!streaming) {
                val ready = ring.available >= prebufferFrames || (draining && ring.available > 0)
                if (!ready) {
                    setActive(ring.available > 0)
                    try {
                        Thread.sleep(silenceSleepMs)
                    } catch (_: InterruptedException) {
                        break
                    }
                    continue
                }
                streaming = true
                gain = 0f
            }

            val take = minOf(blockFrames, maxOf(0, ring.available))
            if (take == 0) {
                streaming = false
                gain = 0f
                setActive(false)
                continue
            }

            ring.read(block, take)
            val starving = take < blockFrames

            for (i in 0 until take) {
                var g = gain + rampStep
                if (g > 1f) g = 1f
                if (starving) {
                    val tail = (take - i).toFloat() / fadeFrames
                    if (tail < g) g = tail
                }
                gain = g
                block[i] = block[i] * g
            }

            Pcm.softLimitInPlace(block, take)
            onPlayed?.invoke(block, take)
            Pcm.floatToShort(block, take, shorts)
            // Written under the lock so a live re-route never writes into a released track.
            val written = synchronized(trackLock) {
                val target = track
                if (target == null) {
                    -1
                } else {
                    try {
                        target.write(shorts, 0, take)
                    } catch (_: Throwable) {
                        -1
                    }
                }
            }
            if (written < 0) {
                if (!running) break
                try {
                    Thread.sleep(silenceSleepMs)
                } catch (_: InterruptedException) {
                    break
                }
            }

            setActive(true)

            if (starving) {
                streaming = false
                gain = 0f
            }
        }
    }

    private fun setActive(value: Boolean) {
        if (active == value) return
        active = value
        onActiveChanged(value)
    }
}
