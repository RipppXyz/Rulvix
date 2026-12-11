package com.zobaer53.zedmovies.ui.live

import com.zobaer53.zedmovies.RulvixConfig

/**
 * Parser playlist M3U sederhana. Cuma channel dengan alamat https yang dipakai, karena app
 * menolak lalu lintas http polos. Baris aneh dilewat, gak pernah melempar error.
 * Penyatuan duplikat antar sumber dikerjain di [LiveRepository].
 */
internal object M3uParser {
    private val attr = Regex("""([\w-]+)="([^"]*)"""")
    private val qualityRegex = Regex("""\((\d{3,4})p\)""")
    private val bracketRegex = Regex("""\s*[\(\[][^\)\]]*[\)\]]""")

    /** [groupContains]: kalau diisi, cuma channel yang grupnya mengandung teks itu yang diambil. */
    fun parse(
        text: String,
        groupContains: String? = null,
        keepForeign: Boolean = false,
        sportsOnly: Boolean = false
    ): List<LiveChannel> {
        val result = ArrayList<LiveChannel>()
        var rawName: String? = null
        var logo: String? = null
        var group = ""
        var tvgId = ""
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
                    tvgId = attrs["tvg-id"].orEmpty()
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
                    // Format Kodi: alamat|User-Agent=...&Referer=...
                    val streamUrl = line.substringBefore('|').trim()
                    for (pair in line.substringAfter('|', "").split('&')) {
                        val name = pair.substringBefore('=').trim().lowercase()
                        val value = pair.substringAfter('=', "").trim()
                        if (value.isEmpty()) continue
                        if (name == "referer" || name == "referrer") referrer = value
                        if (name == "user-agent") userAgent = value
                    }
                    // DASH/DRM (.mpd) dan link YouTube gak bisa diputar di pemutar native, dilewat.
                    val path = streamUrl.substringBefore('?').lowercase()
                    val cleanName = (title ?: "").replace(bracketRegex, "").trim().ifBlank { title ?: "" }
                    // Channel utama (SCTV, ANTV, dst) selalu diambil walau grupnya bukan "Indonesia": di playlist
                    // campuran, stream SCTV/ANTV sering ditaruh di grup lain (Sports, WorldCup, dll).
                    val isMain = cleanName.isNotBlank() && channelKey(cleanName) in RulvixConfig.MAIN_CHANNELS
                    val groupOk = groupContains == null || isMain || group.contains(groupContains, ignoreCase = true)
                    if (!title.isNullOrBlank() && streamUrl.startsWith("https://") && groupOk &&
                        (keepForeign || !isForeign(tvgId, group)) &&
                        (!sportsOnly || isSport(cleanName, group)) &&
                        !path.endsWith(".mpd") && !isYoutube(streamUrl)
                    ) {
                        val clean = cleanName.ifBlank { title }
                        result.add(
                            LiveChannel(
                                name = clean,
                                logo = logo,
                                group = group.ifBlank { "Lainnya" },
                                sources = listOf(
                                    LiveSource(
                                        url = streamUrl,
                                        referrer = referrer,
                                        userAgent = userAgent,
                                        quality = qualityRegex.find(title)?.groupValues?.get(1)?.toIntOrNull() ?: 0
                                    )
                                )
                            )
                        )
                    }
                    rawName = null
                    logo = null
                    group = ""
                    tvgId = ""
                    referrer = null
                    userAgent = null
                }
            }
        }
        return result
    }

    /** Kode negara di belakang tvg-id gaya iptv-org ("iNews.in@SD" = India). Cuma yang jelas luar negeri. */
    private val foreignCodes = setOf(
        "in", "iq", "pk", "bd", "lk", "np", "sa", "ae", "eg", "tr", "ir", "my", "sg", "ph", "th", "vn",
        "cn", "hk", "tw", "jp", "kr", "us", "uk", "gb", "au", "ca", "de", "fr", "es", "it", "ru", "br", "mx"
    )
    private val foreignWords = listOf(
        "india", "telugu", "tamil", "hindi", "malayalam", "kannada", "bengali", "marathi", "punjabi",
        "urdu", "pakistan", "arab", "iraq", "saudi", "egypt", "turk", "persian", "iran"
    )

    /**
     * Channel luar negeri yang namanya kebetulan sama (iNews Telugu, iNews Irak) bikin channel Indonesia
     * muter siaran asing. Dibuang kalau tvg-id atau nama grupnya jelas nunjuk negara/bahasa lain.
     * Grup yang nyebut Indonesia selalu lolos.
     */
    private fun isForeign(tvgId: String, group: String): Boolean {
        val g = group.lowercase()
        if (g.contains("indonesia") || group.contains("🇮🇩")) return false
        val code = tvgId.substringBefore('@').substringAfterLast('.', "").lowercase()
        if (code in foreignCodes) return true
        return foreignWords.any { g.contains(it) }
    }

    private val sportWords = listOf(
        "sport", "bola", "soccer", "football", "futbol", "fútbol", "liga", "league", "fifa", "uefa",
        "premier", "espn", "olymp", "motogp", "f1", "formula", "nba", "nfl", "mma", "ufc", "wwe",
        "boxing", "tennis", "golf", "racing", "fight", "red bull", "bein", "dazn"
    )

    /** Dipakai playlist "sportsOnly": ambil cuma channel yang nama/grupnya nyebut olahraga. */
    private fun isSport(name: String, group: String): Boolean {
        val text = "$group $name".lowercase()
        return sportWords.any { it in text }
    }

    private fun isYoutube(url: String): Boolean {
        val host = url.substringAfter("://").substringBefore('/').substringBefore(':').lowercase()
        return host == "youtu.be" || host == "youtube.com" || host.endsWith(".youtube.com")
    }
}
