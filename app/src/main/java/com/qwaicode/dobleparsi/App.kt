/*
 * Doble Parsi V1.2.0 - live AI dubbing for Android
 * Engineered by QW-AI-Code
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi

import android.app.Application
import android.content.Context
import android.media.AudioManager
import android.os.Handler
import android.os.Looper
import androidx.appcompat.app.AppCompatDelegate
import androidx.core.os.LocaleListCompat
import com.qwaicode.dobleparsi.audio.AudioRoute
import com.qwaicode.dobleparsi.audio.VolumeLedger
import com.qwaicode.dobleparsi.core.SettingsStore
import com.qwaicode.dobleparsi.service.SessionState

/**
 * Doble Parsi for Android — live AI dubbing of any audio playing on the phone.
 * Built by QW-AI-Code — https://github.com/QW-AI-Code
 */
class App : Application() {

    override fun onCreate() {
        super.onCreate()
        runCatching {
            val tag = SettingsStore.get(this).value.uiLang
            val current = AppCompatDelegate.getApplicationLocales()
            if (current.isEmpty || current.toLanguageTags() != tag) {
                AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
            }
        }
        // Never leave the phone muted: give back any volume a previous session (or a
        // crash) still owes, and do it again whenever earphones come or go.
        runCatching {
            VolumeLedger.restorePending(this, SessionState.isRunning)
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            AudioRoute.watch(audioManager, Handler(Looper.getMainLooper())) {
                runCatching { VolumeLedger.restorePending(this, SessionState.isRunning) }
            }
        }
    }
}
