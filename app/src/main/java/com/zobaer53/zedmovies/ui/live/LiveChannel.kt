package com.zobaer53.zedmovies.ui.live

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
