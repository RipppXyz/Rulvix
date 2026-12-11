package com.zobaer53.zedmovies.ui.live

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import com.zobaer53.zedmovies.PlaylistSource
import com.zobaer53.zedmovies.RulvixConfig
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
 * Ambil daftar channel dari beberapa playlist publik (alamatnya di [RulvixConfig.PLAYLISTS]) dan
 * gabungin per channel. Tiap channel nyimpen SEMUA sumbernya: beberapa stream langsung (resolusi
 * tertinggi dulu), lalu halaman situs web ([RulvixConfig.WEB_CHANNELS], pakai ad blocker) sebagai
 * cadangan. Pemutar nyoba berurutan, jadi satu stream mati gak bikin channelnya error.
 * Channel playlist tanpa logo gak ditampilin, kecuali punya sumber web atau termasuk [RulvixConfig.MAIN_CHANNELS].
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
            .connectTimeout(6, TimeUnit.SECONDS)
            .readTimeout(8, TimeUnit.SECONDS)
            // Batas TOTAL per playlist. Tanpa ini satu server yang lambat atau playlist raksasa
            // bisa nahan seluruh daftar channel muter terus (semua playlist ditunggu barengan).
            .callTimeout(DownloadBudgetSeconds, TimeUnit.SECONDS)
            .build()
    }

    suspend fun channels(forceRefresh: Boolean = false): Result<List<LiveChannel>> =
        withContext(Dispatchers.IO) {
            runCatching {
                // Semua sumber diunduh barengan, yang gagal dilewat.
                val parsed = coroutineScope {
                    RulvixConfig.PLAYLISTS.map { source ->
                        async { loadSource(source, forceRefresh) }
                    }.awaitAll().filterNotNull()
                }
                if (parsed.isEmpty()) error("Semua sumber gagal")
                merge(parsed.flatten())
            }
        }

    private fun loadSource(source: PlaylistSource, forceRefresh: Boolean): List<LiveChannel>? {
        val cache = File(context.cacheDir, "live_source_${source.url.hashCode()}.m3u")
        val fresh = cache.exists() && System.currentTimeMillis() - cache.lastModified() < CacheMillis
        val text = if (fresh && !forceRefresh) {
            runCatching { cache.readText() }.getOrNull()
        } else {
            try {
                download(source.url).also { runCatching { cache.writeText(it) } }
            } catch (e: Exception) {
                if (cache.exists()) runCatching { cache.readText() }.getOrNull() else null
            }
        } ?: return null
        return runCatching { M3uParser.parse(text, source.groupContains, source.keepForeign, source.sportsOnly) }.getOrNull()
    }

    private fun download(url: String): String {
        val request = Request.Builder().url(url).header("User-Agent", "Mozilla/5.0 (Linux; Android 13)").build()
        client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) error("HTTP ${response.code}")
            return response.body.string()
        }
    }

    private fun merge(all: List<LiveChannel>): List<LiveChannel> {
        val groups = all.groupBy { it.key }.filterKeys { it.isNotEmpty() }
        val webByKey = RulvixConfig.WEB_CHANNELS.associateBy { channelKey(it.name) }
        val extraByKey = RulvixConfig.EXTRA_STREAMS.groupBy { channelKey(it.name) }

        val result = ArrayList<LiveChannel>()
        for (key in groups.keys + webByKey.keys + extraByKey.keys) {
            val list = groups[key].orEmpty()
            val web = webByKey[key]
            val extras = extraByKey[key].orEmpty()
            val logo = list.firstNotNullOfOrNull { it.logo }
            // Tanpa logo dan tanpa sumber web: dilewat (daftar tetap rapi), kecuali channel utama.
            if (logo == null && web == null && extras.isEmpty() && key !in RulvixConfig.MAIN_CHANNELS) continue

            // Stream langsung: resolusi tertinggi dulu, alamat sama dibuang, maksimal MaxNative.
            val name = web?.name ?: list.firstOrNull()?.name ?: extras.firstOrNull()?.name ?: continue
            val natives = list.flatMap { it.sources }
                .filterNot { urlBelongsToOther(name, it.url) }
                .filterNot { src -> RulvixConfig.BLOCKED_URL_PARTS.any { src.url.contains(it, ignoreCase = true) } }
                .map(::withHostHeaders)
                .distinctBy { it.url }
                .sortedByDescending { it.quality }
                .take(MaxNative)
            val webSources = web?.pages.orEmpty().map { LiveSource(url = it, isWeb = true) }
            // Stream tambahan dari config: selalu ikut (di luar batas MaxNative), di belakang yang dari playlist.
            val extraAll = extras
                .filterNot { urlBelongsToOther(name, it.url) }
                .map { it to withHostHeaders(LiveSource(url = it.url, referrer = it.referrer)) }
                .filter { (_, extra) -> natives.none { it.url == extra.url } }
            // Tambahan bertanda first = true ke DEPAN (urutan dari config), sisanya di belakang playlist.
            val extraFirst = extraAll.filter { it.first.first }.map { it.second }
            val extraSources = extraAll.filterNot { it.first.first }.map { it.second }
            val sources = extraFirst + natives + extraSources + webSources
            if (sources.isEmpty()) continue

            val best = list.maxByOrNull { c -> c.sources.maxOf { it.quality } }
            result.add(
                LiveChannel(
                    name = name,
                    logo = logo,
                    group = best?.group ?: extras.firstNotNullOfOrNull { it.group } ?: WebGroup,
                    sources = sources
                )
            )
        }
        return result.sortedWith(compareBy<LiveChannel> { popularRank(it.key) }.thenBy { it.name.lowercase() })
    }

    /** Lengkapi Referer/User-Agent dari [RulvixConfig.HOST_HEADERS] kalau playlist gak ngasih. */
    private fun withHostHeaders(source: LiveSource): LiveSource {
        val host = source.url.substringAfter("://").substringBefore('/').substringBefore(':').lowercase()
        val rule = RulvixConfig.HOST_HEADERS.firstOrNull { host == it.hostSuffix || host.endsWith("." + it.hostSuffix) }
            ?: return source
        return source.copy(
            referrer = source.referrer ?: rule.referrer,
            userAgent = source.userAgent ?: rule.userAgent
        )
    }

    /** Channel populer tampil duluan, sesuai urutan awalan di [RulvixConfig.POPULAR_PREFIXES]. */
    private fun popularRank(key: String): Int {
        val prefixes = RulvixConfig.POPULAR_PREFIXES
        val index = prefixes.indexOfFirst { key.startsWith(it) }
        return if (index >= 0) index else prefixes.size
    }

    private companion object {
        const val WebGroup = "Via situs web"

        /** Waktu maksimal (detik) buat satu playlist; daftar channel paling lama muncul setelah ini. */
        const val DownloadBudgetSeconds = 10L

        /** Maksimal stream langsung yang disimpan per channel sebagai cadangan satu sama lain. */
        const val MaxNative = 8

        val CacheMillis = TimeUnit.HOURS.toMillis(RulvixConfig.PLAYLIST_CACHE_HOURS)
    }
}
