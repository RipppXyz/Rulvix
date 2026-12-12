package com.zobaer53.zedmovies.ui

import android.content.Context

/** Nama yang tampil di judul "Continue Watching for ...". Kosong = judul tanpa nama. */
object ProfileName {
    private const val Prefs = "rulvix_profile"
    private const val Key = "name"

    fun get(context: Context): String =
        runCatching { context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).getString(Key, "") ?: "" }
            .getOrDefault("")

    fun set(context: Context, name: String) {
        runCatching {
            context.getSharedPreferences(Prefs, Context.MODE_PRIVATE).edit().putString(Key, name.trim().take(24)).apply()
        }
    }
}
