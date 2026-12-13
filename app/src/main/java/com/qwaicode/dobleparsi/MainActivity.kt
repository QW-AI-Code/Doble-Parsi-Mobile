/*
 * Doble Parsi V1.3.0 - live AI dubbing for Android
 * @QW-AI-Code on GitHub
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.media.AudioManager
import android.media.projection.MediaProjectionManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import android.view.View
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.os.LocaleListCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import com.qwaicode.dobleparsi.audio.AudioRoute
import com.qwaicode.dobleparsi.core.LiveModels
import com.qwaicode.dobleparsi.core.Loc
import com.qwaicode.dobleparsi.core.ModelStore
import com.qwaicode.dobleparsi.core.SettingsStore
import com.qwaicode.dobleparsi.core.UsageStore
import com.qwaicode.dobleparsi.media.MediaTitle
import com.qwaicode.dobleparsi.overlay.BubbleArm
import com.qwaicode.dobleparsi.service.DubService
import com.qwaicode.dobleparsi.service.Phase
import com.qwaicode.dobleparsi.service.SessionState
import com.qwaicode.dobleparsi.ui.AppLocale
import com.qwaicode.dobleparsi.ui.DobleParsiTheme
import com.qwaicode.dobleparsi.ui.DubScreen
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Doble Parsi - live AI dubbing for anything playing on the phone.
 * Built by QW-AI-Code - https://github.com/QW-AI-Code
 *
 * 1.3.0:
 *  - permissions are asked one after another (notifications -> microphone ->
 *    overlay -> capture). 1.2.0 fired all of them at once, and opening the overlay
 *    settings screen cancelled the dialogs that were still open on first run;
 *  - while a session runs, the hardware volume keys in this screen drive the dub's
 *    own stream (volumeControlStream), not the muted media stream;
 *  - the Live model list refreshes itself from Google (see [ModelStore]).
 */
class MainActivity : AppCompatActivity() {

    companion object {
        /** Set by the floating bubble: open, ask for capture consent, start at once. */
        const val EXTRA_QUICK_START = "com.qwaicode.dobleparsi.QUICK_START"

        /** Debounce for the automatic model check while the key is being typed. */
        private const val MODEL_CHECK_DELAY_MS = 1_500L
    }

    private lateinit var store: SettingsStore
    private lateinit var usage: UsageStore
    private lateinit var models: ModelStore

    /** Bumped every time the bubble asks for a new session. */
    private var quickStart by mutableStateOf(0)

    /**
     * One "Start dubbing" press walks through the missing permissions one by one.
     * Null when no start is in progress.
     */
    private class StartFlow {
        var notificationsAsked = false
        var overlayAsked = false
        var overlayPending = false
    }

    private var flow: StartFlow? = null

    private val notificationsLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { continueStart() }

