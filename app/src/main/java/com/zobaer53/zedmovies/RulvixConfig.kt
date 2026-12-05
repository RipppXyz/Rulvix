package com.zobaer53.zedmovies

/**
 * SATU-SATUNYA FILE buat ganti alamat dan sumber. Edit di sini aja, terus commit dan push:
 * GitHub Actions otomatis build ulang, naikin versi, dan app yang udah terpasang dapet
 * notifikasi update (isi notifikasinya dari RELEASE_NOTES.txt, lihat DEV_NOTES.md).
 *
 * - Situs film beralih domain (misal .fun jadi yang lain)? Ganti [MOVIE_DOMAIN] doang.
 * - Mau nambah/ganti playlist channel TV? Edit [PLAYLISTS].
 * - Mau nambah situs web buat channel tertentu (diputer lewat WebView + ad blocker)? Edit [WEB_CHANNELS].
 */
object RulvixConfig {

    // ───────────────────────── Film ─────────────────────────

    /** Domain situs streaming film (tanpa https://). Cuma ini yang perlu diganti kalau domainnya pindah. */
    const val MOVIE_DOMAIN = "framextv.fun"

    /** Alamat lengkap situs film. Jangan diedit, ikut [MOVIE_DOMAIN]. */
    const val MOVIE_BASE_URL = "https://$MOVIE_DOMAIN"

    // ───────────────────────── Live TV ─────────────────────────

    /**
     * Playlist M3U publik. Urutan gak ngaruh. Semua diunduh barengan, yang gagal dilewat.
     * [PlaylistSource.groupContains] dipakai buat playlist campuran: cuma grup yang namanya
     * mengandung teks itu yang diambil (misal "Indonesia" biar channel luar negeri gak ikut).
     */
    val PLAYLISTS = listOf(
        PlaylistSource("https://iptv-org.github.io/iptv/countries/id.m3u"),
        PlaylistSource("https://iptv-org.github.io/iptv/languages/ind.m3u"),
        PlaylistSource("https://raw.githubusercontent.com/indroze/IPTV-Indonesia/main/playlist.m3u", groupContains = "🇮🇩"),
        PlaylistSource("https://raw.githubusercontent.com/mikahoy045/iptv-id/main/tv_indonesia.m3u"),
        PlaylistSource("https://raw.githubusercontent.com/awaluwalakhiru/IPTV-INDONESIA/main/idwork.m3u"),
        PlaylistSource("https://mgi24.github.io/tvdigital/idwork.m3u"),
        PlaylistSource("https://raw.githubusercontent.com/dhasap/dhanytv/main/dhanytv.m3u", groupContains = "Indonesia"),
        PlaylistSource("https://raw.githubusercontent.com/null2264/ziTV/master/iptv.m3u"),
        PlaylistSource("https://raw.githubusercontent.com/riotryulianto/iptv-playlists/main/playlist.m3u"),
        PlaylistSource("https://raw.githubusercontent.com/frostfire1/IPTV-INDONESIA/main/Channel_indo.m3u"),
        PlaylistSource("https://raw.githubusercontent.com/syukriadi/iptv/master/indonesia.m3u"),
        PlaylistSource("https://raw.githubusercontent.com/yosefadi/iptv_playlist/master/iptv.m3u")
    )

    /**
     * Channel yang diputer lewat situs web (WebView + ad blocker), jadi cadangan kalau stream
     * langsung dari playlist mati, atau satu-satunya sumber kalau channelnya gak ada di playlist.
     * Urutan alamat = urutan dicoba. Alamat stream (.m3u8) yang diminta halaman otomatis
     * ditangkap dan diputer di pemutar native; kalau gak ketemu, halaman tampil cuma videonya.
     */
    val WEB_CHANNELS = listOf(
        WebChannel("RCTI", inews("rcti"), trans("rcti")),
        WebChannel("MNCTV", inews("mnctv"), trans("mnc")),
        WebChannel("GTV", inews("gtv"), trans("gtv")),
        WebChannel("iNews", "https://tv.inews.id/streaming", trans("inews")),
        WebChannel("SCTV", trans("sctv")),
        WebChannel("Indosiar", trans("indosiar")),
        WebChannel("ANTV", trans("antv")),
        WebChannel("Trans TV", "https://www.transtv.co.id/live"),
        WebChannel("Trans7", "https://www.transtv.co.id/live/trans7"),
        WebChannel("tvOne", trans("tvone")),
        WebChannel("Metro TV", trans("metrotv")),
        // YouTube Live resmi Kompas TV (halamannya cuma player, jadi paling ringan dan tanpa iklan situs).
        WebChannel(
            "Kompas TV",
            "https://www.youtube.com/embed/live_stream?channel=UC5BMIWZe9isJXLZZWPWvBlg&autoplay=1&mute=1&rel=0",
            trans("kompastv")
        ),
        WebChannel("RTV", trans("rtv")),
        WebChannel("TVRI", trans("tvri")),
        WebChannel("TVRI Sport", trans("tvrisport")),
        WebChannel("Moji", trans("mojitv")),
        WebChannel("BTV", trans("btv")),
        WebChannel("Jak TV", trans("jaktv")),
        WebChannel("MDTV", trans("mdtv")),
        WebChannel("Mentari TV", trans("mentaritv")),
        WebChannel("Nusantara TV", trans("nusantaratv")),
        WebChannel("Garuda TV", trans("garudatv")),
        WebChannel("DAAI TV", trans("daaitv")),
        WebChannel("CNN Indonesia", "https://www.transtv.co.id/live/cnn"),
        WebChannel("CNBC Indonesia", "https://www.transtv.co.id/live/cnbc")
    )

    /** Channel yang tampil duluan, sesuai urutan awalan ini (sisanya urut abjad). */
    val POPULAR_PREFIXES = listOf(
        "rcti", "sctv", "indosiar", "antv", "mnctv", "gtv", "transtv", "trans7", "tvone",
        "metrotv", "kompastv", "rtv", "net", "inews", "tvri", "moji", "btv", "jaktv",
        "garuda", "cnn", "cnbc", "idx", "soccer", "sport", "bein"
    )

    /** Berapa lama daftar channel disimpan di cache sebelum diunduh ulang (jam). */
    const val PLAYLIST_CACHE_HOURS = 6L

    /** Semua stream langsung dicek barengan sebelum diputar; yang gak ngejawab dalam waktu segini (detik) dianggap mati. */
    const val NATIVE_PROBE_TIMEOUT_SECONDS = 3L

    /** Stream yang lolos cek tapi gak mulai main dalam waktu segini (detik), lanjut ke sumber berikutnya. */
    const val NATIVE_START_TIMEOUT_SECONDS = 8L

    /** Halaman web yang gak ngasih stream dalam waktu segini (detik), lanjut ke sumber berikutnya. */
    const val WEB_SNIFF_TIMEOUT_SECONDS = 12L

    // Jalan pintas biar daftar di atas rapi. Gak perlu diubah.
    private fun inews(slug: String) = "https://www.inews.id/streaming/$slug"
    private fun trans(slug: String) = "https://www.transtv.co.id/live/streaming-tv/$slug"
}

/** Satu playlist M3U. [groupContains] (kalau diisi) = cuma ambil grup yang namanya mengandung teks ini. */
data class PlaylistSource(val url: String, val groupContains: String? = null)

/** Channel yang bisa diputer lewat halaman situs web. [pages] dicoba berurutan. */
class WebChannel(val name: String, vararg val pages: String)
