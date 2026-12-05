package com.zobaer53.zedmovies.data.network.api

import okhttp3.Interceptor
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.json.JSONObject

/**
 * TMDB sering ngasih overview / biografi KOSONG kalau bahasanya bukan Inggris (belum ada terjemahan).
 * Interceptor ini: kalau ada yang kosong, minta versi bahasa Inggris halaman yang sama (1 request
 * tambahan) lalu isi yang kosong aja. Kalau gagal, respons asli dipakai apa adanya.
 */
internal class OverviewFallbackInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val request = chain.request()
        val response = chain.proceed(request)
        val language = request.url.queryParameter("language")
        if (language.isNullOrBlank() || language.startsWith("en", ignoreCase = true)) return response
        if (!response.isSuccessful || request.method != "GET") return response
        return try {
            val contentType = response.body.contentType()
            if (contentType?.subtype?.contains("json") != true) return response
            val text = response.peekBody(MAX_BYTES).string()
            val fixed = fillMissingText(chain, request, text) ?: return response
            response.newBuilder().body(fixed.toResponseBody(contentType)).build()
        } catch (e: Exception) {
            response
        }
    }

    private fun fillMissingText(chain: Interceptor.Chain, request: Request, text: String): String? {
        val json = JSONObject(text)
        val results = json.optJSONArray("results")
        if (results != null) {
            var anyMissing = false
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                if (isMissing(item, "overview")) anyMissing = true
            }
            if (!anyMissing) return null
            val english = fetchEnglish(chain, request) ?: return null
            val byId = HashMap<Int, String>()
            val englishResults = english.optJSONArray("results")
            if (englishResults != null) {
                for (i in 0 until englishResults.length()) {
                    val item = englishResults.optJSONObject(i) ?: continue
                    if (!isMissing(item, "overview") && item.has("overview")) {
                        byId[item.optInt("id")] = item.optString("overview")
                    }
                }
            }
            var changed = false
            for (i in 0 until results.length()) {
                val item = results.optJSONObject(i) ?: continue
                if (isMissing(item, "overview")) {
                    val replacement = byId[item.optInt("id")]
                    if (replacement != null) {
                        item.put("overview", replacement)
                        changed = true
                    }
                }
            }
            return if (changed) json.toString() else null
        }
        if (!json.has("id")) return null
        val fields = listOf("overview", "biography").filter { isMissing(json, it) }
        if (fields.isEmpty()) return null
        val english = fetchEnglish(chain, request) ?: return null
        var changed = false
        for (field in fields) {
            if (english.has(field) && !isMissing(english, field)) {
                json.put(field, english.optString(field))
                changed = true
            }
        }
        return if (changed) json.toString() else null
    }

    private fun isMissing(obj: JSONObject, key: String): Boolean =
        obj.has(key) && (obj.isNull(key) || obj.optString(key).isBlank())

    private fun fetchEnglish(chain: Interceptor.Chain, request: Request): JSONObject? {
        val url = request.url.newBuilder().setQueryParameter("language", "en-US").build()
        val response = chain.proceed(request.newBuilder().url(url).build())
        return response.use { if (it.isSuccessful) JSONObject(it.body.string()) else null }
    }

    private companion object {
        const val MAX_BYTES = 4L * 1024 * 1024
    }
}
