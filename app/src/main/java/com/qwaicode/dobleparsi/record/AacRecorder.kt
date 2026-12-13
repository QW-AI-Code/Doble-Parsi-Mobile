/*
 * Doble Parsi V1.3.0 - live AI dubbing for Android
 * An QW-AI-Code project
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi.record

import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import java.io.FileDescriptor
import java.nio.ByteBuffer

/**
 * Records the session to an .m4a (AAC-LC) file.
 *
 * The extension shipped a wasm LAME encoder for MP3; on Android the hardware AAC
 * encoder is available for free through MediaCodec, so the output is .m4a — same
 * players, smaller file, no native code to ship.
 */
class AacRecorder(
    descriptor: FileDescriptor,
    private val sampleRate: Int = 48000,
    bitrate: Int = 128000
) {

    private val codec: MediaCodec = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_AUDIO_AAC)
    private val muxer = MediaMuxer(descriptor, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)
    private val bufferInfo = MediaCodec.BufferInfo()

    private companion object {
        const val INPUT_TIMEOUT_US = 10_000L
        const val OUTPUT_TIMEOUT_US = 10_000L
        /** About half a second of "no input buffer" before a block is dropped. */
        const val MAX_STALLS = 50
        const val MAX_EOS_IDLE = 100
        const val EOS_TIMEOUT_MS = 3_000L
    }

    private var trackIndex = -1
    private var muxing = false
    private var totalFrames = 0L
    private var writtenSamples = 0L
    private var closed = false
    private var failed = false
    private var reachedEos = false
    private var finishedCleanly = false

    /** Samples that could not be encoded (encoder stalled). */
    var droppedFrames: Long = 0
        private set

    init {
        val format = MediaFormat.createAudioFormat(MediaFormat.MIMETYPE_AUDIO_AAC, sampleRate, 1).apply {
            setInteger(MediaFormat.KEY_AAC_PROFILE, MediaCodecInfo.CodecProfileLevel.AACObjectLC)
            setInteger(MediaFormat.KEY_BIT_RATE, bitrate)
            setInteger(MediaFormat.KEY_MAX_INPUT_SIZE, 32768)
        }
        codec.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
        codec.start()
    }

    /**
     * Feed mono PCM16 samples at [sampleRate].
     *
     * 1.3.0: every wait is bounded. In 1.2.0 a null input buffer was retried with
     * `continue` forever, and a codec that never handed out an input buffer kept the
     * caller in the loop for good - with the capture thread or the shutdown stuck in it.
     */
    @Synchronized
    fun feed(samples: ShortArray, count: Int) {
        if (closed || failed || count <= 0) return
        var offset = 0
        var stalls = 0
        try {
            while (offset < count) {
                val index = codec.dequeueInputBuffer(INPUT_TIMEOUT_US)
                if (index < 0) {
                    drain(false)
                    stalls += 1
                    if (stalls > MAX_STALLS) {
                        // The encoder stopped taking input: drop this block, keep the session alive.
                        droppedFrames += (count - offset).toLong()
                        return
                    }
                    continue
                }
                val input: ByteBuffer? = codec.getInputBuffer(index)
                if (input == null) {
                    // Hand the slot back empty instead of spinning on it.
                    codec.queueInputBuffer(index, 0, 0, presentationUs(), 0)
                    stalls += 1
                    if (stalls > MAX_STALLS) {
                        droppedFrames += (count - offset).toLong()
                        return
                    }
                    continue
                }
                stalls = 0
                input.clear()
                val capacityFrames = input.capacity() / 2
                val take = minOf(capacityFrames, count - offset)
                if (take <= 0) {
                    codec.queueInputBuffer(index, 0, 0, presentationUs(), 0)
                    droppedFrames += (count - offset).toLong()
                    return
                }
                for (i in 0 until take) input.putShort(samples[offset + i])
                codec.queueInputBuffer(index, 0, take * 2, presentationUs(), 0)
                totalFrames += take
                offset += take
                drain(false)
            }
        } catch (_: Throwable) {
            // A codec in the error state throws on every call: stop feeding it.
            failed = true
        }
    }

    private fun presentationUs(): Long = totalFrames * 1_000_000L / sampleRate

    /**
     * Pulls encoded frames into the muxer. With [endOfStream] it waits for the EOS
     * flag, but never longer than [EOS_TIMEOUT_MS] (1.2.0 could wait forever on an
     * encoder that never raised the flag).
     */
    private fun drain(endOfStream: Boolean) {
        val deadline = System.nanoTime() + EOS_TIMEOUT_MS * 1_000_000L
        var idle = 0
        while (true) {
            val index = codec.dequeueOutputBuffer(bufferInfo, if (endOfStream) OUTPUT_TIMEOUT_US else 0)
            when {
                index == MediaCodec.INFO_TRY_AGAIN_LATER -> {
                    if (!endOfStream) return
                    idle += 1
                    if (idle > MAX_EOS_IDLE || System.nanoTime() > deadline) return
                }
                index == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                    if (!muxing) {
                        trackIndex = muxer.addTrack(codec.outputFormat)
                        muxer.start()
                        muxing = true
                    }
                }
                index >= 0 -> {
                    idle = 0
                    val output = codec.getOutputBuffer(index)
                    if (output != null && muxing &&
                        bufferInfo.size > 0 &&
                        (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0
                    ) {
                        output.position(bufferInfo.offset)
                        output.limit(bufferInfo.offset + bufferInfo.size)
                        muxer.writeSampleData(trackIndex, output, bufferInfo)
                        writtenSamples += 1
                    }
                    codec.releaseOutputBuffer(index, false)
                    if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        reachedEos = true
                        return
                    }
                }
                else -> {
                    // INFO_OUTPUT_BUFFERS_CHANGED (deprecated) or an unknown code.
                    if (endOfStream && System.nanoTime() > deadline) return
                }
            }
            if (endOfStream && System.nanoTime() > deadline) return
        }
    }

    /**
     * Ends the stream and closes the file. Returns true when the muxer was
     * stopped cleanly, i.e. the .m4a is playable.
     */
    @Synchronized
    fun finish(): Boolean {
        if (closed) return finishedCleanly
        closed = true
        if (!failed) {
            try {
                val index = codec.dequeueInputBuffer(INPUT_TIMEOUT_US * 2)
                if (index >= 0) {
                    codec.queueInputBuffer(index, 0, 0, presentationUs(), MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                }
                drain(true)
            } catch (_: Throwable) {
            }
        }
        try {
            codec.stop()
        } catch (_: Throwable) {
        }
        runCatching { codec.release() }
        var stopped = false
        try {
            if (muxing) {
                muxer.stop()
                stopped = true
            }
        } catch (_: Throwable) {
        }
        runCatching { muxer.release() }
        finishedCleanly = stopped && writtenSamples > 0
        return finishedCleanly
    }

    /** True when real audio was fed to the encoder (an all-silent tail still counts). */
    val hasAudio: Boolean get() = totalFrames > 0
}
