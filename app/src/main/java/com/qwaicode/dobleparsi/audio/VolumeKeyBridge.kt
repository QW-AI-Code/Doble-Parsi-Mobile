/*
 * Doble Parsi V1.3.0 - live AI dubbing for Android
 * Engineered by QW-AI-Code
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi.audio

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.Handler
import android.os.SystemClock
import androidx.core.content.ContextCompat
import kotlin.math.abs

/**
 * Hardware volume keys -> dub volume, while a session runs (new in 1.3.0).
 *
 * The bug: the dub plays on the alarm stream (speaker) or the voice stream
 * (earphones), but while YouTube & co. play, Android sends the volume keys to the
 * media stream - the very stream that is muted for the original. The keys
 * therefore changed (and un-muted) the original and the dub could only be changed
 * from inside the app.
 *
 * An app cannot take the volume keys away from another app, so the bridge watches
 * the system's VOLUME_CHANGED broadcast for the media stream instead: a one or two
 * step change that the session did not make itself is a key press. It is turned
 * into a step on the dub's own stream (with the system volume panel shown), and the
 * media stream is put back where the session wants it. Bigger jumps are not key
 * presses (a player or a Bluetooth device resetting the volume) and are simply
 * corrected. Inside the app, MainActivity points volumeControlStream at the dub
 * stream directly.
 */
class VolumeKeyBridge(
    context: Context,
    private val handler: Handler,
    private val onMusicChanged: (previous: Int, current: Int) -> Unit
) {

    companion object {
        const val ACTION = "android.media.VOLUME_CHANGED_ACTION"
        const val EXTRA_TYPE = "android.media.EXTRA_VOLUME_STREAM_TYPE"
        const val EXTRA_VALUE = "android.media.EXTRA_VOLUME_STREAM_VALUE"
        const val EXTRA_PREVIOUS = "android.media.EXTRA_PREV_VOLUME_STREAM_VALUE"

        /** Events right after registering can be a replay of an old change. */
        private const val ARM_DELAY_MS = 400L

        /** A key press moves the index by one step (two on some OEM builds). */
        private const val MAX_KEY_STEP = 2

        /** Pure decision, unit tested: is this media volume change a key press? */
        fun isKeyPress(previous: Int, current: Int, expected: Int): Boolean {
            if (current < 0 || current == expected) return false
            val base = if (previous >= 0) previous else expected
            if (base < 0) return false
            val delta = abs(current - base)
            return delta in 1..MAX_KEY_STEP
        }
    }

    private val appContext = context.applicationContext
    private var registered = false
    private var armedAt = 0L

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            val data = intent ?: return
            if (data.action != ACTION) return
            if (data.getIntExtra(EXTRA_TYPE, -1) != AudioManager.STREAM_MUSIC) return
            if (SystemClock.elapsedRealtime() - armedAt < ARM_DELAY_MS) return
            val current = data.getIntExtra(EXTRA_VALUE, -1)
            val previous = data.getIntExtra(EXTRA_PREVIOUS, -1)
            if (current < 0) return
            onMusicChanged(previous, current)
        }
    }

    fun start() {
        if (registered) return
        armedAt = SystemClock.elapsedRealtime()
        registered = runCatching {
            ContextCompat.registerReceiver(
                appContext,
                receiver,
                IntentFilter(ACTION),
                null,
                handler,
                ContextCompat.RECEIVER_NOT_EXPORTED
            )
            true
        }.getOrDefault(false)
    }

    fun stop() {
        if (!registered) return
        registered = false
        runCatching { appContext.unregisterReceiver(receiver) }
    }
}
