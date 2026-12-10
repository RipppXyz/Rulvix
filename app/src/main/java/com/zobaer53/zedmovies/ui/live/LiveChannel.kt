package com.zobaer53.zedmovies.ui.live

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

/** Satu cara nonton sebuah channel: stream HLS langsung, atau halaman situs web ([isWeb]). */
data class LiveSource(
    /** Alamat stream HLS, atau alamat halaman kalau [isWeb]. */
    val url: String,
    /** Diputar lewat WebView (dengan ad blocker), bukan pemutar native. */
    val isWeb: Boolean = false,
    val referrer: String? = null,
    val userAgent: String? = null,
    /** Resolusi dari nama stream (misal 1080), 0 kalau gak disebut. Dipakai ngurutin versi terbaik. */
    val quality: Int = 0
)

/**
 * Satu channel TV. [sources] diurutkan dari yang paling diutamakan; kalau satu gagal, pemutar
 * otomatis lanjut ke berikutnya (lihat [startLiveSource]).
 */
data class LiveChannel(
    val name: String,
    val logo: String?,
    val group: String,
    val sources: List<LiveSource>
) {
    /** Kunci buat nyatuin channel yang sama dari beberapa sumber ("MNC TV" dan "MNCTV" sama). */
    val key: String get() = channelKey(name)

    /** Sumber utama dipakai buat badge di daftar (LIVE atau WEB). */
    val isWeb: Boolean get() = sources.firstOrNull()?.isWeb == true
}

/**
 * Kunci channel: huruf kecil, tanpa spasi/tanda baca, tanpa akhiran kualitas ("RCTI HD" = "RCTI").
 */
internal fun channelKey(name: String): String {
    var key = name.lowercase().filter { it in 'a'..'z' || it in '0'..'9' }
    for (suffix in QualitySuffixes) {
        if (key.length > suffix.length + 2 && key.endsWith(suffix)) {
            key = key.removeSuffix(suffix)
            break
        }
    }
    return KeyAliases[key] ?: key
}

private val QualitySuffixes = listOf("fhd", "uhd", "hd", "sd")

/** Nama lain yang sebenarnya channel yang sama. */
private val KeyAliases = mapOf(
    "nettv" to "net",
    "nettelevision" to "net",
    "kompas" to "kompastv",
    "rtvindonesia" to "rtv",
    "tvrinasional" to "tvri",
    "tvrinational" to "tvri"
)

/** Alasan gagal per sumber (nomor sumber -> alasan) dibawa antar layar sebagai JSON. */
internal fun Map<Int, String>.toFailJson(): String {
    val o = JSONObject()
    for ((i, why) in this) o.put(i.toString(), why)
    return o.toString()
}

internal fun failFromJson(text: String?): Map<Int, String> {
    if (text.isNullOrBlank()) return emptyMap()
    return try {
        val o = JSONObject(text)
        val out = LinkedHashMap<Int, String>()
        for (k in o.keys()) k.toIntOrNull()?.let { out[it] = o.optString(k) }
        out
    } catch (e: Exception) {
        emptyMap()
    }
}

/** Daftar alasan gagal per sumber ("1. host: alasan"), diurutkan nomor, buat layar error. */
internal fun failDetail(sources: List<LiveSource>, reasons: Map<Int, String>): String =
    reasons.toSortedMap().entries.joinToString("\n") { (i, why) ->
        val host = sources.getOrNull(i)?.url?.let { Regex("""^https?://([^/?#]+)""").find(it)?.groupValues?.get(1) }
        "${i + 1}. ${host ?: "sumber"}: $why"
    }

/** Daftar sumber disimpan di intent sebagai JSON biar bisa dibawa antar layar pemutar. */
internal fun List<LiveSource>.toJsonString(): String {
    val array = JSONArray()
    for (s in this) {
        array.put(
            JSONObject()
                .put("u", s.url)
                .put("w", s.isWeb)
                .put("r", s.referrer ?: JSONObject.NULL)
                .put("a", s.userAgent ?: JSONObject.NULL)
                .put("q", s.quality)
        )
    }
    return array.toString()
}

internal fun sourcesFromJson(text: String?): List<LiveSource> {
    if (text.isNullOrBlank()) return emptyList()
    return try {
        val array = JSONArray(text)
        (0 until array.length()).mapNotNull { i ->
            val o = array.getJSONObject(i)
            val url = o.optString("u")
            if (!url.startsWith("https://")) return@mapNotNull null
            LiveSource(
                url = url,
                isWeb = o.optBoolean("w"),
                referrer = o.optString("r").takeIf { it.isNotBlank() && it != "null" },
                userAgent = o.optString("a").takeIf { it.isNotBlank() && it != "null" },
                quality = o.optInt("q")
            )
        }
    } catch (e: Exception) {
        emptyList()
    }
}

