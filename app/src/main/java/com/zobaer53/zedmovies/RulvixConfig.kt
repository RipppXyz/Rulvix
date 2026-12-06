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
        // Gist playlist lokal Indonesia: ANTV (CDN Vidio) dan Indosiar, https.
        PlaylistSource("https://gist.githubusercontent.com/Reymondo123/324344d1cc5c429d7b7f3a013a73bdd7/raw/IPTV_LOKAL_INDONESIA.m3u"),
        // byte-tv (MIT): ~195 channel Indonesia dengan header Referer/User-Agent per channel.
        PlaylistSource("https://raw.githubusercontent.com/geterrorcode-me/byte-tv/main/app/src/main/assets/channels.m3u"),
        // dhanytv: playlist TV Indonesia yang di-update otomatis tiap hari (MIT). Versi OTT = HLS saja, tanpa DRM.
        // Grup "Indonesia" biar channel dari 27 negara lain gak ikut masuk daftar.
        PlaylistSource("https://raw.githubusercontent.com/dhasap/dhanytv/main/dhanytv-ott.m3u", groupContains = "Indonesia"),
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
        // Situs berita MNC (halaman cuma player). RCTI+ resmi gak dipakai: "hanya di app" dan dibatasi wilayah.
        WebChannel("RCTI", inews("rcti"), "https://www.transtv.co.id/live/streaming-tv/rcti"),
        WebChannel("MNCTV", inews("mnctv"), "https://www.transtv.co.id/live/streaming-tv/mnc"),
        WebChannel("GTV", inews("gtv")),
        WebChannel("iNews", "https://tv.inews.id/streaming", "https://www.transtv.co.id/live/streaming-tv/inews"),
        // Situs resmi Trans Media (Trans TV, Trans7, CNN Indonesia, CNBC Indonesia).
        WebChannel("Trans TV", "https://www.transtv.co.id/live"),
        WebChannel("Trans7", "https://www.transtv.co.id/live/trans7"),
        WebChannel("CNN Indonesia", "https://www.transtv.co.id/live/cnn"),
        WebChannel("CNBC Indonesia", "https://www.transtv.co.id/live/cnbc"),
        // YouTube Live resmi Kompas TV (halamannya cuma player, tanpa iklan situs).
        WebChannel(
            "Kompas TV",
            "https://www.youtube.com/embed/live_stream?channel=UC5BMIWZe9isJXLZZWPWvBlg&autoplay=1&mute=1&rel=0"
        ),
        // SCTV: situs resmi dulu, lalu halaman live di situs Trans Media (Vidio dibuang: cuma nampilin beranda/layar item).
        WebChannel(
            "SCTV",
            "https://www.sctv.co.id/live-streaming/",
            "https://www.transtv.co.id/live/streaming-tv/sctv"
        ),
        // ANTV dan Indosiar: stream playlist-nya mati (server gak ketemu), jadi lewat halaman live situs
        // Trans Media (daftar channel-nya publik) dan IndiHome TV. Belum teruji: kalau item, tombol skip bisa dipakai.
        WebChannel(
            "ANTV",
            "https://www.antvklik.com/livestream",
            "https://www.indihometv.com/livetv/antv",
            "https://www.transtv.co.id/live/streaming-tv/antv"
        ),
        WebChannel("Indosiar", "https://www.indihometv.com/livetv/indosiar", "https://www.transtv.co.id/live/streaming-tv/indosiar")
        // tvOne, Moji, dll: belum ada halaman web yang aku tahu bisa diputar tanpa login/app, jadi cuma dari playlist.
        // Punya halaman yang kamu tahu jalan? Tambah di sini:
        // WebChannel("tvOne", "https://alamat-halaman-yang-jalan")
    )

    /**
     * Stream langsung tambahan per channel, selalu ikut dicoba (di belakang stream dari playlist) dan
     * bikin channelnya tetap muncul walau gak ada di playlist mana pun. Nambah satu baris di sini
     * cukup kalau nemu alamat .m3u8 yang jalan. Alamat yang mati otomatis dilewat.
     */
    val EXTRA_STREAMS = listOf(
        ExtraStream("SCTV", "https://cdn-livetv1.metube.id/hls/sctv_480/index.m3u8"),
        ExtraStream("Indosiar", "https://live.cdn.indostream.net/indosiar/tracks-v1a1/mono.m3u8"),
        // SCTV dan ANTV lewat server HLS Vision+ (playlist induk, isinya beberapa kualitas, pemutar milih yang
        // paling tajam). Alamat dari playlist publik (massatrum/iptv), belum bisa dites dari sini: yang mati dilewat.
        ExtraStream("SCTV", "https://visionplus-stream.visionplus.id/live/eds/SCTV-intel/sa_hls/SCTV-intel.m3u8", first = true),
        ExtraStream("ANTV", "https://visionplus-stream.visionplus.id/live/eds/ANTV-radeon/sa_hls/ANTV-radeon.m3u8", first = true),
        // Proxy UseeTV (alamat SCTV dari playlist publik; ANTV nebak pola namanya, mati ya dilewat).
        ExtraStream("SCTV", "https://fikrulmkc.my.id/bagus/usee-sctv.m3u8", first = true),
        ExtraStream("ANTV", "https://fikrulmkc.my.id/bagus/usee-antv.m3u8", first = true),

        // MNCTV dan iNews lewat server RCTI+ (sama kayak GTV), ditaruh PALING DEPAN. Alamat dari playlist publik
        // (belum bisa dites dari sini, yang mati otomatis dilewat). Yang berakhiran "_fta.m3u8" itu playlist induk
        // (isi beberapa kualitas), pemutar milih yang paling tajam; "_720p" dan "avc1_1537200" kualitas sedang-tinggi.
        // Header Referer/User-Agent RCTI+ ngikut HOST_HEADERS di bawah.
        // Satu situs buat satu grup MNC: RCTI, GTV, MNCTV (dan iNews) di playlist publik semuanya lewat beetv.my.id
        // dengan Referer m.rctiplus.com. Jadi MNCTV dan iNews didahulukan dari sini, sama kayak RCTI dan GTV.
        ExtraStream("MNCTV", "https://beetv.my.id/xstreamx/rctiplus.m3u8?ch=mnctv", referrer = "https://m.rctiplus.com/", first = true),
        ExtraStream("iNews", "https://beetv.my.id/xstreamx/rctiplus.m3u8?ch=inews", referrer = "https://m.rctiplus.com/", first = true),
        ExtraStream("MNCTV", "https://vcdn2.rctiplus.id/live/eds/mnctv_fta/live_fta/mnctv_fta-avc1_1537200=7-mp4a_64000_eng=2.m3u8", first = true),
        ExtraStream("MNCTV", "https://live.unregister.xyz/live/eds/mnctv_fta/live_fta/mnctv_fta-avc1_1537200=6-mp4a_64000_eng=2.m3u8", first = true),
        ExtraStream("MNCTV", "https://vcdn2.rctiplus.id/live/eds/mnctv_fta/live_fta/mnctv_fta.m3u8", first = true),
        ExtraStream("MNCTV", "https://live.rctiplus.id/rctiplus/mnctv_720p.m3u8", first = true),
        ExtraStream("MNCTV", "https://livetv01.rctiplus.id/live/eds/MNCTV_2021/live_fta/MNCTV_2021-avc1_800000=6-mp4a_96000=2.m3u8"),
        // iNews: versi 1.5 Mbps (HD) didahulukan, 800 kbps (yang burik) cuma cadangan.
        ExtraStream("iNews", "https://vcdn2.rctiplus.id/live/eds/inews_fta/live_fta/inews_fta.m3u8", first = true),
        ExtraStream("iNews", "https://vcdn2.rctiplus.id/live/eds/inews_fta/live_fta/inews_fta-avc1_1537200=6-mp4a_64000_eng=2.m3u8", first = true),
        ExtraStream("iNews", "https://live.rctiplus.id/rctiplus/inews_720p.m3u8", first = true),
        ExtraStream("iNews", "https://livetv01.rctiplus.id/live/eds/INEWS_2021/live_fta/INEWS_2021-avc1_800000=8-mp4a_96000=2.m3u8")
    )

    /**
     * Host andalan per channel (kunci channel -> potongan alamat). Resolusi tetap yang utama: sumber paling
     * tajam menang; kalau ada yang sama tajam, yang dari host andalan didahulukan. Jadi host andalan yang
     * burik gak ngalahin sumber lain yang HD.
     */
    val PREFERRED_HOSTS = mapOf(
        "mnctv" to listOf("beetv.my.id", "rctiplus.id"),
        "inews" to listOf("beetv.my.id", "rctiplus.id")
    )

    /**
     * Potongan alamat stream yang dibuang dari SEMUA channel (misal nama server yang ketahuan muter
     * channel luar negeri). Alamat server tiap sumber kelihatan di dialog skip ("Alamat: ...").
     */
    val BLOCKED_URL_PARTS = listOf<String>()

    /**
     * Header wajib per server stream, dipakai kalau playlist-nya sendiri gak nyebut. Contoh dari
     * README byte-tv: server RCTI+ minta Referer rctiplus.com dan User-Agent "NSPlayer".
     * [hostSuffix] dicocokkan ke akhir nama server stream.
     */
    val HOST_HEADERS = listOf(
        HostHeaders("rctiplus.id", referrer = "https://www.rctiplus.com/", userAgent = "NSPlayer/12.00.9651.000")
    )

    /**
     * Channel utama yang SELALU tampil walau playlist gak ngasih logonya (diganti inisial huruf).
     * Channel lain tanpa logo disembunyiin biar daftarnya rapi. Isinya kunci channel (lihat channelKey).
     */
    val MAIN_CHANNELS = setOf(
        "rcti", "sctv", "indosiar", "antv", "mnctv", "gtv", "transtv", "trans7", "tvone",
        "metrotv", "kompastv", "rtv", "inews", "tvri", "moji", "net"
    )

    /**
     * Daftar filter iklan TAMBAHAN buat webview channel TV (di atas 5 daftar bawaan yang sama dengan
     * pemutar film). Dipasang sekali walau filter sudah terpasang dari film. Nambah daftar baru di
     * sini? Naikin [EXTRA_AD_FILTERS_VERSION] biar dipasang ke semua yang sudah update.
     */
    val EXTRA_AD_FILTERS = mapOf(
        "AdGuard Mobile Ads" to "https://filters.adtidy.org/extension/chromium/filters/11.txt",
        "ABPindo (iklan Indonesia)" to "https://raw.githubusercontent.com/ABPindo/indonesianadblockrules/master/subscriptions/abpindo.txt"
    )
    const val EXTRA_AD_FILTERS_VERSION = 1

    /** Channel yang tampil duluan, sesuai urutan awalan ini (sisanya urut abjad). */
    val POPULAR_PREFIXES = listOf(
        "rcti", "sctv", "indosiar", "antv", "mnctv", "gtv", "transtv", "trans7", "tvone",
        "metrotv", "kompastv", "rtv", "net", "inews", "tvri", "moji", "btv", "jaktv",
        "garuda", "cnn", "cnbc", "idx", "soccer", "sport", "bein"
    )

    /** Berapa lama daftar channel disimpan di cache sebelum diunduh ulang (jam). */
    const val PLAYLIST_CACHE_HOURS = 6L

    /**
     * Semua stream langsung dicek barengan sebelum diputar; yang gak ngejawab dalam waktu segini (detik) dianggap mati.
     * Playlist induk butuh 2 permintaan berurutan (induk lalu kualitasnya) dan semua cek jalan barengan di data HP,
     * jadi 3 detik kelamaan bikin stream yang sebenernya hidup ikut dianggap mati.
     */
    const val NATIVE_PROBE_TIMEOUT_SECONDS = 6L

    /** Stream yang lolos cek tapi gak mulai main dalam waktu segini (detik), lanjut ke sumber berikutnya. */
    const val NATIVE_START_TIMEOUT_SECONDS = 8L

    /** Halaman web yang gak ngasih stream dalam waktu segini (detik), lanjut ke sumber berikutnya. */
    const val WEB_SNIFF_TIMEOUT_SECONDS = 6L

    // Jalan pintas biar daftar di atas rapi. Gak perlu diubah.
    private fun inews(slug: String) = "https://www.inews.id/streaming/$slug"
}

/** Satu playlist M3U. [groupContains] (kalau diisi) = cuma ambil grup yang namanya mengandung teks ini. */
data class PlaylistSource(val url: String, val groupContains: String? = null)

/** Channel yang bisa diputer lewat halaman situs web. [pages] dicoba berurutan. */
class WebChannel(val name: String, vararg val pages: String)

/** Header buat server stream yang namanya berakhiran [hostSuffix]. Yang diisi playlist tetap menang. */
class HostHeaders(val hostSuffix: String, val referrer: String? = null, val userAgent: String? = null)

/** Satu stream langsung tambahan buat channel [name] (lihat [RulvixConfig.EXTRA_STREAMS]). */
class ExtraStream(
    val name: String,
    val url: String,
    val referrer: String? = null,
    /** true = ditaruh di DEPAN stream dari playlist (default: di belakangnya). */
    val first: Boolean = false
)
