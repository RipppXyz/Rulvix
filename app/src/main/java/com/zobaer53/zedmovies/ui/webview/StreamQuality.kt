package com.zobaer53.zedmovies.ui.webview

import android.app.ActivityManager
import android.content.Context
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import java.io.ByteArrayInputStream
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Batas tinggi video biar HP RAM kecil gak kewalahan (decode dan buffer 1080p itu berat):
 * RAM sekitar 3 GB ke bawah -> 720p, sekitar 2 GB ke bawah -> 480p, sisanya tanpa batas (0).
 */
internal fun maxVideoHeightForDevice(context: Context): Int = try {
    val manager = context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
    val info = ActivityManager.MemoryInfo()
    manager.getMemoryInfo(info)
    val gb = info.totalMem / (1024.0 * 1024.0 * 1024.0)
    when {
        manager.isLowRamDevice || gb <= 2.3 -> 480
        gb <= 3.3 -> 720
        else -> 0
    }
} catch (e: Exception) {
    0
}

/**
 * Playlist HLS utama (master) memuat daftar kualitas. Buang kualitas yang lebih tinggi dari
 * [maxHeight] biar player gak pernah milih 1080p. Return null (= biarkan apa adanya) kalau bukan
 * master playlist, resolusinya gak lengkap, cuma ada satu kualitas, atau gak ada yang perlu dibuang.
 */
internal fun capMasterPlaylist(text: String, maxHeight: Int): String? {
    if (maxHeight <= 0 || !text.trimStart().startsWith("#EXTM3U") || !text.contains("#EXT-X-STREAM-INF")) return null
    val lines = text.lines()
    class Variant(val infIndex: Int, val uriIndex: Int, val height: Int)
    val variants = ArrayList<Variant>()
    val resolution = Regex("RESOLUTION=(\\d+)x(\\d+)")
    var i = 0
    while (i < lines.size) {
        if (lines[i].startsWith("#EXT-X-STREAM-INF")) {
            val height = resolution.find(lines[i])?.groupValues?.get(2)?.toIntOrNull() ?: return null
            var j = i + 1
            while (j < lines.size && (lines[j].isBlank() || lines[j].startsWith("#"))) j++
            if (j >= lines.size) return null
            variants.add(Variant(i, j, height))
            i = j + 1
        } else {
            i++
        }
    }
    if (variants.size < 2) return null
    val keep = variants.filter { it.height <= maxHeight }.ifEmpty { listOf(variants.minByOrNull { it.height }!!) }
    if (keep.size == variants.size) return null
    val drop = HashSet<Int>()
    for (v in variants) {
        if (v !in keep) {
            drop.add(v.infIndex)
            drop.add(v.uriIndex)
        }
    }
    return lines.filterIndexed { index, _ -> index !in drop }.joinToString("\n")
}

private val playlistClient: OkHttpClient by lazy {
    OkHttpClient.Builder()
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(8, TimeUnit.SECONDS)
        .readTimeout(8, TimeUnit.SECONDS)
        .build()
}

/**
 * Ambil playlist sendiri dan kirim versi yang sudah dibatasi kualitasnya ke WebView.
 * Apa pun yang gak biasa (error, redirect, bukan master playlist) = return null, jadi
 * WebView memuatnya sendiri seperti biasa dan pemutaran gak terganggu.
 */
internal fun fetchCappedPlaylist(request: WebResourceRequest, maxHeight: Int): WebResourceResponse? {
    if (maxHeight <= 0 || request.method != "GET") return null
    return try {
        val url = request.url.toString()
        val builder = Request.Builder().url(url)
        for ((name, value) in request.requestHeaders) {
            if (!name.equals("Accept-Encoding", true) && !name.equals("Range", true)) builder.header(name, value)
        }
        if (request.requestHeaders.keys.none { it.equals("Cookie", true) }) {
            CookieManager.getInstance().getCookie(url)?.takeIf { it.isNotBlank() }?.let { builder.header("Cookie", it) }
        }
        playlistClient.newCall(builder.build()).execute().use { response ->
            if (response.code != 200) return null
            val body = response.body
            if (body.contentLength() > 512 * 1024) return null
            val capped = capMasterPlaylist(body.string(), maxHeight) ?: return null
            val origin = request.requestHeaders.entries.firstOrNull { it.key.equals("Origin", true) }?.value
            val headers = HashMap<String, String>()
            headers["Access-Control-Allow-Origin"] = origin ?: "*"
            if (origin != null) {
                headers["Access-Control-Allow-Credentials"] = "true"
                headers["Vary"] = "Origin"
            }
            headers["Cache-Control"] = "no-cache"
            WebResourceResponse(
                "application/vnd.apple.mpegurl", "utf-8", 200, "OK", headers,
                ByteArrayInputStream(capped.toByteArray(Charsets.UTF_8))
            )
        }
    } catch (e: Exception) {
        null
    }
}
