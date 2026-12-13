/*
 * Doble Parsi V1.3.0 - live AI dubbing for Android
 * Engineered by QW-AI-Code
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi.audio

import android.content.Context
import android.media.AudioDeviceInfo
import android.media.AudioManager

/**
 * Why a volume could not be set (1.3.0). 1.2.0 swallowed every failure inside
 * runCatching, so "mute original" silently did nothing under Do Not Disturb, on
 * fixed-volume devices or when a player / Bluetooth reset the media volume.
 */
enum class VolumeProblem { FIXED_VOLUME, NOT_ALLOWED, NOT_APPLIED }

/**
 * Real mute for the original video sound — the Android twin of the extension's
 * `originalMonitorGain`.
 *
 * The media stream itself is set to 0 (or the chosen level) and restored afterwards.
 * The dub never plays on the media stream (see [DubPlayer]):
 *  • speaker: alarm stream, raised to an audible level for the session;
 *  • headset / earphones / Bluetooth: voice stream routed to that device only,
 *    set to the same loudness the user had for media on that device.
 * MediaProjection playback capture reads the audio before the stream volume is
 * applied, so the model still hears the original while it is muted.
 *
 * 1.2.0: Android keeps a separate volume per output (speaker, wired, Bluetooth…).
 * The old version only touched the device active at start, so plugging earphones
 * in mid-session brought the original back at full volume, and the speaker volume
 * could stay at 0 after the session. Volumes are now tracked per output, re-applied
 * when the route changes, and anything that could not be restored right away is
 * kept in [VolumeLedger] and restored as soon as that output is active again (also
 * after a crash).
 *
 * 1.3.0: every change is verified and failures are reported instead of being
 * swallowed; [enforce] re-applies the mute when a player or a Bluetooth device
 * resets the media volume; [stepDub] lets the hardware volume keys drive the dub.
 */
class OriginalVolume(
    context: Context,
    /** Called (on the caller's thread) when Android refuses a volume change. */
    private val onProblem: (VolumeProblem) -> Unit = {}
) {

    private val appContext = context.applicationContext
    private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager

    /** key -> saved original indexes, see [VolumeLedger.Entry]. */
    private val saved = HashMap<String, VolumeLedger.Entry>()
    private var currentKey = AudioRoute.KEY_SPEAKER
    private var personal = false
    private var engaged = false
    private var lastMuted = false
    private var lastFraction = -1f
    /** The media volume index this class last asked for, -1 before the first apply. */
    @Volatile private var expected = -1

    /** Call once when the session starts, with the output the dub plays on. */
    @Synchronized
    fun engage(route: AudioDeviceInfo?) {
        if (engaged) return
        engaged = true
        // Values left over from an interrupted session are the real originals.
        saved.putAll(VolumeLedger.load(appContext))
        adopt(route)
    }

    /** Headset plugged in / removed while dubbing: mute the new output the same way. */
    @Synchronized
    fun onRouteChanged(route: AudioDeviceInfo?) {
        if (!engaged) return
        adopt(route)
        applyLocked()
    }

    /** Volume of the device as a fraction (0..1) of its maximum. */
    fun currentFraction(): Float {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        return audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / max
    }

    /**
     * Applies the original video volume. [fraction] < 0 means "the volume the user had
     * when the session started"; [muted] forces 0.
     */
    @Synchronized
    fun apply(muted: Boolean, fraction: Float) {
        lastMuted = muted
        lastFraction = fraction
        if (!engaged) return
        applyLocked()
    }

    /**
     * Puts the media volume back to what the session wants if something else
     * (the player, a Bluetooth reconnect, the volume keys) moved it. Cheap when
     * nothing changed. Returns true when a correction was needed.
     */
    @Synchronized
    fun enforce(): Boolean {
        if (!engaged || expected < 0) return false
        val actual = runCatching { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(expected)
        if (actual == expected) return false
        applyLocked()
        return true
    }

    /** The media volume index the session currently wants, or -1. */
    fun expectedMusic(): Int = expected

    /** The stream the dub plays on for the current output (see [DubPlayer]). */
    fun dubStream(): Int = if (personal) AudioManager.STREAM_VOICE_CALL else AudioManager.STREAM_ALARM

    /**
     * One volume key press meant for the dub: raise or lower the dub's own stream
     * and show the system volume panel for it.
     */
    @Synchronized
    fun stepDub(direction: Int) {
        if (!engaged || direction == 0) return
        val adjust = if (direction > 0) AudioManager.ADJUST_RAISE else AudioManager.ADJUST_LOWER
        try {
            audioManager.adjustStreamVolume(dubStream(), adjust, AudioManager.FLAG_SHOW_UI)
        } catch (_: SecurityException) {
            onProblem(VolumeProblem.NOT_ALLOWED)
        } catch (_: Throwable) {
        }
    }

    /** Puts every stream back exactly as the user had it. */
    @Synchronized
    fun release() {
        if (!engaged) return
        engaged = false
        expected = -1
        saved.remove(currentKey)?.let { restore(it) }
        // Outputs that are not active right now get restored the next time they are.
        VolumeLedger.save(appContext, saved)
        saved.clear()
    }

    private fun adopt(route: AudioDeviceInfo?) {
        val key = AudioRoute.key(route)
        currentKey = key
        personal = AudioRoute.isPersonal(route)
        val entry = saved[key] ?: VolumeLedger.Entry(
            music = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        ).also { saved[key] = it }

        if (personal) {
            // Dub voice in the earphones as loud as the user's own media level there.
            val voiceMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_VOICE_CALL).coerceAtLeast(1)
            if (entry.voice < 0) entry.voice = audioManager.getStreamVolume(AudioManager.STREAM_VOICE_CALL)
            val musicMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
            val fraction = entry.music.toFloat() / musicMax
            val floor = maxOf(1, Math.round(voiceMax * 0.3f))
            val target = Math.round(fraction * voiceMax).coerceIn(floor, voiceMax)
            set(AudioManager.STREAM_VOICE_CALL, target, report = false)
        } else {
            if (entry.alarm < 0) entry.alarm = audioManager.getStreamVolume(AudioManager.STREAM_ALARM)
            val alarmMax = audioManager.getStreamMaxVolume(AudioManager.STREAM_ALARM)
            val audible = (alarmMax * 0.8f).toInt().coerceAtLeast(1)
            if (audioManager.getStreamVolume(AudioManager.STREAM_ALARM) < audible) {
                set(AudioManager.STREAM_ALARM, audible, report = false)
            }
        }
        VolumeLedger.save(appContext, saved)
    }

    private fun applyLocked() {
        val max = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
        val original = saved[currentKey]?.music ?: audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val target = when {
            lastMuted -> 0
            lastFraction < 0f -> original.coerceIn(0, max)
            else -> Math.round(lastFraction.coerceIn(0f, 1f) * max)
        }
        expected = target
        // Only a failed *mute* is worth telling the user about.
        val applied = set(AudioManager.STREAM_MUSIC, target, report = lastMuted)
        if (applied) {
            val actual = runCatching { audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) }.getOrDefault(target)
            expected = actual
        }
    }

    private fun restore(entry: VolumeLedger.Entry) {
        if (entry.music >= 0) set(AudioManager.STREAM_MUSIC, entry.music, report = false)
        if (entry.alarm >= 0) set(AudioManager.STREAM_ALARM, entry.alarm, report = false)
        if (entry.voice >= 0) set(AudioManager.STREAM_VOICE_CALL, entry.voice, report = false)
    }

    /**
     * Sets a stream volume and checks that it really took effect, retrying once.
     * Failures are reported through [onProblem] when [report] is set.
     */
    private fun set(stream: Int, volume: Int, report: Boolean): Boolean {
        if (audioManager.isVolumeFixed) {
            if (report) onProblem(VolumeProblem.FIXED_VOLUME)
            return false
        }
        val min = runCatching { audioManager.getStreamMinVolume(stream) }.getOrDefault(0)
        val max = runCatching { audioManager.getStreamMaxVolume(stream) }.getOrDefault(volume).coerceAtLeast(min)
        val target = volume.coerceIn(min, max)
        for (attempt in 0 until 2) {
            try {
                audioManager.setStreamVolume(stream, target, 0)
            } catch (_: SecurityException) {
                // Do Not Disturb / policy: retrying will not help.
                if (report) onProblem(VolumeProblem.NOT_ALLOWED)
                return false
            } catch (_: Throwable) {
                if (report) onProblem(VolumeProblem.NOT_APPLIED)
                return false
            }
            val actual = runCatching { audioManager.getStreamVolume(stream) }.getOrDefault(target)
            if (actual == target) return true
        }
        if (report) onProblem(VolumeProblem.NOT_APPLIED)
        return false
    }
}

