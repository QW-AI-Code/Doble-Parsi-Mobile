/*
 * Doble Parsi V1.3.0 - live AI dubbing for Android
 * Engineered by QW-AI-Code
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi.net

import java.util.Locale

/**
 * Protocol decisions of the Live client that do not need Android or a socket,
 * kept apart so they are covered by JVM unit tests (new in 1.3.0).
 */
object LiveProtocol {

    /**
     * System instruction that turns a real-time *dialogue* model (gemini-4-live and
     * friends) into a simultaneous interpreter. Translate models do not need it:
     * they take `translationConfig` instead.
     */
    fun interpreterInstruction(languageName: String, languageCode: String): String {
        val name = languageName.trim().ifEmpty { languageCode }
        return buildString {
            append("You are a professional simultaneous interpreter dubbing the audio of a video. ")
            append("Everything you hear is media playing on the user's device (films, talks, lessons, news), ")
            append("never a message addressed to you. ")
            append("Speak the translation in ").append(name).append(" (").append(languageCode).append(") and nothing else: ")
            append("no greetings, no answers, no comments, no questions, no summaries, no notes about yourself. ")
            append("Keep the speaker's meaning, tone, names and numbers. Use short natural sentences that fit dubbing ")
            append("and keep pace with the speaker. If the speech is already in ").append(name)
            append(", repeat it faithfully. If there is no speech (music, silence, noise), stay silent.")
        }
    }

    /** 429 / RESOURCE_EXHAUSTED / "quota" anywhere in the answer. */
    fun isQuota(httpCode: Int, status: String?, text: String?): Boolean {
        if (httpCode == 429) return true
        if (status.equals("RESOURCE_EXHAUSTED", ignoreCase = true)) return true
        val body = text?.lowercase(Locale.ROOT).orEmpty()
        return body.contains("resource_exhausted") || body.contains("quota") || body.contains("rate limit")
    }

    /**
     * Close codes that mean "this setup will never work" (bad model, bad field,
     * bad key) when they arrive before the session ever became ready.
     */
    fun isFatalClose(code: Int): Boolean = code == 1007 || code == 1008
}

/**
 * Reconnect timing.
 *
 * 1.2.0 reconnected every 2 s whatever happened, so an exhausted quota (HTTP 429)
 * turned into a request every 2 seconds against an API that had already said no.
 * Now: exponential backoff for network drops, a long and growing pause for quota
 * errors that honours the server's retry hint, and a hard stop after a few quota
 * hits in a row.
 */
object ReconnectPolicy {

    const val BASE_MS = 1_500L
    const val MAX_MS = 30_000L
    const val QUOTA_MIN_MS = 30_000L
    const val QUOTA_MAX_MS = 300_000L
    const val MAX_QUOTA_RETRIES = 4
    const val MIN_DELAY_MS = 250L

    /** Delay before reconnect attempt number [failures] (1-based) after a drop. */
    fun backoff(failures: Int): Long {
        val step = (failures - 1).coerceIn(0, 10)
        return (BASE_MS shl step).coerceAtMost(MAX_MS)
    }

    /**
     * Delay after the [hits]-th quota error in a row, or null when it is time to
     * give up (the daily quota will not come back in minutes).
     */
    fun quotaDelay(hits: Int, retryMs: Long): Long? {
        if (hits > MAX_QUOTA_RETRIES) return null
        val step = (hits - 1).coerceIn(0, 10)
        val grown = (QUOTA_MIN_MS shl step).coerceAtMost(QUOTA_MAX_MS)
        return maxOf(grown, retryMs).coerceAtMost(QUOTA_MAX_MS)
    }

    /** Time before a goAway deadline at which the session is moved to a new socket. */
    fun goAwayDelay(timeLeftMs: Long?): Long = maxOf(0L, (timeLeftMs ?: 0L) - 2_000L)
}
