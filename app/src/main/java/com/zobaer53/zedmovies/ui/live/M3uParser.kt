package com.zobaer53.zedmovies.ui.live

/**
 * Parser playlist M3U sederhana. Cuma channel dengan alamat https yang dipakai, karena app
 * menolak lalu lintas http polos. Baris aneh dilewat, gak pernah melempar error.
 * Penyatuan duplikat antar sumber dikerjain di [LiveRepository].
 */
internal object M3uParser {
    private val attr = Regex("""([\w-]+)="([^"]*)"""")
    private val qualityRegex = Regex("""\((\d{3,4})p\)""")
    private val bracketRegex = Regex("""\s*[\(\[][^\)\]]*[\)\]]""")

    fun parse(text: String): List<LiveChannel> {
        val result = ArrayList<LiveChannel>()
        var rawName: String? = null
        var logo: String? = null
        var group = ""
        var referrer: String? = null
        var userAgent: String? = null

        for (raw in text.lineSequence()) {
            val line = raw.trim()
            when {
                line.startsWith("#EXTINF") -> {
                    val attrs = attr.findAll(line).associate { it.groupValues[1].lowercase() to it.groupValues[2] }
                    rawName = line.substringAfterLast(',', "").trim().ifBlank { attrs["tvg-name"].orEmpty() }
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
                    val title = rawName
                    if (!title.isNullOrBlank() && line.startsWith("https://")) {
                        val clean = title.replace(bracketRegex, "").trim().ifBlank { title }
                        result.add(
                            LiveChannel(
                                name = clean,
                                url = line,
                                logo = logo,
                                group = group.ifBlank { "Lainnya" },
                                referrer = referrer,
                                userAgent = userAgent,
                                quality = qualityRegex.find(title)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                            )
                        )
                    }
                    rawName = null
                    logo = null
                    group = ""
                    referrer = null
                    userAgent = null
                }
            }
        }
        return result
    }
}
