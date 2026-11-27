/*
 * Doble Parsi V1.2.0 - live AI dubbing for Android
 * Source and releases: github.com/QW-AI-Code
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi.audio

import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioManager
import android.os.Handler

/**
 * Which output the user is actually listening on: the phone speaker or a personal
 * device (wired headset / headphones, USB-C earbuds, Bluetooth A2DP / LE audio,
 * hearing aid).
 *
 * Why this exists (fixed in 1.2.0): the dub used to play on the alarm stream only.
 * Android deliberately duplicates the alarm stream to the loudspeaker *and* the
 * headset, so with earphones in, the dub kept coming out of the phone speaker, and
 * inside the earphones the policy attenuated it down to the (muted) media level.
 * With a personal output connected the dub is now routed explicitly to that device
 * only (see [DubPlayer]).
 */
object AudioRoute {

    /** AudioDeviceInfo.TYPE_BLE_HEADSET (API 31), inlined so older SDK levels stay safe. */
    private const val TYPE_BLE_HEADSET = 26

    /** Stable key per kind of output, used for per-device volume bookkeeping. */
    const val KEY_SPEAKER = "speaker"

    /**
     * The personal output currently connected, or null when only the built-in
     * speaker/earpiece is available. Order follows AOSP's media routing priority.
     */
    fun personalOutput(audioManager: AudioManager): AudioDeviceInfo? {
        val devices = runCatching { audioManager.getDevices(AudioManager.GET_DEVICES_OUTPUTS) }
            .getOrNull() ?: return null
        var best: AudioDeviceInfo? = null
        var bestRank = Int.MAX_VALUE
        for (device in devices) {
            val rank = rank(device.type)
            if (rank < bestRank) {
                best = device
                bestRank = rank
            }
        }
        return best
    }

    fun isPersonal(device: AudioDeviceInfo?): Boolean = device != null && rank(device.type) != Int.MAX_VALUE

    /** Volume index bookkeeping key (Android keeps one volume per output type). */
    fun key(device: AudioDeviceInfo?): String = when (device?.type) {
        null -> KEY_SPEAKER
        AudioDeviceInfo.TYPE_WIRED_HEADSET, AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> "wired"
        AudioDeviceInfo.TYPE_USB_HEADSET, AudioDeviceInfo.TYPE_USB_DEVICE -> "usb"
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> "a2dp"
        AudioDeviceInfo.TYPE_HEARING_AID -> "hearing"
        TYPE_BLE_HEADSET -> "ble"
        else -> KEY_SPEAKER
    }

    private fun rank(type: Int): Int = when (type) {
        AudioDeviceInfo.TYPE_HEARING_AID -> 0
        TYPE_BLE_HEADSET -> 1
        AudioDeviceInfo.TYPE_BLUETOOTH_A2DP -> 2
        AudioDeviceInfo.TYPE_WIRED_HEADPHONES -> 3
        AudioDeviceInfo.TYPE_WIRED_HEADSET -> 4
        AudioDeviceInfo.TYPE_USB_HEADSET -> 5
        AudioDeviceInfo.TYPE_USB_DEVICE -> 6
        else -> Int.MAX_VALUE
    }

    /**
     * Calls [onChange] (debounced, on [handler]) whenever a headset/earphone is
     * plugged in, paired or removed. Returns the callback so it can be unregistered.
     */
    fun watch(audioManager: AudioManager, handler: Handler, onChange: () -> Unit): AudioDeviceCallback {
        val fire = Runnable { onChange() }
        val callback = object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<out AudioDeviceInfo>?) {
                if (addedDevices.isNullOrEmpty()) return
                handler.removeCallbacks(fire)
                handler.postDelayed(fire, SETTLE_MS)
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<out AudioDeviceInfo>?) {
                if (removedDevices.isNullOrEmpty()) return
                handler.removeCallbacks(fire)
                handler.postDelayed(fire, SETTLE_MS)
            }
        }
        audioManager.registerAudioDeviceCallback(callback, handler)
        return callback
    }

    /** Lets the audio policy finish re-routing before volumes are read or written. */
    const val SETTLE_MS = 600L
}
