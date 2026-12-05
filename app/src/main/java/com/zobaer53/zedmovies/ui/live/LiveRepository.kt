package com.zobaer53.zedmovies.ui.live

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Ambil daftar channel dari playlist publik. Hasilnya disimpan di cache selama 6 jam, jadi
 * buka tab Live TV berulang-ulang gak nembak jaringan terus. Kalau jaringan gagal tapi
 * cache lama masih ada, cache lama yang dipakai.
 */
@Singleton
class LiveRepository @Inject constructor(
    @ApplicationContext private val context: Context
) {
    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }
    private val cacheFile get() = File(context.cacheDir, "live_channels.m3u")

    suspend fun channels(forceRefresh: Boolean = false): Result<List<LiveChannel>> =
        withContext(Dispatchers.IO) {
            runCatching {
                val cache = cacheFile
                val fresh = cache.exists() && System.currentTimeMillis() - cache.lastModified() < CacheMillis
                if (fresh && !forceRefresh) {
                    parseOrThrow(cache.readText())
                } else {
                    try {
                        val text = download()
                        val parsed = parseOrThrow(text)
                        runCatching { cache.writeText(text) }
                        parsed
                    } catch (e: Exception) {
                        if (cache.exists()) parseOrThrow(cache.readText()) else throw e
                    }
                }
            }
        }

    private fun download(): String {
        val request = Request.Builder().url(PlaylistUrl).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            return response.body.string()
        }
    }

    private fun parseOrThrow(text: String): List<LiveChannel> =
        M3uParser.parse(text).also { if (it.isEmpty()) error("Playlist kosong") }

    private companion object {
        /** Playlist channel TV Indonesia (iptv-org). Mau ganti sumber? Ubah alamat ini aja. */
        const val PlaylistUrl = "https://iptv-org.github.io/iptv/countries/id.m3u"
        val CacheMillis = TimeUnit.HOURS.toMillis(6)
    }
}
