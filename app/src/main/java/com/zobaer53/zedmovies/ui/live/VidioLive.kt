package com.zobaer53.zedmovies.ui.live

import java.io.IOException
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject

/**
 * Ambil alamat siaran langsung (HLS) channel TV dari Vidio, lewat API web yang dipakai situs Vidio sendiri
 * buat pengunjung tanpa login (cara yang sama dipakai yt-dlp). Alamat bertoken dan cepat kadaluarsa, jadi
 * selalu diminta ulang tiap mau diputar. Kalau Vidio minta login, DRM, atau API-nya berubah, hasilnya
 * alasan gagal (kelihatan di layar error) dan pemutar lanjut ke sumber lain.
 *
 * Dipakai buat sumber berbentuk https://www.vidio.com/live/<id>-<nama> (lihat EXTRA_STREAMS).
 */
internal object VidioLive {
    const val Referrer = "https://www.vidio.com/"

    private val liveRegex = Regex("""^https://(?:www\.|m\.)?vidio\.com/live/(\d+)""")

    /** Nomor channel kalau [url] itu halaman live Vidio, selain itu null. */
    fun idOf(url: String): String? = liveRegex.find(url)?.groupValues?.get(1)

    class Resolved(val url: String?, val why: String?)

    fun resolve(client: OkHttpClient, id: String, userAgent: String): Resolved = try {
        // 1) Kunci API anonim (tanpa login).
        val apiKey = JSONObject(send(client, "POST", "https://www.vidio.com/auth", null, userAgent)).optString("api_key")
        if (apiKey.isEmpty()) {
            Resolved(null, "Vidio gak ngasih kunci API")
        } else {
            // 2) Detail channel: alamat stream dan apakah butuh token / DRM.
            val detail = JSONObject(send(client, "GET", "https://www.vidio.com/api/livestreamings/$id/detail", apiKey, userAgent))
            val meta = detail.getJSONArray("livestreamings").getJSONObject(0)
            val tokenBase = meta.optString("stream_token_url")
            val plain = meta.optString("stream_url")
            when {
                meta.optBoolean("is_drm") && tokenBase.isEmpty() && plain.isEmpty() -> Resolved(null, "Vidio: channel ini DRM")
                tokenBase.isNotEmpty() -> {
                    // 3) Token pendek buat alamat itu.
                    val token = JSONObject(send(client, "POST", "https://www.vidio.com/live/$id/tokens", apiKey, userAgent)).optString("token")
                    if (token.isEmpty()) Resolved(null, "Vidio: token kosong (butuh login?)") else Resolved("$tokenBase?$token", null)
                }
                plain.isNotEmpty() -> Resolved(plain, null)
                meta.optBoolean("is_premium") -> Resolved(null, "Vidio: butuh akun/langganan")
                else -> Resolved(null, "Vidio: gak ada alamat stream")
            }
        }
    } catch (e: Exception) {
        Resolved(
            null,
            "Vidio: " + when (e) {
                is java.net.UnknownHostException -> "server gak ketemu"
                is java.io.InterruptedIOException -> "kelamaan nyahut (timeout)"
                is org.json.JSONException -> "jawaban API gak dikenali"
                else -> e.message?.take(40) ?: e.javaClass.simpleName
            }
        )
    }

    private fun send(client: OkHttpClient, method: String, url: String, apiKey: String?, userAgent: String): String {
        val builder = Request.Builder().url(url)
            .header("User-Agent", userAgent)
            .header("Accept", "application/json")
            .header("Referer", Referrer)
            .header("Origin", "https://www.vidio.com")
        if (apiKey != null) {
            builder.header("Content-Type", "application/vnd.api+json")
            builder.header("X-API-KEY", apiKey)
        }
        if (method == "POST") builder.post(ByteArray(0).toRequestBody(null)) else builder.get()
        client.newCall(builder.build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            return response.body.string()
        }
    }
}
