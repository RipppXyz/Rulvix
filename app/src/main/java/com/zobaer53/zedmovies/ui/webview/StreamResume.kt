package com.zobaer53.zedmovies.ui.webview

import android.net.Uri
import org.json.JSONArray

/**
 * Kalau player crash lalu dimuat ulang, alamat embed-nya masih bawa `?t=` dari awal nonton.
 * Fungsi ini ganti `t` itu dengan posisi terakhir dari data progres situs ([progressJson],
 * isi localStorage yang dikirim ke app), biar lanjut dari menit terakhir, bukan dari awal.
 * Alamat selain /embed, atau kalau datanya belum ada / sudah tamat / baru sebentar, dikembalikan apa adanya.
 */
internal fun withLatestResumeTime(url: String, progressJson: String?): String {
    if (progressJson.isNullOrBlank()) return url
    return try {
        val uri = Uri.parse(url)
        val segments = uri.pathSegments
        if (segments.firstOrNull() != "embed") return url
        val numbers = segments.drop(1).filter { it.all(Char::isDigit) && it.isNotEmpty() }
        if (numbers.isEmpty()) return url
        val isTv = numbers.size >= 3
        val list = JSONArray(progressJson)
        var seconds = 0L
        for (i in 0 until list.length()) {
            val item = list.optJSONObject(i) ?: continue
            if (item.optString("id") != numbers[0]) continue
            val sameKind = if (isTv) {
                item.optString("mediaType") == "tv" &&
                    item.optString("season") == numbers[1] &&
                    item.optString("episode") == numbers[2]
            } else {
                item.optString("mediaType") != "tv"
            }
            if (!sameKind) continue
            if (!item.optBoolean("completed", false)) seconds = item.optDouble("timestamp", 0.0).toLong()
            break
        }
        if (seconds <= 15) return url
        val builder = uri.buildUpon().clearQuery()
        uri.queryParameterNames.filter { it != "t" }.forEach { name ->
            uri.getQueryParameters(name).forEach { builder.appendQueryParameter(name, it) }
        }
        builder.appendQueryParameter("t", seconds.toString()).build().toString()
    } catch (e: Exception) {
        url
    }
}