    private val micLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            continueStart()
        } else {
            flow = null
            SessionState.update { it.copy(errorCode = "err.mic") }
        }
    }

    private val projectionLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        flow = null
        val data = result.data
        if (result.resultCode == RESULT_OK && data != null) {
            DubService.start(this, result.resultCode, data)
        } else {
            SessionState.update { it.copy(errorCode = "err.capture") }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WindowCompat.setDecorFitsSystemWindows(window, true)
        store = SettingsStore.get(this)
        usage = UsageStore.get(this)
        models = ModelStore.get(this)
        applyWindowDirection(store.value.uiLang)
        consumeQuickStart(intent)

        setContent {
            val settings by store.state.collectAsState()
            val state by SessionState.state.collectAsState()
            val usageSnapshot by usage.state.collectAsState()
            val catalog by models.state.collectAsState()
            val scope = rememberCoroutineScope()

            DobleParsiTheme {
                AppLocale(settings.uiLang) {
                    var needsNotificationAccess by remember {
                        mutableStateOf(!MediaTitle.isEnabled(this))
                    }

                    // The permission is granted in system Settings, so re-check it
                    // every time the user comes back to the app.
                    val lifecycleOwner = this@MainActivity
                    DisposableEffect(lifecycleOwner) {
                        val observer = LifecycleEventObserver { _, event ->
                            if (event == Lifecycle.Event.ON_RESUME) {
                                needsNotificationAccess = !MediaTitle.isEnabled(this@MainActivity)
                                restoreBubbleIfNeeded()
                                updateVolumeKeys()
                                resumeAfterOverlaySettings()
                            }
                        }
                        lifecycleOwner.lifecycle.addObserver(observer)
                        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
                    }

                    LaunchedEffect(settings.uiLang) { applyWindowDirection(settings.uiLang) }

                    // Volume keys follow the session: the dub's stream while dubbing.
                    LaunchedEffect(state.phase, settings.volumeKeysDub) { updateVolumeKeys() }

                    // New Live models appear on their own (debounced while typing the key).
                    LaunchedEffect(settings.apiKey, settings.autoModelUpdate) {
                        if (settings.autoModelUpdate && settings.apiKey.isNotBlank()) {
                            delay(MODEL_CHECK_DELAY_MS)
                            withContext(Dispatchers.IO) { models.refresh(settings.apiKey) }
                        }
                    }

                    // Tapping the idle bubble lands here: no extra tap in the app.
                    LaunchedEffect(quickStart) {
                        if (quickStart > 0 && !SessionState.isRunning) beginSession()
                    }

                    DubScreen(
                        settings = settings,
                        state = state,
                        usage = usageSnapshot,
                        catalog = catalog,
                        needsNotificationAccess = needsNotificationAccess && settings.useOriginalFilename,
                        onSettingsChange = { transform ->
                            store.update(transform)
                            // Only wake the service when there is something to update.
                            if (SessionState.isRunning || BubbleArm.isArmed(this)) {
                                DubService.syncSettings(this)
                            }
                        },
                        onToggleUiLang = {
                            val next = if (settings.uiLang == "fa") "en" else "fa"
                            store.update { it.copy(uiLang = next) }
                            applyWindowDirection(next)
                            AppCompatDelegate.setApplicationLocales(
                                LocaleListCompat.forLanguageTags(next)
                            )
                            if (SessionState.isRunning || BubbleArm.isArmed(this)) {
                                DubService.syncSettings(this)
                            }
                        },
                        onStart = { beginSession() },
                        onStop = { DubService.stop(this) },
                        onOpenNotificationAccess = {
                            runCatching {
                                startActivity(
                                    Intent(AndroidSettings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
                                )
                            }
                        },
                        onClearUsage = { usage.clearAll() },
                        onRefreshModels = {
                            val key = store.value.apiKey
                            scope.launch { withContext(Dispatchers.IO) { models.refresh(key, force = true) } }
                        },
                        onModelsSeen = { models.acknowledge() }
                    )
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeQuickStart(intent)
    }

    /** One shot: the extra is stripped so a rotation cannot start a second session. */
    private fun consumeQuickStart(source: Intent?) {
        val intent = source ?: return
        if (intent.getBooleanExtra(EXTRA_QUICK_START, false)) {
            intent.removeExtra(EXTRA_QUICK_START)
            quickStart += 1
        }
    }

    /** "Start dubbing": validate, then walk through the permissions. */
    private fun beginSession() {
        if (SessionState.isRunning || flow != null) return
        val settings = store.value
        SessionState.update { it.copy(errorCode = null, errorDetail = null, savedFiles = emptyList()) }
        when {
            settings.apiKey.isBlank() ->
                SessionState.update { it.copy(errorCode = "err.noKey") }

            !settings.livePlayback && !settings.saveAudio && !settings.saveSubtitle ->
                SessionState.update { it.copy(errorCode = "err.noOutput") }

            LiveModels.normalize(settings.translateModel) == null ->
                SessionState.update { it.copy(errorCode = "err.model") }

            else -> {
                flow = StartFlow()
                continueStart()
            }
        }
    }

    /**
     * Next missing permission, one at a time. Each launcher result (or the return
     * from the overlay settings screen) calls this again.
     */
    private fun continueStart() {
        val current = flow ?: return
        if (isFinishing || isDestroyed) {
            flow = null
            return
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !current.notificationsAsked &&
            ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            current.notificationsAsked = true
            notificationsLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            return
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
            return
        }

        if (store.value.showBubble && !current.overlayAsked && !AndroidSettings.canDrawOverlays(this)) {
            current.overlayAsked = true
            val opened = runCatching {
                startActivity(
                    Intent(
                        AndroidSettings.ACTION_MANAGE_OVERLAY_PERMISSION,
                        Uri.parse("package:$packageName")
                    )
                )
            }.isSuccess
            if (opened) {
                // Continue when the user comes back (granted or not: the bubble is optional).
                current.overlayPending = true
                return
            }
        }

        requestProjection()
    }

    /** Back from the overlay settings screen: carry on with the start. */
    private fun resumeAfterOverlaySettings() {
        val current = flow ?: return
        if (!current.overlayPending) return
        current.overlayPending = false
        continueStart()
    }

    private fun requestProjection() {
        val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager
        val launched = runCatching { projectionLauncher.launch(manager.createScreenCaptureIntent()) }.isSuccess
        if (!launched) {
            flow = null
            SessionState.update { it.copy(errorCode = "err.capture") }
        }
    }

    /**
     * Inside the app the volume keys go straight to the dub's stream while dubbing:
     * the alarm stream on the speaker, the voice stream with earphones (see DubPlayer).
     * Outside the app the service's volume key bridge does the same job.
     */
    private fun updateVolumeKeys() {
        val running = SessionState.state.value.phase != Phase.IDLE
        volumeControlStream = if (running && store.value.volumeKeysDub) {
            val audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
            if (AudioRoute.isPersonal(AudioRoute.personalOutput(audioManager))) {
                AudioManager.STREAM_VOICE_CALL
            } else {
                AudioManager.STREAM_ALARM
            }
        } else {
            AudioManager.USE_DEFAULT_STREAM_TYPE
        }
    }

    /**
     * The bubble is meant to survive sessions, so whenever the app is opened and the
     * user has armed it, make sure it is back on screen.
     */
    private fun restoreBubbleIfNeeded() {
        val settings = store.value
        if (!settings.showBubble || !settings.keepBubble) return
        if (!BubbleArm.isArmed(this)) return
        if (!AndroidSettings.canDrawOverlays(this)) return
        DubService.showBubble(this)
    }

    /** Keeps the window itself in sync with the chosen UI language. */
    private fun applyWindowDirection(lang: String) {
        val direction = if (Loc.isRtl(lang)) View.LAYOUT_DIRECTION_RTL else View.LAYOUT_DIRECTION_LTR
        window.decorView.layoutDirection = direction
        findViewById<View>(android.R.id.content)?.layoutDirection = direction
    }
}
