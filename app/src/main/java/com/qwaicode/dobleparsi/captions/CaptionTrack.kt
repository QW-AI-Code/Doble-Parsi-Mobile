/*
 * Doble Parsi V1.3.0 - live AI dubbing for Android
 * Crafted by QW-AI-Code
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi.captions

import java.util.Locale

/** Live caption assembly + SRT/VTT export — ported from src/captions.js. */
data class Cue(val start: Long, val end: Long, val text: String)

class CaptionTrack {

    private companion object {
        val SENTENCE_END = Regex("[.!?؟…۔。！？][\"'”»)\\]]?$")
        val NO_SPACE_BEFORE = Regex("^[,.!?;:؟،؛…)\\]}»\"']")
        const val IDLE_FLUSH_MS = 900L
        const val MAX_CUE_MS = 7000L
        const val MAX_CUE_CHARS = 140
        const val MIN_SENTENCE_CHARS = 12
        const val MIN_CUE_MS = 700L
    }

    private val cues = ArrayList<Cue>()
    private var buffer = ""
    private var startMs = 0L
    private var lastMs = 0L

    val isEmpty: Boolean get() = cues.isEmpty() && buffer.isBlank()

    @Synchronized
    fun push(text: String, atMs: Long) {
        if (text.isBlank()) return
        if (buffer.isBlank()) startMs = atMs
        buffer = join(buffer, text)
        lastMs = atMs

        val trimmed = buffer.trim()
        val longEnough = trimmed.length >= MIN_SENTENCE_CHARS
        if ((SENTENCE_END.containsMatchIn(trimmed) && longEnough) ||
            trimmed.length >= MAX_CUE_CHARS ||
            atMs - startMs >= MAX_CUE_MS
        ) {
            flush(atMs)
        }
    }

    /** Called a few times a second so silence closes the open cue. */
    @Synchronized
    fun tick(nowMs: Long) {
        if (buffer.isNotBlank() && nowMs - lastMs >= IDLE_FLUSH_MS) flush(nowMs)
    }

    @Synchronized
    fun flush(endMs: Long) {
        val text = buffer.trim()
        buffer = ""
        if (text.isEmpty()) return
        val end = maxOf(endMs, startMs + MIN_CUE_MS)
        cues.add(Cue(startMs, end, text))
    }

    /**
     * Final cues with delay compensation and no overlap.
     *
     * 1.3.0: cues spoken during the first [offsetMs] of the session are all clamped
     * to 0 by the shift, so several of them started at the same instant. The old
     * pass only trimmed the previous cue to `start + 200 ms`, which still ran past
     * the next cue's start, and the opening subtitles overlapped in every player.
     * Now each cue starts after the previous one ends; a cue that would have to
     * shrink below a readable length pushes the next one later instead.
     */
    @Synchronized
    fun finalize(offsetMs: Int): List<Cue> {
        flush(lastMs)
        return CueTiming.arrange(cues, offsetMs.toLong())
    }

    private fun join(previous: String, next: String): String {
        if (previous.isEmpty()) return next.trimStart()
        if (previous.last().isWhitespace() || next.first().isWhitespace()) return previous + next
        if (NO_SPACE_BEFORE.containsMatchIn(next)) return previous + next
        return "$previous $next"
    }
}

/** Pure timing pass shared by [CaptionTrack.finalize]; unit tested. */
object CueTiming {

    const val MIN_CUE_MS = 700L
    const val MIN_VISIBLE_MS = 200L
    const val GAP_MS = 40L

    /**
     * Shifts every cue back by [offsetMs] (the model's latency) and lays them out
     * so that no two overlap:
     *  - a cue whose start had to be clamped to 0 (spoken during the first
     *    [offsetMs]) is placed right after the previous one with its full length,
     *    because those cues really were spoken one after another;
     *  - any other overlap trims the previous cue, and only when that would leave
     *    it shorter than [MIN_VISIBLE_MS] is the next cue moved later instead.
     */
    fun arrange(source: List<Cue>, offsetMs: Long): List<Cue> {
        val clamped = HashSet<Int>()
        val shifted = source.mapIndexed { index, cue ->
            val duration = maxOf(MIN_CUE_MS, cue.end - cue.start)
            val raw = cue.start - offsetMs
            if (raw < 0) clamped.add(index)
            Triple(index, maxOf(0L, raw), Cue(maxOf(0L, raw), maxOf(0L, raw) + duration, cue.text))
        }.sortedWith(compareBy<Triple<Int, Long, Cue>> { it.second }.thenBy { it.first })

        val out = ArrayList<Cue>(shifted.size)
        for (entry in shifted) {
            var current = entry.third
            val previous = out.lastOrNull()
            if (previous != null && current.start < previous.end + GAP_MS) {
                if (entry.first in clamped) {
                    val duration = current.end - current.start
                    val start = previous.end + GAP_MS
                    current = Cue(start, start + duration, current.text)
                } else {
                    val trimmedEnd = current.start - GAP_MS
                    if (trimmedEnd >= previous.start + MIN_VISIBLE_MS) {
                        out[out.size - 1] = previous.copy(end = trimmedEnd)
                    } else {
                        val keptEnd = minOf(previous.end, previous.start + MIN_VISIBLE_MS)
                        out[out.size - 1] = previous.copy(end = keptEnd)
                        val start = keptEnd + GAP_MS
                        current = Cue(start, maxOf(current.end, start + MIN_VISIBLE_MS), current.text)
                    }
                }
            }
            out.add(current)
        }
        return out
    }
}

