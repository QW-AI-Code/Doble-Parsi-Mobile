/*
 * Doble Parsi V1.3.0 - live AI dubbing for Android
 * Engineered by QW-AI-Code
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi.core

import java.util.Locale

/**
 * Live (BidiGenerateContent) model catalogue - new in 1.3.0.
 *
 * Three sources are merged into the list the user picks from:
 *  1. [BUILT_IN]: shipped with the app, so the list is never empty, even offline;
 *  2. models Google announces for the user's key (ListModels, filtered to the
 *     ones that support `bidiGenerateContent`, see [com.qwaicode.dobleparsi.net.ModelDiscovery]),
 *     refreshed on its own so a newly released Live model shows up without an app update;
 *  3. model IDs the user typed in by hand.
 *
 * Two families are handled differently on the wire (see [mode]):
 *  - translate models (`*-live-translate-*`) take `translationConfig` and replicate
 *    the original speaker's voice;
 *  - every other Live model (e.g. `gemini-4-live`) is a real-time dialogue model, so it
 *    is turned into a simultaneous interpreter with a system instruction.
 *
 * Pure Kotlin on purpose: it is unit tested on the JVM.
 */
object LiveModels {

    const val TRANSLATE_DEFAULT = "gemini-3.5-live-translate-preview"
    const val GEMINI_4_LIVE = "gemini-4-live"

    /** Always offered, in this order. The first one is the default. */
    val BUILT_IN: List<String> = listOf(TRANSLATE_DEFAULT, GEMINI_4_LIVE)

    const val MAX_ID_LENGTH = 120

    private val VALID_ID = Regex("^[a-z0-9][a-z0-9._-]*$")
    /** First numeric token: gemini-4-live -> 4, gemini-live-2.5-flash -> 2.5. */
    private val VERSION = Regex("(?:^|-)(\\d+(?:\\.\\d+)?)(?=-|$)")

    /** Live capable on paper, but no use for dubbing. */
    private val EXCLUDED = Regex("embedding|robotics|computer-use|image-generation")

    enum class Mode { TRANSLATE, INTERPRET }

    /**
     * Canonical model ID: trimmed, without the `models/` prefix, lower case.
     * Returns null for anything that is not a plausible model ID, so a typo can
     * never reach the WebSocket URL or the setup message.
     */
    fun normalize(raw: String?): String? {
        var id = raw?.trim().orEmpty()
        if (id.startsWith("models/")) id = id.removePrefix("models/")
        id = id.trim().lowercase(Locale.ROOT)
        if (id.isEmpty() || id.length > MAX_ID_LENGTH) return null
        if (!VALID_ID.matches(id)) return null
        return id
    }

    fun mode(model: String): Mode =
        if (model.lowercase(Locale.ROOT).contains("translate")) Mode.TRANSLATE else Mode.INTERPRET

    fun isTranslate(model: String): Boolean = mode(model) == Mode.TRANSLATE

    /** True for a ListModels entry that can run a Live (bidi) dubbing session. */
    fun isLiveCandidate(name: String, methods: Collection<String>): Boolean {
        val id = normalize(name) ?: return false
        if (EXCLUDED.containsMatchIn(id)) return false
        return methods.any { it.equals("bidiGenerateContent", ignoreCase = true) }
    }

    /** "gemini-4-live" -> 4.0, "gemini-3.5-live-translate-preview" -> 3.5, "gemini-live-2.5-flash" -> 2.5, none -> 0. */
    fun version(model: String): Double =
        VERSION.find(model)?.groupValues?.getOrNull(1)?.toDoubleOrNull() ?: 0.0

    private fun isPreview(model: String): Boolean =
        model.contains("preview") || model.contains("-exp")

    /** Newest family first; stable before preview inside a family; then by name. */
    fun sortNewestFirst(ids: Collection<String>): List<String> =
        ids.mapNotNull { normalize(it) }.distinct().sortedWith(
            compareByDescending<String> { version(it) }
                .thenBy { if (isPreview(it)) 1 else 0 }
                .thenBy { it }
        )

    /**
     * The list shown to the user: built-ins first (stable order), then what Google
     * announced, newest first, then the user's own IDs, and finally the selected
     * model even if it came from nowhere else (so the picker never loses it).
     */
    fun merge(discovered: Collection<String>, custom: Collection<String>, selected: String?): List<String> {
        val out = LinkedHashSet<String>()
        out.addAll(BUILT_IN)
        out.addAll(sortNewestFirst(discovered))
        custom.mapNotNull { normalize(it) }.forEach { out.add(it) }
        normalize(selected)?.let { out.add(it) }
        return out.toList()
    }

    /** Models in [discovered] that were never seen before ([known]) and are not built in. */
    fun fresh(discovered: Collection<String>, known: Collection<String>): List<String> {
        val seen = HashSet<String>()
        known.mapNotNull { normalize(it) }.forEach { seen.add(it) }
        seen.addAll(BUILT_IN)
        return sortNewestFirst(discovered).filter { it !in seen }
    }

    /** The selected model, or the default when the stored value is unusable. */
    fun resolve(selected: String?): String = normalize(selected) ?: TRANSLATE_DEFAULT
}
