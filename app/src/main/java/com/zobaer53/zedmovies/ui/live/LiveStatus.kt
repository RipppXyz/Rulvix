package com.zobaer53.zedmovies.ui.live

import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient

/** Status singkat sebuah channel di daftar: titik hijau/merah/abu. */
internal enum class ChannelStatus { Unknown, Up, Down }

/**
 * Cek ringan apakah channel "hidup": sumber stream langsung (HLS) pertamanya (maks 2) diminta
 * playlist awalnya lewat [LiveHls.probe]. Hasilnya diingat 10 menit, dan paling banyak 4 cek
 * jalan barengan. Hijau = playlist-nya siaran langsung waktu dicek, BUKAN jaminan lancar.
 * Channel yang cuma punya halaman web nggak dicek (abu).
 */
internal object LiveStatus {
    private const val TtlMillis = 10 * 60 * 1000L
    private val cache = ConcurrentHashMap<String, Pair<ChannelStatus, Long>>()
    private val gate = Semaphore(4)
    private val client by lazy {
        OkHttpClient.Builder()
            .callTimeout(6, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    fun cached(key: String): ChannelStatus {
        val hit = cache[key] ?: return ChannelStatus.Unknown
        return if (System.currentTimeMillis() - hit.second < TtlMillis) hit.first else ChannelStatus.Unknown
    }

    suspend fun check(channel: LiveChannel): ChannelStatus {
        cached(channel.key).let { if (it != ChannelStatus.Unknown) return it }
        val native = channel.sources.filter { !it.isWeb }.take(3)
        if (native.isEmpty()) return ChannelStatus.Unknown
        val result = gate.withPermit {
            withContext(Dispatchers.IO) {
                val up = native.any {
                    runCatching { LiveHls.probe(client, it.url, it.referrer, it.userAgent, null).why == null }
                        .getOrDefault(false)
                }
                if (up) ChannelStatus.Up else ChannelStatus.Down
            }
        }
        cache[channel.key] = result to System.currentTimeMillis()
        return result
    }
}
