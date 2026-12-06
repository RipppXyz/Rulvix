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

    /** Hasil cek sebuah sumber: [why] null = siaran langsung sehat; [height] = resolusi tertinggi (0 kalau gak disebut). */
    class LiveProbe(val why: String?, val height: Int, val resolvedUrl: String? = null, val master: Boolean = false)

    /**
     * Cek apakah alamat HLS itu siaran langsung, sekalian baca resolusi tertinggi dari playlist induk
     * (RESOLUTION=1280x720 -> 720) supaya pemutar bisa milih sumber yang gambarnya paling tajam.
     */
    fun probe(client: OkHttpClient, url: String, referrer: String?, userAgent: String?, cookie: String?): LiveProbe = try {
        val text = fetch(client, url, referrer, userAgent, cookie)
        when {
            !text.contains("#EXTM3U") -> LiveProbe("bukan playlist HLS", 0)
            text.contains("#EXT-X-STREAM-INF") -> {
                val height = maxHeight(text)
                val variant = firstVariant(text)
                if (variant == null || isLiveMedia(fetch(client, resolve(url, variant), referrer, userAgent, cookie))) LiveProbe(null, height, null, true)
                else LiveProbe("video biasa, bukan siaran langsung", height, null, true)
            }
            isLiveMedia(text) -> LiveProbe(null, 0)
            else -> LiveProbe("video biasa, bukan siaran langsung", 0)
        }
    } catch (e: Exception) {
        LiveProbe(
            when (e) {
                is java.net.UnknownHostException -> "server gak ketemu"
                is java.io.InterruptedIOException -> "kelamaan nyahut (timeout)"
                else -> e.message?.take(40) ?: e.javaClass.simpleName
            },
            0
        )
    }

    /** Sama seperti [isLive] tapi balikin ALASAN kalau gagal (null = siaran langsung yang sehat). */
    fun whyNotLive(client: OkHttpClient, url: String, referrer: String?, userAgent: String?, cookie: String?): String? =
        probe(client, url, referrer, userAgent, cookie).why

    /**
     * Tebakan tinggi gambar dari alamat kalau playlist gak nyebut RESOLUTION (playlist media langsung):
     * "720p" di alamat, atau bitrate avc1_NNNN (>=1,4 Mbps ~ 720, >=700 kbps ~ 480, di bawah itu ~ 360).
     */
    fun guessHeight(url: String): Int {
        Regex("""(\d{3,4})p""", RegexOption.IGNORE_CASE).find(url)?.groupValues?.get(1)?.toIntOrNull()
            ?.takeIf { it in 240..2160 }?.let { return it }
        val bitrate = Regex("""avc1_(\d+)""").find(url)?.groupValues?.get(1)?.toLongOrNull() ?: return 0
        return when {
            bitrate >= 1_400_000 -> 720
            bitrate >= 700_000 -> 480
            else -> 360
        }
    }

    private val resolutionRegex = Regex("""RESOLUTION=\d+x(\d+)""", RegexOption.IGNORE_CASE)

    private fun maxHeight(master: String): Int =
        resolutionRegex.findAll(master).mapNotNull { it.groupValues[1].toIntOrNull() }.maxOrNull() ?: 0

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
