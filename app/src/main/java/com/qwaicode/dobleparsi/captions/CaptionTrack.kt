/*
 * Doble Parsi V1.2.0 - live AI dubbing for Android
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

    /** Final cues with delay compensation and no overlap. */
    @Synchronized
    fun finalize(offsetMs: Int): List<Cue> {
        flush(lastMs)
        val shifted = cues.map { cue ->
            val duration = maxOf(MIN_CUE_MS, cue.end - cue.start)
            val start = maxOf(0L, cue.start - offsetMs)
            Cue(start, start + duration, cue.text)
        }.sortedBy { it.start }.toMutableList()

        for (i in 0 until shifted.size - 1) {
            if (shifted[i].end > shifted[i + 1].start) {
                val end = maxOf(shifted[i].start + 200L, shifted[i + 1].start - 40L)
                shifted[i] = shifted[i].copy(end = end)
            }
        }
        return shifted
    }

    private fun join(previous: String, next: String): String {
        if (previous.isEmpty()) return next.trimStart()
        if (previous.last().isWhitespace() || next.first().isWhitespace()) return previous + next
        if (NO_SPACE_BEFORE.containsMatchIn(next)) return previous + next
        return "$previous $next"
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