/**
 * Persistent "volumes we still owe the user" list, per output.
 *
 * Written while a session runs, so even a crash or a force-stop cannot leave the
 * phone muted: [restorePending] runs when the app process starts and whenever an
 * output is connected or removed.
 */
object VolumeLedger {

    private const val PREFS = "volume_ledger"
    private const val KEY = "pending"

    class Entry(var music: Int = -1, var alarm: Int = -1, var voice: Int = -1)

    @Synchronized
    fun load(context: Context): Map<String, Entry> {
        val raw = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, null)
        if (raw.isNullOrBlank()) return emptyMap()
        val out = HashMap<String, Entry>()
        for (part in raw.split(';')) {
            val pieces = part.split(':')
            if (pieces.size != 2 || pieces[0].isBlank()) continue
            val values = pieces[1].split(',').map { it.trim().toIntOrNull() ?: -1 }
            if (values.size < 3) continue
            out[pieces[0]] = Entry(values[0], values[1], values[2])
        }
        return out
    }

    @Synchronized
    fun save(context: Context, entries: Map<String, Entry>) {
        val raw = entries.entries
            .filter { it.value.music >= 0 || it.value.alarm >= 0 || it.value.voice >= 0 }
            .joinToString(";") { "${it.key}:${it.value.music},${it.value.alarm},${it.value.voice}" }
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().apply {
            if (raw.isEmpty()) remove(KEY) else putString(KEY, raw)
        }.apply()
    }

    /**
     * Restores what is owed to the output that is active right now.
     * Must not run while a session owns the volumes ([sessionRunning]).
     */
    @Synchronized
    fun restorePending(context: Context, sessionRunning: Boolean) {
        if (sessionRunning) return
        val pending = HashMap(load(context))
        if (pending.isEmpty()) return
        val audioManager = context.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        val key = AudioRoute.key(AudioRoute.personalOutput(audioManager))
        val entry = pending.remove(key) ?: return
        fun set(stream: Int, volume: Int) {
            if (volume >= 0) runCatching { audioManager.setStreamVolume(stream, volume, 0) }
        }
        set(AudioManager.STREAM_MUSIC, entry.music)
        set(AudioManager.STREAM_ALARM, entry.alarm)
        set(AudioManager.STREAM_VOICE_CALL, entry.voice)
        save(context, pending)
    }
}
