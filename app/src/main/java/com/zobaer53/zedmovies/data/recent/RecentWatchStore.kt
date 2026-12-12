package com.zobaer53.zedmovies.data.recent

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONArray
import org.json.JSONObject
import javax.inject.Inject
import javax.inject.Singleton

/** Satu judul di baris "Lanjut nonton". [title] kosong = belum sempat diambil dari TMDB. */
data class RecentEntry(
    val id: Int,
    val isTv: Boolean,
    val title: String = "",
    val poster: String? = null,
    val at: Long = 0L,
    /** 0..1, dari data lanjut-nonton situs; 0 = belum diketahui. */
    val progress: Float = 0f
)

/**
 * Daftar judul yang terakhir dibuka di pemutar (film dan serial), terbaru di depan, maksimal
 * [MAX]. Disimpan di SharedPreferences (JSON) biar gak perlu migrasi database Room.
 * Yang disimpan cuma judul yang dibuka, bukan posisi menit film.
 */
@Singleton
class RecentWatchStore @Inject constructor(
    @ApplicationContext context: Context
) {
    private val prefs = context.applicationContext.getSharedPreferences("rulvix_recent", Context.MODE_PRIVATE)
    private val lock = Any()
    private val _items = MutableStateFlow(load())
    val items: StateFlow<List<RecentEntry>> = _items.asStateFlow()

    /** Judul dibuka sekarang: pindah ke depan, judul/poster lama tetap dipakai. */
    fun record(id: Int, isTv: Boolean) = update { list ->
        val old = list.firstOrNull { it.id == id && it.isTv == isTv }
        val entry = (old ?: RecentEntry(id, isTv)).copy(at = System.currentTimeMillis())
        (listOf(entry) + list.filterNot { it.id == id && it.isTv == isTv }).take(MAX)
    }

    fun setMeta(id: Int, isTv: Boolean, title: String, poster: String?) = update { list ->
        list.map {
            if (it.id == id && it.isTv == isTv) it.copy(title = title, poster = poster) else it
        }
    }

    fun setProgress(id: Int, isTv: Boolean, fraction: Float) = update { list ->
        list.map {
            if (it.id == id && it.isTv == isTv) it.copy(progress = fraction.coerceIn(0f, 1f)) else it
        }
    }

    fun remove(id: Int, isTv: Boolean) = update { list ->
        list.filterNot { it.id == id && it.isTv == isTv }
    }

    private fun update(transform: (List<RecentEntry>) -> List<RecentEntry>) {
        synchronized(lock) {
            val next = transform(_items.value)
            if (next == _items.value) return
            _items.value = next
            runCatching { prefs.edit().putString(KEY, encode(next)).apply() }
        }
    }

    private fun load(): List<RecentEntry> = runCatching {
        val arr = JSONArray(prefs.getString(KEY, "[]"))
        (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val id = o.optInt("id", 0)
            if (id <= 0) return@mapNotNull null
            RecentEntry(
                id = id,
                isTv = o.optBoolean("tv", false),
                title = o.optString("title", ""),
                poster = o.optString("poster", "").ifBlank { null },
                at = o.optLong("at", 0L),
                progress = o.optDouble("progress", 0.0).toFloat()
            )
        }.take(MAX)
    }.getOrDefault(emptyList())

    private fun encode(list: List<RecentEntry>): String {
        val arr = JSONArray()
        for (e in list) {
            arr.put(
                JSONObject()
                    .put("id", e.id)
                    .put("tv", e.isTv)
                    .put("title", e.title)
                    .put("poster", e.poster ?: "")
                    .put("at", e.at)
                    .put("progress", e.progress.toDouble())
            )
        }
        return arr.toString()
    }

    private companion object {
        const val KEY = "items"
        const val MAX = 15
    }
}
