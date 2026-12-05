package com.zobaer53.zedmovies.ui.component

import android.content.Context
import org.json.JSONObject

/**
 * Label umur (SU, 13+, 16+, 17+, 18+) yang sudah di-bake ke assets/ratings.json waktu APK dibuat
 * (lihat scripts/build_ratings.py). Dibaca dari file lokal, tanpa request internet.
 * Judul yang gak ada di data = gak ada label.
 */
object AgeRatings {
    @Volatile private var movies: Map<String, String>? = null
    @Volatile private var tvShows: Map<String, String> = emptyMap()

    private fun ensureLoaded(context: Context) {
        if (movies != null) return
        synchronized(this) {
            if (movies != null) return
            try {
                val text = context.applicationContext.assets.open("ratings.json")
                    .bufferedReader().use { it.readText() }
                val root = JSONObject(text)
                tvShows = parse(root.optJSONObject("t"))
                movies = parse(root.optJSONObject("m"))
            } catch (e: Exception) {
                tvShows = emptyMap()
                movies = emptyMap()
            }
        }
    }

    private fun parse(obj: JSONObject?): Map<String, String> {
        if (obj == null) return emptyMap()
        val map = HashMap<String, String>(obj.length())
        val keys = obj.keys()
        while (keys.hasNext()) {
            val key = keys.next()
            val value = obj.optString(key)
            if (value.isNotBlank()) map[key] = value
        }
        return map
    }

    fun label(context: Context, isTv: Boolean, id: Int): String? {
        ensureLoaded(context)
        return (if (isTv) tvShows else movies)?.get(id.toString())
    }
}
