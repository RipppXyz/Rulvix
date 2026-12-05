package com.zobaer53.zedmovies.ui.live

/** Satu channel TV: stream langsung dari playlist M3U, atau halaman situs web ([isWeb]). */
data class LiveChannel(
    val name: String,
    /** Alamat stream HLS, atau alamat halaman kalau [isWeb]. */
    val url: String,
    val logo: String?,
    val group: String,
    val referrer: String? = null,
    val userAgent: String? = null,
    /** Resolusi dari nama stream (misal 1080), 0 kalau gak disebut. Dipakai milih versi terbaik. */
    val quality: Int = 0,
    /** Channel diputar lewat WebView (dengan ad blocker), bukan pemutar native. */
    val isWeb: Boolean = false
) {
    /** Kunci buat nyatuin channel yang sama dari beberapa sumber ("MNC TV" dan "MNCTV" sama). */
    val key: String get() = channelKey(name)
}

internal fun channelKey(name: String): String =
    name.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }
