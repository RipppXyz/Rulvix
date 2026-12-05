package com.zobaer53.zedmovies.ui.live

/**
 * Parser playlist M3U sederhana. Cuma channel dengan alamat https yang dipakai, karena app
 * menolak lalu lintas http polos. Baris aneh dilewat, gak pernah melempar error.
 */
internal object M3uParser {
    private val attr = Regex("""([\w-]+)="([^"]*)"""")

    fun parse(text: String): List<LiveChannel> {
        val result = ArrayList<LiveChannel>()
        var name: String? = null
        var logo: String? = null
        var group = ""
        var referrer: String? = null
        var userAgent: String? = null

        for (raw in text.lineSequence()) {
            val line = raw.trim()
            when {
                line.startsWith("#EXTINF") -> {
                    val attrs = attr.findAll(line).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                    name = line.substringAfterLast(',', "").trim().ifBlank { attrs["tvg-name"].orEmpty() }
                    logo = attrs["tvg-logo"]?.takeIf { it.startsWith("https://") }
                    group = attrs["group-title"].orEmpty().substringBefore(';').trim()
                    referrer = null
                    userAgent = null
                }
                line.startsWith("#EXTVLCOPT:http-referrer=", ignoreCase = true) ->
                    referrer = line.substringAfter('=').trim().takeIf { it.isNotBlank() }
                line.startsWith("#EXTVLCOPT:http-user-agent=", ignoreCase = true) ->
                    userAgent = line.substringAfter('=').trim().takeIf { it.isNotBlank() }
                line.isEmpty() || line.startsWith("#") -> Unit
                else -> {
                    val channelName = name
                    if (channelName != null && channelName.isNotBlank() && line.startsWith("https://")) {
                        result.add(
                            LiveChannel(
                                name = channelName,
                                url = line,
                                logo = logo,
                                group = group.ifBlank { "Lainnya" },
                                referrer = referrer,
                                userAgent = userAgent
                            )
                        )
                    }
                    name = null
                    logo = null
                    group = ""
                    referrer = null
                    userAgent = null
                }
            }
        }
        // Nama yang sama dobel (beda server) cukup sekali.
        return result.distinctBy { it.name.lowercase() }.sortedBy { it.name.lowercase() }
    }
}
