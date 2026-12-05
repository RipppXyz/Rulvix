package com.zobaer53.zedmovies.ui.live

/** Satu channel TV dari playlist M3U. */
data class LiveChannel(
    val name: String,
    val url: String,
    val logo: String?,
    val group: String,
    val referrer: String?,
    val userAgent: String?
)
