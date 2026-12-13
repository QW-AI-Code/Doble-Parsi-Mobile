/*
 * Doble Parsi V1.3.0 - JVM unit tests
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 */
package com.qwaicode.dobleparsi

import com.qwaicode.dobleparsi.net.LiveProtocol
import com.qwaicode.dobleparsi.net.ReconnectPolicy
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReconnectPolicyTest {

    @Test
    fun dropsBackOffExponentiallyWithACap() {
        assertEquals(1_500L, ReconnectPolicy.backoff(1))
        assertEquals(3_000L, ReconnectPolicy.backoff(2))
        assertEquals(6_000L, ReconnectPolicy.backoff(3))
        assertEquals(24_000L, ReconnectPolicy.backoff(5))
        assertEquals(ReconnectPolicy.MAX_MS, ReconnectPolicy.backoff(6))
        assertEquals(ReconnectPolicy.MAX_MS, ReconnectPolicy.backoff(60))
    }

    @Test
    fun quotaErrorsWaitLongAndThenGiveUp() {
        assertEquals(30_000L, ReconnectPolicy.quotaDelay(1, 0))
        assertEquals(60_000L, ReconnectPolicy.quotaDelay(2, 0))
        assertEquals(240_000L, ReconnectPolicy.quotaDelay(4, 0))
        assertNull(ReconnectPolicy.quotaDelay(ReconnectPolicy.MAX_QUOTA_RETRIES + 1, 0))
        // The server's retry hint wins when it is longer, within the cap.
        assertEquals(90_000L, ReconnectPolicy.quotaDelay(1, 90_000))
        assertEquals(ReconnectPolicy.QUOTA_MAX_MS, ReconnectPolicy.quotaDelay(1, 9_000_000))
        // Never the 2 s loop of 1.2.0.
        assertTrue(ReconnectPolicy.quotaDelay(1, 0)!! >= 30_000L)
    }

    @Test
    fun goAwayMovesTwoSecondsEarly() {
        assertEquals(8_000L, ReconnectPolicy.goAwayDelay(10_000))
        assertEquals(0L, ReconnectPolicy.goAwayDelay(1_000))
        assertEquals(0L, ReconnectPolicy.goAwayDelay(null))
    }

    @Test
    fun quotaIsRecognisedEverywhere() {
        assertTrue(LiveProtocol.isQuota(429, null, null))
        assertTrue(LiveProtocol.isQuota(0, "RESOURCE_EXHAUSTED", null))
        assertTrue(LiveProtocol.isQuota(0, null, "You exceeded your current quota, retry in 21s"))
        assertFalse(LiveProtocol.isQuota(0, null, "connection reset"))
        assertTrue(LiveProtocol.isFatalClose(1008))
        assertFalse(LiveProtocol.isFatalClose(1011))
    }

    @Test
    fun interpreterInstructionNamesTheTargetLanguage() {
        val text = LiveProtocol.interpreterInstruction("Persian", "fa")
        assertTrue(text.contains("Persian (fa)"))
        assertTrue(text.contains("stay silent"))
        assertTrue(LiveProtocol.interpreterInstruction("", "de").contains("de (de)"))
    }
}