object Subtitles {

    /** SRT file content: UTF-8 BOM + RTL-safe text (see [Bidi]). */
    fun srtFile(cues: List<Cue>): String = "\uFEFF" + toSrt(cues)

    /** WebVTT file content: UTF-8 BOM + RTL-safe text (see [Bidi]). */
    fun vttFile(cues: List<Cue>): String = "\uFEFF" + toVtt(cues)

    fun toSrt(cues: List<Cue>): String = cues.mapIndexed { index, cue ->
        "${index + 1}\n${stamp(cue.start, ",")} --> ${stamp(cue.end, ",")}\n${Bidi.forFile(cue.text)}\n"
    }.joinToString("\n")

    fun toVtt(cues: List<Cue>): String {
        val body = cues.joinToString("\n") { cue ->
            "${stamp(cue.start, ".")} --> ${stamp(cue.end, ".")}\n${Bidi.forFile(cue.text)}\n"
        }
        return "WEBVTT\n\n$body"
    }

    /**
     * Always ASCII digits. The old version formatted with the device locale, so on a
     * phone set to Persian/Arabic the timestamps came out as "۰۰:۰۰:۰۱,۵۰۰" and
     * players could not read the file at all.
     */
    private fun stamp(ms: Long, separator: String): String {
        val total = maxOf(0L, ms)
        val hours = total / 3600000
        val minutes = (total % 3600000) / 60000
        val seconds = (total % 60000) / 1000
        val millis = total % 1000
        return String.format(Locale.US, "%02d:%02d:%02d%s%03d", hours, minutes, seconds, separator, millis)
    }
}

/**
 * Right-to-left text for subtitle *files* (1.2.0) — the twin of `forFile` in the
 * extension's src/bidi.js.
 *
 * A saved SRT/VTT is plain text and players such as PotPlayer, VLC, MX Player,
 * MPC-HC or KMPlayer lay it out left-to-right: the full stop jumps to the start of a
 * Persian sentence and English words inside it move around. Every right-to-left line
 * is therefore wrapped in the widely supported embedding marks
 * RLM + RLE … PDF + RLM, Latin runs inside it get their own LRE … PDF, and sentence
 * punctuation stays outside the Latin run. Lines without right-to-left letters are
 * left untouched.
 */
object Bidi {
    private const val LRE = "\u202A"
    private const val RLE = "\u202B"
    private const val PDF = "\u202C"
    private const val RLM = "\u200F"

    private val CONTROLS = Regex("[\u200E\u200F\u202A-\u202E\u2066-\u2069]")
    private val RTL = Regex("[\u0590-\u05FF\u0600-\u06FF\u0700-\u074F\u0780-\u07BF\uFB1D-\uFDFF\uFE70-\uFEFC]")
    private val LATIN_RUN = Regex("[A-Za-z][A-Za-z0-9._'\u2019+#&/\\\\:-]*(?:[ \u00A0]+[A-Za-z0-9][A-Za-z0-9._'\u2019+#&/\\\\:-]*)*")
    private val TRAILING = Regex("[.,:;!?'\u2019/\\\\-]+$")
    private val NEWLINE = Regex("\r?\n")

    fun line(text: String): String {
        val clean = CONTROLS.replace(text, "").trim()
        if (clean.isEmpty() || !RTL.containsMatchIn(clean)) return clean
        val body = LATIN_RUN.replace(clean) { match ->
            val run = match.value
            val tail = TRAILING.find(run)?.value ?: ""
            val core = run.substring(0, run.length - tail.length)
            if (core.isEmpty()) run else LRE + core + PDF + tail
        }
        return RLM + RLE + body + PDF + RLM
    }

    /** Multi-line cue text; blank lines are dropped because a blank line ends an SRT block. */
    fun forFile(text: String): String {
        val lines = text.split(NEWLINE).map { line(it) }.filter { it.isNotEmpty() }
        return if (lines.isEmpty()) " " else lines.joinToString("\n")
    }
}
