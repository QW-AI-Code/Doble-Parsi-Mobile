/*
 * Doble Parsi V1.3.0 - live AI dubbing for Android
 * Source and releases: github.com/QW-AI-Code
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi.net

import android.os.Handler
import android.os.HandlerThread
import android.os.Looper
import android.util.Base64
import com.qwaicode.dobleparsi.core.LiveModels
import com.qwaicode.dobleparsi.core.UsageSample
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.WebSocket
import okhttp3.WebSocketListener
import okio.ByteString
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

/**
 * Gemini Live (BidiGenerateContent) client for simultaneous dubbing -
 * ported from src/live-client.js.
 *
 * In : PCM 16 bit mono 16 kHz.  Out: PCM 16 bit mono 24 kHz + transcripts.
 *
 * Two model families (1.3.0):
 *  - live translate models: `translationConfig`, the speaker's own voice is replicated;
 *  - real-time dialogue models such as gemini-4-live: a system instruction turns
 *    them into a simultaneous interpreter, barge-in is switched off
 *    (`NO_INTERRUPTION`) so the continuous speech of a video never cuts the dub,
 *    and context window compression keeps long videos inside the session limit.
 *
 * Threading: every socket event is handled on the private "gemini-live" thread, and
 * so is every [Listener] callback.
 *
 * 1.3.0 fixes:
 *  - [close] is now a fence: it returns only after the gemini-live thread has
 *    processed everything queued before it, and no callback runs after it. In
 *    1.2.0 the close was merely posted, so queued onAudio/onDubText callbacks could
 *    still fire while the service was resetting the player and finalising captions.
 *  - HTTP 429 / RESOURCE_EXHAUSTED no longer reconnects every 2 s: quota errors
 *    back off (30 s, 60 s, 120 s... honouring the server's retry hint) and stop
 *    after a few hits; ordinary drops use exponential backoff.
 *  - goAway uses its own timer. In 1.2.0 it set the shared reconnect flag, so a
 *    socket that dropped right after a goAway waited for the goAway deadline.
 *  - server-initiated closes are answered (onClosing), each socket is handled
 *    once, and a setup the server rejects is reported instead of retried forever.
 */
