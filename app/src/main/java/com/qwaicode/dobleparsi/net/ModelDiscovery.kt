/*
 * Doble Parsi V1.3.0 - live AI dubbing for Android
 * Engineered by QW-AI-Code
 *
 * Copyright (c) 2026 QW-AI-Code - https://github.com/QW-AI-Code
 * SPDX-FileCopyrightText: 2026 QW-AI-Code (github.com/QW-AI-Code)
 */
package com.qwaicode.dobleparsi.net

import com.qwaicode.dobleparsi.core.LiveModels
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

/**
 * Asks Google which Live models exist for this key (new in 1.3.0).
 *
 * `GET /v1beta/models` lists every model with its `supportedGenerationMethods`;
 * Live models are the ones that support `bidiGenerateContent`. This is what makes
 * a newly released Live model (gemini-4-live today, whatever comes next tomorrow)
 * appear in the picker on its own. Listing models costs no tokens.
 */
object ModelDiscovery {

    enum class Kind { OK, NO_KEY, BAD_KEY, QUOTA, OFFLINE, ERROR }

    data class Result(val kind: Kind, val models: List<String> = emptyList(), val listed: Int = 0)

    data class RemoteModel(val name: String, val methods: List<String>)

    data class Page(val models: List<RemoteModel>, val nextPageToken: String?)

    private const val BASE = "https://generativelanguage.googleapis.com/v1beta/models"
    private const val PAGE_SIZE = 1000
    private const val MAX_PAGES = 5

    private val http = OkHttpClient.Builder()
        .callTimeout(20, TimeUnit.SECONDS)
        .build()

    /** Blocking; call from a background dispatcher. */
    fun fetch(apiKey: String): Result {
        val key = apiKey.trim()
        if (key.isEmpty()) return Result(Kind.NO_KEY)

        val found = LinkedHashSet<String>()
        var listed = 0
        var pageToken: String? = null
        for (page in 0 until MAX_PAGES) {
            val token = pageToken
            val url = if (token.isNullOrEmpty()) {
                "$BASE?pageSize=$PAGE_SIZE"
            } else {
                "$BASE?pageSize=$PAGE_SIZE&pageToken=" + URLEncoder.encode(token, "UTF-8")
            }
            val request = Request.Builder()
                .url(url)
                .header("x-goog-api-key", key)
                .get()
                .build()
            val answer: Pair<Int, String> = try {
                http.newCall(request).execute().use { response ->
                    response.code to (response.body?.string().orEmpty())
                }
            } catch (_: Throwable) {
                return if (found.isEmpty()) Result(Kind.OFFLINE) else Result(Kind.OK, LiveModels.sortNewestFirst(found), listed)
            }
            val code = answer.first
            if (code != 200) {
                if (found.isNotEmpty()) break
                return Result(classify(code, answer.second))
            }
            val parsed = parsePage(answer.second) ?: return Result(Kind.ERROR)
            listed += parsed.models.size
            for (model in parsed.models) {
                if (LiveModels.isLiveCandidate(model.name, model.methods)) {
                    LiveModels.normalize(model.name)?.let { found.add(it) }
                }
            }
            pageToken = parsed.nextPageToken
            if (pageToken.isNullOrEmpty()) break
        }
        return Result(Kind.OK, LiveModels.sortNewestFirst(found), listed)
    }

    fun parsePage(body: String): Page? = try {
        val json = JSONObject(body)
        val array = json.optJSONArray("models") ?: JSONArray()
        val models = ArrayList<RemoteModel>()
        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val methodsJson = item.optJSONArray("supportedGenerationMethods")
            val methods = ArrayList<String>()
            if (methodsJson != null) {
                for (j in 0 until methodsJson.length()) methods.add(methodsJson.optString(j))
            }
            models.add(RemoteModel(item.optString("name"), methods))
        }
        val next = if (json.has("nextPageToken")) json.optString("nextPageToken") else ""
        Page(models, next.takeIf { it.isNotEmpty() && it != "null" })
    } catch (_: Throwable) {
        null
    }

    private fun classify(code: Int, body: String): Kind = when {
        LiveProtocol.isQuota(code, null, body) -> Kind.QUOTA
        code == 400 || code == 401 || code == 403 -> Kind.BAD_KEY
        else -> Kind.ERROR
    }
}
