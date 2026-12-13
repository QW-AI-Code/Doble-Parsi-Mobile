/*
 * Doble Parsi V1.3.0 - live AI dubbing for Android
 * Engineered by QW-AI-Code
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi.core

import android.content.Context
import com.qwaicode.dobleparsi.net.ModelDiscovery
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.security.MessageDigest
import java.util.Locale

/** What the model picker shows. */
data class ModelCatalog(
    /** Live models Google announced for the current key, newest first. */
    val discovered: List<String> = emptyList(),
    /** Models that appeared since the user last looked; shown with a "New" badge. */
    val fresh: List<String> = emptyList(),
    val checkedAt: Long = 0,
    val checking: Boolean = false,
    val lastKind: ModelDiscovery.Kind? = null
)

/**
 * Cache of the automatic Live model discovery (new in 1.3.0).
 *
 * The key itself is never written here: only a short SHA-256 fingerprint, so a
 * different key triggers a fresh check instead of reusing someone else's list.
 */
class ModelStore private constructor(context: Context) {

    companion object {
        private const val PREFS = "doble_parsi_models"
        private const val KEY_DISCOVERED = "discovered"
        private const val KEY_KNOWN = "known"
        private const val KEY_FRESH = "fresh"
        private const val KEY_CHECKED_AT = "checkedAt"
        private const val KEY_TAG = "keyTag"

        /** A new Live model is picked up within a few hours. */
        const val TTL_MS = 6 * 60 * 60 * 1000L

        @Volatile
        private var instance: ModelStore? = null

        fun get(context: Context): ModelStore =
            instance ?: synchronized(this) {
                instance ?: ModelStore(context).also { instance = it }
            }

        /** 16 hex characters of SHA-256(key); never the key. */
        fun keyTag(apiKey: String): String {
            val key = apiKey.trim()
            if (key.isEmpty()) return ""
            val digest = MessageDigest.getInstance("SHA-256").digest(key.toByteArray(Charsets.UTF_8))
            val out = StringBuilder()
            for (i in 0 until 8) out.append(String.format(Locale.US, "%02x", digest[i].toInt() and 0xFF))
            return out.toString()
        }

        private fun split(raw: String?): List<String> =
            raw.orEmpty().split('\n').mapNotNull { LiveModels.normalize(it) }.distinct()
    }

    private val prefs = context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
    private val lock = Any()
    private var checking = false

    private val _state = MutableStateFlow(read())
    val state: StateFlow<ModelCatalog> = _state.asStateFlow()

    private fun read(): ModelCatalog = ModelCatalog(
        discovered = split(prefs.getString(KEY_DISCOVERED, null)),
        fresh = split(prefs.getString(KEY_FRESH, null)),
        checkedAt = prefs.getLong(KEY_CHECKED_AT, 0L)
    )

    fun isStale(apiKey: String, now: Long = System.currentTimeMillis()): Boolean {
        val checkedAt = prefs.getLong(KEY_CHECKED_AT, 0L)
        val tag = prefs.getString(KEY_TAG, "").orEmpty()
        return tag != keyTag(apiKey) || checkedAt <= 0L || now - checkedAt >= TTL_MS || now < checkedAt
    }

    /**
     * Refreshes the list when it is stale (or always with [force]).
     * Blocking network call: run it on Dispatchers.IO. Returns the outcome, or
     * null when nothing had to be done.
     */
    fun refresh(apiKey: String, force: Boolean = false): ModelDiscovery.Kind? {
        if (apiKey.isBlank()) return ModelDiscovery.Kind.NO_KEY
        if (!force && !isStale(apiKey)) return null
        synchronized(lock) {
            if (checking) return null
            checking = true
        }
        _state.value = _state.value.copy(checking = true)
        try {
            val result = ModelDiscovery.fetch(apiKey)
            if (result.kind == ModelDiscovery.Kind.OK) {
                val tag = keyTag(apiKey)
                val sameKey = prefs.getString(KEY_TAG, "").orEmpty() == tag
                val firstCheck = prefs.getLong(KEY_CHECKED_AT, 0L) <= 0L
                val known = split(prefs.getString(KEY_KNOWN, null))
                val previousFresh = if (sameKey) split(prefs.getString(KEY_FRESH, null)) else emptyList()
                // The very first check only learns what exists; nothing is "new" yet.
                val newlySeen = if (firstCheck) emptyList() else LiveModels.fresh(result.models, known)
                val fresh = (previousFresh.filter { it in result.models } + newlySeen).distinct()
                val nextKnown = (known + result.models).distinct()
                prefs.edit()
                    .putString(KEY_DISCOVERED, result.models.joinToString("\n"))
                    .putString(KEY_KNOWN, nextKnown.joinToString("\n"))
                    .putString(KEY_FRESH, fresh.joinToString("\n"))
                    .putLong(KEY_CHECKED_AT, System.currentTimeMillis())
                    .putString(KEY_TAG, tag)
                    .apply()
                _state.value = ModelCatalog(
                    discovered = result.models,
                    fresh = fresh,
                    checkedAt = System.currentTimeMillis(),
                    checking = false,
                    lastKind = result.kind
                )
            } else {
                _state.value = _state.value.copy(checking = false, lastKind = result.kind)
            }
            return result.kind
        } catch (_: Throwable) {
            _state.value = _state.value.copy(checking = false, lastKind = ModelDiscovery.Kind.ERROR)
            return ModelDiscovery.Kind.ERROR
        } finally {
            synchronized(lock) { checking = false }
            if (_state.value.checking) _state.value = _state.value.copy(checking = false)
        }
    }

    /** The user saw the list: drop the "New" badges. */
    fun acknowledge() {
        if (_state.value.fresh.isEmpty()) return
        prefs.edit().remove(KEY_FRESH).apply()
        _state.value = _state.value.copy(fresh = emptyList())
    }
}
