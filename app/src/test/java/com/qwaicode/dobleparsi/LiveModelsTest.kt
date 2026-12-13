/*
 * Doble Parsi V1.3.0 - JVM unit tests
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 */
package com.qwaicode.dobleparsi

import com.qwaicode.dobleparsi.core.LiveModels
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LiveModelsTest {

    @Test
    fun gemini4LiveIsBuiltIn() {
        assertEquals(LiveModels.TRANSLATE_DEFAULT, LiveModels.BUILT_IN.first())
        assertTrue(LiveModels.BUILT_IN.contains("gemini-4-live"))
    }

    @Test
    fun idsAreNormalisedAndValidated() {
        assertEquals("gemini-4-live", LiveModels.normalize("  models/Gemini-4-Live "))
        assertNull(LiveModels.normalize(""))
        assertNull(LiveModels.normalize(null))
        assertNull(LiveModels.normalize("gemini 4"))
        assertNull(LiveModels.normalize("../etc"))
        assertNull(LiveModels.normalize("a/b"))
        assertNull(LiveModels.normalize("x".repeat(LiveModels.MAX_ID_LENGTH + 1)))
    }

    @Test
    fun modeFollowsTheModelFamily() {
        assertEquals(LiveModels.Mode.TRANSLATE, LiveModels.mode("gemini-3.5-live-translate-preview"))
        assertEquals(LiveModels.Mode.INTERPRET, LiveModels.mode("gemini-4-live"))
        assertTrue(LiveModels.isTranslate("future-live-translate"))
    }

    @Test
    fun onlyBidiModelsAreLiveCandidates() {
        assertTrue(LiveModels.isLiveCandidate("models/gemini-4-live", listOf("bidiGenerateContent")))
        assertFalse(LiveModels.isLiveCandidate("models/gemini-2.5-flash", listOf("generateContent")))
        assertFalse(LiveModels.isLiveCandidate("models/gemini-embedding-001", listOf("bidiGenerateContent")))
    }

    @Test
    fun newestFamilyComesFirst() {
        val sorted = LiveModels.sortNewestFirst(
            listOf("gemini-live-2.5-flash", "gemini-4-live-preview", "gemini-3.5-live-translate-preview", "gemini-4-live")
        )
        assertEquals(
            listOf("gemini-4-live", "gemini-4-live-preview", "gemini-3.5-live-translate-preview", "gemini-live-2.5-flash"),
            sorted
        )
        assertEquals(4.0, LiveModels.version("gemini-4-live"), 0.0)
        assertEquals(2.5, LiveModels.version("gemini-live-2.5-flash"), 0.0)
        assertEquals(0.0, LiveModels.version("custom"), 0.0)
    }

    @Test
    fun mergeKeepsBuiltInsDiscoveredCustomAndSelection() {
        val merged = LiveModels.merge(
            discovered = listOf("gemini-5-live", "gemini-4-live"),
            custom = listOf("my-model", "bad id"),
            selected = "other-model"
        )
        assertEquals(
            listOf("gemini-3.5-live-translate-preview", "gemini-4-live", "gemini-5-live", "my-model", "other-model"),
            merged
        )
    }

    @Test
    fun onlyUnseenModelsAreFresh() {
        val fresh = LiveModels.fresh(
            discovered = listOf("gemini-5-live", "gemini-4-live", "gemini-3.5-live-translate-preview", "gemini-4.5-live"),
            known = listOf("gemini-4.5-live")
        )
        assertEquals(listOf("gemini-5-live"), fresh)
    }

    @Test
    fun unusableSelectionFallsBackToTheDefault() {
        assertEquals(LiveModels.TRANSLATE_DEFAULT, LiveModels.resolve(null))
        assertEquals(LiveModels.TRANSLATE_DEFAULT, LiveModels.resolve("bad id"))
        assertEquals("gemini-4-live", LiveModels.resolve("models/gemini-4-live"))
    }
}
