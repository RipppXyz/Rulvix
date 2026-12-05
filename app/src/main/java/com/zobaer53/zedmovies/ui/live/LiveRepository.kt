package com.zobaer53.zedmovies.ui.live

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import java.io.File
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Ambil daftar channel dari beberapa playlist publik, gabungin, dan buang duplikat (versi
 * resolusi tertinggi yang dipakai). Cuma channel yang punya logo yang ditampilin. Selain stream
 * langsung, ada channel yang diputar lewat situs web (pakai ad blocker), buat yang gak ada di
 * playlist gratisan, misalnya MNCTV.
 *
 * Tiap playlist disimpan di cache 6 jam. Kalau satu sumber gagal, sumber lain tetap dipakai, dan
 * kalau jaringan mati total cache lama yang dipakai.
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

    suspend fun channels(forceRefresh: Boolean = false): Result<List<LiveChannel>> =
        withContext(Dispatchers.IO) {
            runCatching {
                // Semua sumber diunduh barengan, yang gagal dilewat.
                val texts = coroutineScope {
                    PlaylistUrls.mapIndexed { index, url ->
                        async { loadSource(index, url, forceRefresh) }
                    }.awaitAll().filterNotNull()
                }
                if (texts.isEmpty()) error("Semua sumber gagal")
                merge(texts.flatMap { M3uParser.parse(it) })
            }
        }

    private fun loadSource(index: Int, url: String, forceRefresh: Boolean): String? {
        val cache = File(context.cacheDir, "live_source_$index.m3u")
        val fresh = cache.exists() && System.currentTimeMillis() - cache.lastModified() < CacheMillis
        if (fresh && !forceRefresh) return runCatching { cache.readText() }.getOrNull()
        return try {
            val text = download(url)
            runCatching { cache.writeText(text) }
            text
        } catch (e: Exception) {
            if (cache.exists()) runCatching { cache.readText() }.getOrNull() else null
        }
    }

    private fun download(url: String): String {
        val request = Request.Builder().url(url).build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            return response.body.string()
        }
    }

    private fun merge(all: List<LiveChannel>): List<LiveChannel> {
        val groups = all.groupBy { it.key }.filterKeys { it.isNotEmpty() }
        val streams = groups.values.mapNotNull { list ->
            val logo = list.firstNotNullOfOrNull { it.logo } ?: return@mapNotNull null
            val best = list.maxWith(compareBy<LiveChannel> { it.quality }.thenBy { if (it.logo != null) 1 else 0 })
            best.copy(logo = logo)
        }
        val streamKeys = streams.map { it.key }.toSet()
        val web = WebChannels.filter { it.first.let(::channelKey) !in streamKeys }.map { (name, url) ->
            LiveChannel(
                name = name,
                url = url,
                logo = groups[channelKey(name)]?.firstNotNullOfOrNull { it.logo },
                group = WebGroup,
                isWeb = true
            )
        }
        return (streams + web).sortedWith(compareBy<LiveChannel> { popularRank(it.key) }.thenBy { it.name.lowercase() })
    }

    /** Channel populer tampil duluan, sesuai urutan awalan ini (sisanya urut abjad). */
    private fun popularRank(key: String): Int {
        val index = PopularPrefixes.indexOfFirst { key.startsWith(it) }
        return if (index >= 0) index else PopularPrefixes.size
    }

    private companion object {
        /** Sumber playlist. Mau nambah atau ganti sumber? Edit daftar ini aja. */
        val PlaylistUrls = listOf(
            "https://iptv-org.github.io/iptv/countries/id.m3u",
            "https://iptv-org.github.io/iptv/languages/ind.m3u",
            "https://raw.githubusercontent.com/null2264/ziTV/master/iptv.m3u",
            "https://raw.githubusercontent.com/riotryulianto/iptv-playlists/main/playlist.m3u",
            "https://raw.githubusercontent.com/frostfire1/IPTV-INDONESIA/main/Channel_indo.m3u",
            "https://raw.githubusercontent.com/syukriadi/iptv/master/indonesia.m3u",
            "https://raw.githubusercontent.com/yosefadi/iptv_playlist/master/iptv.m3u"
        )

        val PopularPrefixes = listOf(
            "rcti", "mnctv", "gtv", "sctv", "indosiar", "antv", "transtv", "trans7", "tvone",
            "metrotv", "kompastv", "rtv", "net", "inews", "tvri", "moji", "btv", "jaktv",
            "garuda", "soccer", "sport", "idx", "cnn", "bein"
        )

        const val WebGroup = "Via situs web"

        /** Channel yang diputar lewat situs web (WebView + ad blocker): nama dan halamannya. */
        val WebChannels = listOf(
            "MNCTV" to "https://www.inews.id/streaming/mnctv",
            "RCTI" to "https://www.inews.id/streaming/rcti",
            "GTV" to "https://www.inews.id/streaming/gtv",
            "iNews" to "https://tv.inews.id/streaming"
        )

        val CacheMillis = TimeUnit.HOURS.toMillis(6)
    }
}