class GeminiLiveClient(
    private val apiKey: String,
    model: String,
    private val targetLanguageCode: String,
    private val targetLanguageName: String,
    private val sourceTranscription: Boolean,
    private val dubTranscription: Boolean,
    private val listener: Listener
) {

    interface Listener {
        fun onReady()
        fun onAudio(pcm: ByteArray, sampleRate: Int)
        fun onSourceText(text: String)
        fun onDubText(text: String)
        fun onInterrupted()
        fun onError(code: String, detail: String?)

        /** Token accounting straight from the server's usageMetadata block. */
        fun onUsage(sample: UsageSample)

        /** 429 / RESOURCE_EXHAUSTED: the project ran into a Gemini quota. */
        fun onQuota(message: String?, retryMs: Long)
    }

    private companion object {
        const val ENDPOINT =
            "wss://generativelanguage.googleapis.com/ws/google.ai.generativelanguage.v1beta.GenerativeService.BidiGenerateContent"
        const val INPUT_MIME = "audio/pcm;rate=16000"
        const val DEFAULT_OUTPUT_RATE = 24000
        const val MAX_PENDING_CHUNKS = 24
        const val CLOSE_WAIT_MS = 1_500L
    }

    private val model: String = LiveModels.resolve(model)
    private val mode: LiveModels.Mode = LiveModels.mode(this.model)

    private val http = OkHttpClient.Builder()
        .readTimeout(0, TimeUnit.MILLISECONDS)
        .pingInterval(20, TimeUnit.SECONDS)
        .build()

    private val thread = HandlerThread("gemini-live").apply { start() }
    private val handler = Handler(thread.looper)

    /** Written by [close] on any thread, read everywhere. */
    @Volatile private var closed = false

    // Everything below is only touched on the gemini-live thread.
    private var socket: WebSocket? = null
    private var generation = 0
    private var ready = false
    private var everReady = false
    private var resumptionHandle: String? = null
    private val pending = ArrayDeque<ByteArray>()
    private var failures = 0
    private var quotaHits = 0
    private var gaveUp = false

    private val reconnectTask = Runnable { reconnectNow() }
    private val goAwayTask = Runnable { reconnectNow() }

    fun connect() {
        handler.post { openSocket() }
    }

    private fun modelPath(): String = "models/$model"

    private fun openSocket() {
        if (closed || gaveUp) return
        val url = "$ENDPOINT?key=$apiKey"
        val request = Request.Builder().url(url).build()
        val currentGeneration = generation
        ready = false
        socket = http.newWebSocket(request, object : WebSocketListener() {

            override fun onOpen(webSocket: WebSocket, response: Response) {
                handler.post {
                    if (closed || currentGeneration != generation || webSocket !== socket) return@post
                    sendSetup()
                }
            }

            override fun onMessage(webSocket: WebSocket, text: String) {
                handler.post { handleMessage(text, webSocket, currentGeneration) }
            }

            override fun onMessage(webSocket: WebSocket, bytes: ByteString) {
                val text = bytes.utf8()
                handler.post { handleMessage(text, webSocket, currentGeneration) }
            }

            override fun onClosing(webSocket: WebSocket, code: Int, reason: String) {
                // Answer the server's close frame, otherwise onClosed never comes.
                runCatching { webSocket.close(1000, null) }
                handler.post { socketGone(webSocket, currentGeneration, code, reason, 0) }
            }

            override fun onClosed(webSocket: WebSocket, code: Int, reason: String) {
                handler.post { socketGone(webSocket, currentGeneration, code, reason, 0) }
            }

            override fun onFailure(webSocket: WebSocket, t: Throwable, response: Response?) {
                val httpCode = response?.code ?: 0
                val detail = response?.message?.takeIf { it.isNotBlank() } ?: t.message
                handler.post { socketGone(webSocket, currentGeneration, -1, detail, httpCode) }
            }
        })
    }

    private fun sendSetup() {
        val generationConfig = JSONObject()
            .put("responseModalities", JSONArray().put("AUDIO"))

        val setup = JSONObject().put("model", modelPath())

        if (mode == LiveModels.Mode.TRANSLATE) {
            generationConfig.put(
                "translationConfig",
                JSONObject()
                    .put("targetLanguageCode", targetLanguageCode)
                    .put("echoTargetLanguage", true)
            )
        } else {
            val instruction = LiveProtocol.interpreterInstruction(targetLanguageName, targetLanguageCode)
            setup.put(
                "systemInstruction",
                JSONObject().put("parts", JSONArray().put(JSONObject().put("text", instruction)))
            )
            // A video never stops talking: do not let new speech cut the dub off.
            setup.put(
                "realtimeInputConfig",
                JSONObject()
                    .put("activityHandling", "NO_INTERRUPTION")
                    .put(
                        "automaticActivityDetection",
                        JSONObject()
                            .put("silenceDurationMs", 500)
                            .put("prefixPaddingMs", 120)
                    )
            )
            setup.put("contextWindowCompression", JSONObject().put("slidingWindow", JSONObject()))
        }
        setup.put("generationConfig", generationConfig)

        if (sourceTranscription) setup.put("inputAudioTranscription", JSONObject())
        if (dubTranscription) setup.put("outputAudioTranscription", JSONObject())

        val resumption = JSONObject()
        resumptionHandle?.let { resumption.put("handle", it) }
        setup.put("sessionResumption", resumption)

        sendJson(JSONObject().put("setup", setup))
    }

    /** Queue safe audio push; chunks sent before setupComplete are replayed after it. */
    fun sendAudio(pcm16: ByteArray) {
        if (closed) return
        handler.post {
            if (closed) return@post
            if (!ready) {
                pending.addLast(pcm16)
                while (pending.size > MAX_PENDING_CHUNKS) pending.removeFirst()
                return@post
            }
            sendAudioNow(pcm16)
        }
    }

    /**
     * Tells the model the input stream has ended, so it speaks out whatever it
     * still holds instead of waiting for more audio (used when the user stops).
     */
    fun endAudio() {
        if (closed) return
        handler.post {
            if (closed || !ready) return@post
            sendJson(JSONObject().put("realtimeInput", JSONObject().put("audioStreamEnd", true)))
        }
    }

    private fun sendAudioNow(pcm16: ByteArray) {
        val audio = JSONObject()
            .put("data", Base64.encodeToString(pcm16, Base64.NO_WRAP))
            .put("mimeType", INPUT_MIME)
        sendJson(JSONObject().put("realtimeInput", JSONObject().put("audio", audio)))
    }

    private fun sendJson(payload: JSONObject) {
        socket?.send(payload.toString())
    }

    private fun isCurrent(webSocket: WebSocket, currentGeneration: Int): Boolean =
        !closed && currentGeneration == generation && webSocket === socket

    private fun handleMessage(text: String, webSocket: WebSocket, currentGeneration: Int) {
        if (!isCurrent(webSocket, currentGeneration)) return

        val message = try {
            JSONObject(text)
        } catch (_: Throwable) {
            return
        }

        // Usage metadata can ride along with any server message.
        val usage = message.optJSONObject("usageMetadata") ?: message.optJSONObject("usage_metadata")
        if (usage != null) {
            val sample = parseUsage(usage)
            if (!sample.isEmpty) listener.onUsage(sample)
        }

        message.optJSONObject("error")?.let { error ->
            val detail = error.optString("message")
            val status = error.optString("status")
            val code = error.optInt("code")
            when {
                LiveProtocol.isQuota(code, status, detail) -> {
                    dropSocket()
                    onQuotaHit(detail, retryDelayOf(error, detail))
                }
                !everReady -> {
                    // The setup itself was refused (unknown model, bad field, bad key).
                    dropSocket()
                    giveUp("err.setup", detail)
                }
                else -> listener.onError("err.api", detail)
            }
            return
        }

        val resumption = message.optJSONObject("sessionResumptionUpdate")
            ?: message.optJSONObject("session_resumption_update")
        if (resumption != null) {
            val handle = resumption.optString("newHandle").ifEmpty { resumption.optString("new_handle") }
            if (resumption.optBoolean("resumable") && handle.isNotEmpty()) resumptionHandle = handle
        }

        val goAway = message.optJSONObject("goAway") ?: message.optJSONObject("go_away")
        if (goAway != null) {
            val left = secondsToMs(goAway.optString("timeLeft").ifEmpty { goAway.optString("time_left") })
            handler.removeCallbacks(goAwayTask)
            handler.postDelayed(goAwayTask, ReconnectPolicy.goAwayDelay(left))
        }

        if (message.has("setupComplete") || message.has("setup_complete")) {
            ready = true
            everReady = true
            failures = 0
            quotaHits = 0
            listener.onReady()
            val queued = ArrayList(pending)
            pending.clear()
            queued.forEach { sendAudioNow(it) }
            return
        }

        val content = message.optJSONObject("serverContent")
            ?: message.optJSONObject("server_content")
            ?: return

        // A cut turn must reset the byte carry, otherwise the next sample is read
        // at the wrong offset and the audio turns to noise.
        if (content.optBoolean("interrupted")) {
            listener.onInterrupted()
            return
        }

        val sourceText = content.optJSONObject("inputTranscription")
            ?: content.optJSONObject("input_transcription")
        sourceText?.optString("text")?.takeIf { it.isNotBlank() }?.let { listener.onSourceText(it) }

        val dubText = content.optJSONObject("outputTranscription")
            ?: content.optJSONObject("output_transcription")
        dubText?.optString("text")?.takeIf { it.isNotBlank() }?.let { listener.onDubText(it) }

        val turn = content.optJSONObject("modelTurn") ?: content.optJSONObject("model_turn")
        val parts = turn?.optJSONArray("parts") ?: return
        for (i in 0 until parts.length()) {
            if (!isCurrent(webSocket, currentGeneration)) return
            val part = parts.optJSONObject(i) ?: continue
            val inline = part.optJSONObject("inlineData") ?: part.optJSONObject("inline_data") ?: continue
            val data = inline.optString("data")
            if (data.isEmpty()) continue
            val mime = inline.optString("mimeType").ifEmpty { inline.optString("mime_type") }
            val bytes = try {
                Base64.decode(data, Base64.DEFAULT)
            } catch (_: Throwable) {
                continue
            }
            listener.onAudio(bytes, rateOf(mime))
        }
    }

    /**
     * One socket went away (closed by the server, failed, or refused at the HTTP
     * handshake). Handled once per socket: later events of the same socket see a
     * different [socket] and are ignored.
     */
    private fun socketGone(webSocket: WebSocket, currentGeneration: Int, code: Int, reason: String?, httpCode: Int) {
        if (!isCurrent(webSocket, currentGeneration)) return
        val wasEverReady = everReady
        socket = null
        ready = false
        generation += 1
        // A drop right after a goAway reconnects now, not when the goAway timer fires.
        handler.removeCallbacks(goAwayTask)

        if (LiveProtocol.isQuota(httpCode, null, reason)) {
            onQuotaHit(reason, 0L)
            return
        }
        if (!wasEverReady && (LiveProtocol.isFatalClose(code) || httpCode == 400 || httpCode == 401 ||
                httpCode == 403 || httpCode == 404)
        ) {
            giveUp("err.setup", reason)
            return
        }
        failures += 1
        listener.onError("err.socket", reason)
        scheduleReconnect(ReconnectPolicy.backoff(failures))
    }

    private fun onQuotaHit(detail: String?, retryMs: Long) {
        quotaHits += 1
        listener.onQuota(detail, retryMs)
        listener.onError("err.quota", detail)
        val delay = ReconnectPolicy.quotaDelay(quotaHits, retryMs)
        if (delay == null) {
            gaveUp = true
            handler.removeCallbacks(reconnectTask)
            return
        }
        scheduleReconnect(delay)
    }

    private fun giveUp(code: String, detail: String?) {
        gaveUp = true
        handler.removeCallbacks(reconnectTask)
        handler.removeCallbacks(goAwayTask)
        pending.clear()
        listener.onError(code, detail)
    }

    /** Closes the current socket on purpose; its late events are ignored. */
    private fun dropSocket() {
        val previous = socket
        socket = null
        ready = false
        generation += 1
        handler.removeCallbacks(goAwayTask)
        runCatching { previous?.close(1000, "reconnect") }
    }

    /** ai.google.dev/api/live#UsageMetadata */
    private fun parseUsage(usage: JSONObject): UsageSample {
        val prompt = usage.optInt("promptTokenCount", usage.optInt("prompt_token_count"))
        val response = maxOf(
            usage.optInt("responseTokenCount", usage.optInt("response_token_count")),
            usage.optInt("candidatesTokenCount", usage.optInt("candidates_token_count"))
        )
        val total = usage.optInt("totalTokenCount", usage.optInt("total_token_count"))
        val thoughts = usage.optInt("thoughtsTokenCount", usage.optInt("thoughts_token_count"))
        val cached = usage.optInt("cachedContentTokenCount", usage.optInt("cached_content_token_count"))

        val promptDetails = usage.optJSONArray("promptTokensDetails")
            ?: usage.optJSONArray("prompt_tokens_details")
        val responseDetails = usage.optJSONArray("responseTokensDetails")
            ?: usage.optJSONArray("response_tokens_details")
            ?: usage.optJSONArray("candidatesTokensDetails")
            ?: usage.optJSONArray("candidates_tokens_details")

        var audioIn = 0
        var audioOut = 0
        var text = 0
        promptDetails?.let { array ->
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val count = item.optInt("tokenCount", item.optInt("token_count"))
                when (item.optString("modality").uppercase()) {
                    "AUDIO" -> audioIn += count
                    "TEXT" -> text += count
                }
            }
        }
        responseDetails?.let { array ->
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val count = item.optInt("tokenCount", item.optInt("token_count"))
                when (item.optString("modality").uppercase()) {
                    "AUDIO" -> audioOut += count
                    "TEXT" -> text += count
                }
            }
        }

        return UsageSample(
            promptTokens = prompt,
            responseTokens = response,
            totalTokens = if (total > 0) total else prompt + response,
            thoughtTokens = thoughts,
            cachedTokens = cached,
            audioInTokens = audioIn,
            audioOutTokens = audioOut,
            textTokens = text
        )
    }

    /** google.rpc.RetryInfo ("49s") or the retry hint inside the message text. */
    private fun retryDelayOf(error: JSONObject, detail: String?): Long {
        val details = error.optJSONArray("details")
        if (details != null) {
            for (i in 0 until details.length()) {
                val item = details.optJSONObject(i) ?: continue
                val delay = item.optString("retryDelay").ifEmpty { item.optString("retry_delay") }
                secondsToMs(delay)?.let { return it }
            }
        }
        val match = Regex("retry in (\\d+(?:\\.\\d+)?)s", RegexOption.IGNORE_CASE).find(detail.orEmpty())
        return match?.groupValues?.get(1)?.toDoubleOrNull()?.let { (it * 1000).toLong() } ?: 0L
    }

    private fun rateOf(mime: String?): Int {
        val match = Regex("rate=(\\d+)").find(mime ?: "") ?: return DEFAULT_OUTPUT_RATE
        return match.groupValues[1].toIntOrNull()?.takeIf { it > 0 } ?: DEFAULT_OUTPUT_RATE
    }

    private fun secondsToMs(value: String?): Long? {
        val match = Regex("^(\\d+(?:\\.\\d+)?)s$").find(value?.trim().orEmpty()) ?: return null
        return (match.groupValues[1].toDouble() * 1000).toLong()
    }

    private fun scheduleReconnect(delayMs: Long) {
        if (closed || gaveUp) return
        handler.removeCallbacks(reconnectTask)
        handler.postDelayed(reconnectTask, maxOf(ReconnectPolicy.MIN_DELAY_MS, delayMs))
    }

    private fun reconnectNow() {
        if (closed || gaveUp) return
        handler.removeCallbacks(reconnectTask)
        handler.removeCallbacks(goAwayTask)
        val previous = socket
        socket = null
        ready = false
        generation += 1
        runCatching { previous?.close(1000, "reconnect") }
        openSocket()
    }

    /**
     * Ends the session. Blocks (at most [CLOSE_WAIT_MS]) until the gemini-live
     * thread has drained everything queued before this call; after it returns no
     * [Listener] callback can run any more. Safe to call more than once and from
     * any thread, including the gemini-live thread itself.
     */
    fun close() {
        if (closed) return
        closed = true
        val done = CountDownLatch(1)
        val posted = handler.post {
            try {
                ready = false
                generation += 1
                handler.removeCallbacks(reconnectTask)
                handler.removeCallbacks(goAwayTask)
                runCatching { socket?.close(1000, "session finished") }
                socket = null
                pending.clear()
            } finally {
                done.countDown()
            }
            runCatching { http.dispatcher.executorService.shutdown() }
            thread.quitSafely()
        }
        if (posted && Looper.myLooper() != thread.looper) {
            runCatching { done.await(CLOSE_WAIT_MS, TimeUnit.MILLISECONDS) }
        }
    }
}
