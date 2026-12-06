package com.zobaer53.zedmovies.ui.live

import java.io.IOException
import java.net.URI
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Cek apakah alamat HLS itu siaran LANGSUNG beneran, bukan video biasa. Playlist video biasa
 * (iklan, promo yang diputar ulang, klip "channel offline") selalu punya `#EXT-X-ENDLIST` atau
 * bertipe VOD; siaran langsung gak pernah punya itu. Ini yang bikin SCTV muter iklan Shopee dan
 * channel lain muter promo channel lain.
 */
internal object LiveHls {

    /**
     * @param allowOnError kalau pengecekan gagal (jaringan/HTTP error): true = anggap hidup (dipakai
     * buat stream tangkapan halaman web yang kadang butuh header lain), false = anggap mati.
     */
    fun isLive(
        client: OkHttpClient,
        url: String,
        referrer: String?,
        userAgent: String?,
        cookie: String?,
        allowOnError: Boolean
    ): Boolean = try {
        val text = fetch(client, url, referrer, userAgent, cookie)
        when {
            !text.contains("#EXTM3U") -> false
            text.contains("#EXT-X-STREAM-INF") -> {
                // Playlist induk: cek salah satu kualitasnya (yang pertama).
                val variant = firstVariant(text)
                if (variant == null) true else isLiveMedia(fetch(client, resolve(url, variant), referrer, userAgent, cookie))
            }
            else -> isLiveMedia(text)
        }
    } catch (e: Exception) {
        allowOnError
    }

    /**
     * Sama seperti [isLive] tapi balikin ALASAN kalau gagal (null = siaran langsung yang sehat).
     * Dipakai buat nunjukin kenapa sebuah sumber dilewat di layar error pemutar.
     */
    fun whyNotLive(client: OkHttpClient, url: String, referrer: String?, userAgent: String?, cookie: String?): String? = try {
        val text = fetch(client, url, referrer, userAgent, cookie)
        when {
            !text.contains("#EXTM3U") -> "bukan playlist HLS"
            text.contains("#EXT-X-STREAM-INF") -> {
                val variant = firstVariant(text)
                if (variant == null || isLiveMedia(fetch(client, resolve(url, variant), referrer, userAgent, cookie))) null
                else "video biasa, bukan siaran langsung"
            }
            isLiveMedia(text) -> null
            else -> "video biasa, bukan siaran langsung"
        }
    } catch (e: Exception) {
        when (e) {
            is java.net.UnknownHostException -> "server gak ketemu"
            is java.io.InterruptedIOException -> "kelamaan nyahut (timeout)"
            else -> e.message?.take(40) ?: e.javaClass.simpleName
        }
    }

    private fun isLiveMedia(text: String): Boolean =
        text.contains("#EXTM3U") &&
            !text.contains("#EXT-X-ENDLIST") &&
            !text.contains("#EXT-X-PLAYLIST-TYPE:VOD")

    private fun firstVariant(master: String): String? {
        val lines = master.lines()
        val i = lines.indexOfFirst { it.startsWith("#EXT-X-STREAM-INF") }
        if (i < 0) return null
        return lines.drop(i + 1).map { it.trim() }.firstOrNull { it.isNotEmpty() && !it.startsWith("#") }
    }

    private fun resolve(base: String, ref: String): String =
        try { URI(base).resolve(ref).toString() } catch (e: Exception) { ref }

    private fun fetch(client: OkHttpClient, url: String, referrer: String?, userAgent: String?, cookie: String?): String {
        val builder = Request.Builder().url(url)
            .header("User-Agent", userAgent ?: LivePlayerActivity.BrowserUserAgent)
        referrer?.let {
            builder.header("Referer", it)
            Regex("""^(https?://[^/?#]+)""").find(it)?.groupValues?.get(1)?.let { origin -> builder.header("Origin", origin) }
        }
        cookie?.let { builder.header("Cookie", it) }
        client.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            // Cukup bagian awal; playlist siaran langsung kecil.
            return response.peekBody(65_536).string()
        }
    }
}
