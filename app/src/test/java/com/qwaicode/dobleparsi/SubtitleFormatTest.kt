/*
 * Doble Parsi V1.3.0 - JVM unit tests
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 */
package com.qwaicode.dobleparsi

import com.qwaicode.dobleparsi.captions.Bidi
import com.qwaicode.dobleparsi.captions.Cue
import com.qwaicode.dobleparsi.captions.Subtitles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Locale

class SubtitleFormatTest {

    @Test
    fun srtStampsUseAsciiDigitsOnAPersianPhone() {
        val previous = Locale.getDefault()
        try {
            Locale.setDefault(Locale("fa", "IR"))
            val srt = Subtitles.toSrt(listOf(Cue(0, 1500, "salam")))
            assertTrue(srt, srt.startsWith("1\n00:00:00,000 --> 00:00:01,500\nsalam"))
        } finally {
            Locale.setDefault(previous)
        }
    }

    @Test
    fun filesStartWithABom() {
        assertEquals('\uFEFF', Subtitles.srtFile(listOf(Cue(0, 1000, "a")))[0])
        assertTrue(Subtitles.vttFile(listOf(Cue(0, 1000, "a"))).startsWith("\uFEFFWEBVTT\n\n"))
    }

    @Test
    fun persianLinesAreWrappedForExternalPlayers() {
        val line = Bidi.line("این یک جمله است.")
        assertTrue(line.startsWith("\u200F\u202B"))
        assertTrue(line.endsWith("\u202C\u200F"))
        assertTrue(Bidi.line("از Node.js.").contains("\u202ANode.js\u202C."))
        assertEquals("hello world.", Bidi.line("hello world."))
    }
}