/**
 * Alamat stream yang jelas-jelas nyebut channel LAIN (misal channel "Indosiar" tapi alamatnya
 * ada kata "moji") ditolak, biar gak nyasar ke channel yang salah.
 */
internal fun urlBelongsToOther(channelName: String, url: String): Boolean {
    val own = channelKey(channelName)
    return url.lowercase().split(Regex("[^a-z0-9]+")).any { token ->
        token.length >= 3 && channelKey(token).let {
            // "cnn" di alamat channel "CNN Indonesia" bukan channel lain: yang namanya mengandung/diawali sama dilewat.
            it in KnownChannelKeys && it != own && !own.startsWith(it) && !it.startsWith(own)
        }
    }
}

private val KnownChannelKeys = setOf(
    "rcti", "sctv", "indosiar", "antv", "mnctv", "gtv", "transtv", "trans7", "tvone", "metrotv",
    "kompastv", "moji", "mojitv", "inews", "rtv", "tvri", "btv", "jaktv", "mentaritv", "nusantaratv",
    "garudatv", "daaitv", "cnn", "cnbc",
    // Siaran luar negeri yang sering nyasar ke playlist channel Indonesia (misal iNews muter Al Jazeera).
    "aljazeera", "jazeera", "bbc", "france24", "arirang", "cgtn", "nhk", "skynews", "bloomberg", "dw", "rt"
)

/** Ingat sumber terakhir yang BERHASIL main per channel, biar buka berikutnya langsung ke situ. */
internal object LiveHistory {
    private fun prefs(context: Context) =
        // Nama "live_history2": tanda jelek dan ingatan lama (v1) sengaja dibuang sekali, biar yang
        // kepencet skip gak sengaja balik lagi.
        context.applicationContext.getSharedPreferences("live_history2", Context.MODE_PRIVATE)

    fun remember(context: Context, channelName: String, url: String) {
        runCatching { prefs(context).edit().putString(channelKey(channelName), url).apply() }
    }

    /** Tandai sumber ini jelek buat channel ini (videonya item / salah channel): gak dipakai lagi. */
    fun markBad(context: Context, channelName: String, url: String) {
        runCatching {
            val key = "bad_" + channelKey(channelName)
            val set = prefs(context).getStringSet(key, emptySet()).orEmpty().toMutableSet()
            set.add(url)
            // Simpan maksimal 40 terakhir biar gak numpuk.
            prefs(context).edit().putStringSet(key, set.toList().takeLast(40).toSet()).apply()
        }
    }

    /** Hapus semua tanda jelek channel ini (kalau semua sumber sempat di-skip). */
    fun clearBad(context: Context, channelName: String) {
        runCatching { prefs(context).edit().remove("bad_" + channelKey(channelName)).apply() }
    }

    /** Sumber yang pernah ditandai jelek dibuang; yang terakhir berhasil dipindah ke depan. */
    fun prioritize(context: Context, channel: LiveChannel): List<LiveSource> {
        val p = prefs(context)
        val bad = runCatching { p.getStringSet("bad_" + channel.key, emptySet()).orEmpty() }.getOrDefault(emptySet())
        val usable = channel.sources.filter { it.url !in bad }
        // Semua sumber pernah ditandai jelek: mulai bersih lagi, daripada channelnya gak bisa dibuka sama sekali.
        if (usable.isEmpty()) {
            clearBad(context, channel.name)
            return channel.sources
        }
        // Channel dengan host andalan (PREFERRED_HOSTS): urutan dari config dipatuhi, gak digeser sumber yang dulu pernah berhasil.
        if (channel.key in com.zobaer53.zedmovies.RulvixConfig.PREFERRED_HOSTS) return usable
        val last = runCatching { p.getString(channel.key, null) }.getOrNull() ?: return usable
        val i = usable.indexOfFirst { it.url == last }
        if (i <= 0) return usable
        return listOf(usable[i]) + usable.filterIndexed { j, _ -> j != i }
    }
}

/** Channel favorit (disimpan per [channelKey]); tampil paling atas di daftar channel. */
internal object LiveFavorites {
    private const val KEY = "favorites"

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences("live_favorites", Context.MODE_PRIVATE)

    fun load(context: Context): Set<String> =
        runCatching { prefs(context).getStringSet(KEY, emptySet()).orEmpty().toSet() }.getOrDefault(emptySet())

    fun save(context: Context, keys: Set<String>) {
        runCatching { prefs(context).edit().putStringSet(KEY, keys).apply() }
    }
}
