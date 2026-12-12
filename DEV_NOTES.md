# Catatan pengembangan

Biar kerja bareng gak salah jalan. Baca sebelum ngubah apa-apa.

## Proyek
- Rulvix: app Android (Kotlin, Jetpack Compose, Hilt, Room, Retrofit), fork dari NoFlix (Apache 2.0).
- Jangan hapus `LICENSE.txt` dan `NOTICE`. Itu kewajiban lisensi.
- Data judul dan aktor dari TMDB. Video diputar situs pihak ketiga di dalam WebView
  (`app/src/main/java/com/zobaer53/zedmovies/ui/webview/`). Menu pilih server di pojok kanan atas
  player itu milik situs dan sengaja tidak diubah.

## Ganti alamat / sumber: cukup SATU file
- `app/src/main/java/com/zobaer53/zedmovies/RulvixConfig.kt` isinya domain situs film (`MOVIE_DOMAIN`),
  daftar playlist channel TV (`PLAYLISTS`), situs web cadangan per channel (`WEB_CHANNELS`), urutan channel
  populer, dan batas waktu. Edit file itu, commit, push: GitHub Actions build ulang, versi naik sendiri, app
  yang terpasang dapet dialog update.
- Kalau `RELEASE_NOTES.txt` gak diganti (sama persis dengan rilis sebelumnya), workflow gak nampilin catatan lama:
  diganti "Alamat situs dan sumber channel TV diperbarui." (kalau RulvixConfig.kt berubah) atau "Perbaikan dan
  peningkatan kecil.".

## Versi (otomatis)
- Jangan edit `versionCode` / `versionName` manual. GitHub Actions yang naikin tiap build
  (`<BASE_VERSION>.<nomor build>`) lalu bikin rilis di tab Releases.
- Ganti awalan versi lewat `BASE_VERSION` di `.github/workflows/build.yml`.
- `RELEASE_NOTES.txt` isinya CUMA perubahan rilis yang lagi dikerjain (bahasa awam, 1 poin per baris, maksimal 12 baris),
  bukan riwayat. Ganti isinya tiap ngerilis, riwayat lama sudah ada di tab Releases. Tampil di Releases dan di dialog
  update. Jangan tulis rahasia atau token.
- Judul belum rilis: Play baru kebuka 2 hari setelah tanggal rilis (`ReleaseUnlockDelayDays` di `data/model/ReleaseDate.kt`).

## Update di dalam app (`.../update/`)
- Cek rilis GitHub pas app dibuka atau balik ke layar, maksimal 2 jam sekali, dan diam jam 22.00-03.00
  waktu HP (gak ngecek, gak munculin dialog). Tombol "Nanti" = diingetin 5 jam lagi.
- `fetchLatest` nyoba API GitHub dulu (ada catatan rilis); kalau gagal (misal 403 kena batas 60/jam per IP) pakai
  jalur cadangan lewat halaman `releases/latest` (tanpa catatan rilis).
- Jangan nambah polling, service, WorkManager, atau loop di background (boros batre).
- Semua error ditelen, jangan sampe bikin crash. Nama file APK `Rulvix.apk` dan authority
  `${applicationId}.updates` jangan diubah tanpa ngubah `build.yml` dan manifest sekaligus.
- Update cuma bisa nimpa kalau APK ditandatangani kunci yang sama. Kunci ada di GitHub Secrets.
  Jangan commit keystore atau `local.properties`.

## Label umur
- `app/src/main/assets/ratings.json` dibikin `scripts/build_ratings.py` sebelum APK dibuat
  (task Gradle `generateRatings`). Gagal atau offline = dilewat, build tetap jalan.

## Live TV
- Tiap channel punya daftar sumber (`LiveChannel.sources`): stream langsung dari playlist (resolusi tertinggi dulu,
  maksimal 5), lalu halaman situs web dari `RulvixConfig.WEB_CHANNELS`. `LivePlayerActivity` ngecek SEMUA stream
  langsung barengan (cuma awal playlist, maksimal 3 detik, harus berisi `#EXTM3U`), terus memutar yang hidup dengan
  urutan paling depan. Gak ada yang hidup atau mogok 8 detik: lanjut ke halaman web (`LiveWebActivity`, 6 detik
  nangkep .m3u8). Sumber web terakhir yang gagal nampilin halamannya cuma videonya, tanpa tombol.
- Sumber dianggap berhasil kalau frame gambar pertama tampil (`onRenderedFirstFrame`), bukan cuma READY: stream
  item/audio-only kena timeout 8 detik dan dilewat.
- Tombol skip di pemutar/halaman web: `LiveHistory.markBad` nandai sumber jelek per channel (disaring di `prioritize`).
  Semua sumber jelek = tanda dihapus, mulai bersih.
- `WEB_CHANNELS` cuma isi halaman yang masuk akal (inews.id, situs Trans Media, YouTube Live Kompas TV). RCTI+ resmi
  gak dipakai (hanya di app + batas wilayah). SCTV/Indosiar/Moji dkk cuma dari playlist sampai ada halaman yang jalan.
- Sumber yang terakhir berhasil main diingat per channel (`LiveHistory`) dan dipindah ke depan pas buka berikutnya.
- Stream yang alamatnya nyebut channel lain (`urlBelongsToOther`) ditolak, biar Indosiar gak muter Moji.
- Pemutar dan layar tunggu web dua-duanya landscape (`sensorLandscape`), ada tombol X kanan atas buat keluar.
- Channel TV: baris "Live TV Channels" di atas halaman TV Show (`ui/tvshows/TvShowsScreen.kt`), "See all" buka halaman
  daftar channel (`ui/live/navigation/LiveDestination.kt`). Kodenya di `ui/live/`. Daftar channel diambil dari playlist M3U publik
  (alamat di `RulvixConfig.kt`, bisa diganti), disimpan di cache 6 jam. Cuma channel https yang dipakai.
- Diputar native lewat Media3 (`LivePlayerActivity`, UI live tanpa durasi). Channel yang gak ada stream gratisnya
  (MNCTV dll) lewat situs web di `LiveWebActivity`: halaman dimuat tersembunyi dengan ad blocker, alamat .m3u8 yang
  diminta halaman ditangkap lalu diputar di pemutar native yang sama (video doang). Kalau gak ketemu 25 detik, mode
  cadangan: halaman tampil cuma videonya. Terpisah dari player film.
- Sumber playlist dan daftar channel web ada di `RulvixConfig.kt`. Channel playlist tanpa logo gak tampil (kecuali punya sumber web).
- Cuma stream https yang dipakai (`usesCleartextTraffic=false`). Banyak stream Indonesia yang masih http, itu sebabnya
  sebagian channel cuma jalan lewat sumber web.
- Stream milik pihak ketiga: bisa mati atau diblok kapan aja. Bukan tanggung jawab app.

## Settings
- Tab Settings (`ui/settings/`): info versi, HP, developer, repo, dan tombol "Cek update" yang langsung nanya GitHub
  (gak ikut batas 2 jam). `UpdateViewModel` dibagi lewat `LocalUpdateViewModel` dari `ZedMoviesActivity`.
- Menu bawah: Home, Movies, TV Show, Wish list, Settings.

## Gaya
- README dan dokumentasi: ringkas, bahasa biasa, gak usah berlebihan.
- Folder `ReuStream-main/` kalau ada di dalam repo itu salinan lama, abaikan atau hapus.

## v22 (Live TV)
- Alasan gagal per sumber sekarang dibawa antar layar (`ExtraFail`, `failDetail()` di LiveChannel.kt), jadi layar akhir (error atau "halaman gak ada video") nampilin semua sumber.
- `LiveWebActivity`: setelah mode video-doang, 12 dtk kemudian dicek ada video main atau nggak (`CheckVideoScript`); kalau nggak, pesan + alasan, bukan layar hitam.
- `RulvixConfig.PREFERRED_HOSTS`: host andalan per channel (MNCTV -> rctiplus.id). `ExtraStream.first = true` = ditaruh di depan stream playlist.
- Alamat rctiplus.id baru (MNCTV, iNews) dari playlist publik, BELUM dites.

## v23 (Live TV)
- Vidio dibuang dari SCTV/ANTV (EXTRA_STREAMS dan WEB_CHANNELS); VidioLive.kt masih ada tapi gak dipakai config. Diganti `visionplus-stream.visionplus.id` (alamat dari massatrum/iptv, BELUM dites).
- `PREFERRED_HOSTS` jadi lunak: resolusi menang dulu, host andalan cuma buat seri. `LiveHls.guessHeight()` nebak tinggi dari alamat kalau playlist gak ngasih RESOLUTION.
- DoH (DNS lewat HTTPS) sempat dipertimbangkan buat "server gak ketemu", gak dipasang: belum ada bukti itu masalah DNS, dan butuh dependency baru yang gak bisa dites dari sini.

## v24 (Live TV)
- Playlist mikahoy045/iptv-id (sudah di PLAYLISTS): RCTI, GTV, MNCTV semuanya `https://beetv.my.id/xstreamx/rctiplus.m3u8?ch=<nama>` dengan Referer `https://m.rctiplus.com/`. iNews di playlist itu cuma `live.i-news.tv/hls/stream.m3u8`. v24 nambah beetv `ch=mnctv` dan `ch=inews` di depan (EXTRA_STREAMS, first = true). Salinan playlist yang kubaca bertanggal 2026-09-29, BELUM dites.
- Dialog skip: daftar alasan gagal sumber lain. LiveWebActivity: kalau player di iframe, catatan kecil di bawah layar.

## v25 (Live TV)
- Hasil tes user (v24): MNCTV sumber 1-7 gagal: vcdn2/live.rctiplus.id, live.unregister.xyz, cdn-livetv5.metube.id = "server gak ketemu" (host mati), beetv.my.id = HTTP 404, livetv01.rctiplus.id = timeout. Yang main cuma halaman inews.id (burik). SCTV: fikrulmkc "gak ketemu", op-flashcon-digdayahd-1.dens.tv HTTP 404, 203.77.246.2:443 SSL read error. Vision+ (sumber 1) belum ada hasil (kayaknya masih nunggu cek).
- v25: dead hosts dibuang; Vision+ master + varian 2,5 Mbps ditambah (MNCTV, iNews, SCTV, ANTV); NATIVE_PROBE_TIMEOUT 6 -> 10; layar tunggu nunjukin progres + alasan gagal (`refreshLoadingText`); LiveWebActivity ngumpulin kandidat stream 1,5 dtk lalu milih skor tertinggi (`Candidate`).
- Alamat Vision+ dari playlist publik tahun 2021-2026 campur: BELUM TERBUKTI hidup.

## v26 (Live TV)
- User ngeluh GTV gak smooth dan HP panas (RAM 4). `forceHighestSupportedBitrate` bisa milih 1080p yang berat; sekarang `setMaxVideoSize` dibatasi `RulvixConfig.MAX_VIDEO_HEIGHT = 720` dan tinggi sumber di `decide()` ikut dibatasi. Belum diukur di HP (cuma tebakan penyebab).

## v27 (branding)
- Nama tampilan jadi "Rulvix+" (`app_name`, CrashDialog, UpdateDialog). Package, applicationId, nama APK (`Rulvix.apk`) dan repo TIDAK diubah.
- Logo baru R+: `drawable-nodpi/rulvix_logo.png`, `ic_launcher_foreground.png`, `ic_launcher_monochrome.png` (dibuat dari gambar R+ hitam-latar, alpha diambil dari kecerahan). Splash sistem sekarang latar hitam.
- `ui/RulvixIntro.kt` sekarang memutar video `res/raw/rulvix_intro.mp4` (9:16, 810x1440, 60 fps, tanpa suara, ~1 MB) lewat VideoView; ketuk = lewati; gagal putar = langsung lanjut ke app. Video dirender dari skrip Python di luar repo (garis kontur R digambar, teks Poppins Bold, zoom + berkas cahaya). BELUM dites di HP.
- README: banner `docs/banner.png` dan logo `docs/logo.png`.

## v28 (Live TV)
- Laporan user: temannya bisa SCTV lewat `astatv.karaa.web.id` (API `/api/s/<id>.m3u8`, aggregator yang muncul di playlist publik dan di repo dhanytv terbaru), user sendiri gak. Dugaan (BELUM terbukti): stream SCTV ada di grup non-"Indonesia" (mis. Sports/WorldCup) dan dibuang filter `groupContains`; atau cache playlist 6 jam masih versi lama. Perbaikan: `M3uParser` selalu ambil channel yang `channelKey` ada di `MAIN_CHANNELS`; `PLAYLIST_CACHE_HOURS` 6 -> 1.
- Kalau masih belum muncul: minta user/temannya screenshot dialog skip di sumber astatv (ada "Alamat" + nomor sumber), lalu cek grup entri itu di dhanytv-ott.m3u.

## v29 (Live TV, olahraga)
- User minta channel bola lebih banyak, beIN Sports, dan ANTV. beIN Sports TIDAK ditambah: itu TV berbayar dan stream di playlist publik adalah restream tanpa izin. Yang ditambah: playlist iptv-org `categories/sports.m3u` (grup "Sports"), `ExtraStream` TVRI Sport dan Red Bull TV (grup "Sports", param baru `ExtraStream.group`). Alamat belum dites.
- ANTV: gak ada sumber publik baru yang layak. Yang ketemu cuma Vision+ (sudah ada, Wikipedia: berlangganan dan khusus Indonesia), Vidio/ANTVklik (resmi tapi dibatasi), dan link lama http/mati.

## v30 (intro)
- User: bagian zoom akhir intro belum semulus ala Netflix. Lama: zoom nabrak tembok merah polos, lalu garis cahaya tiba-tiba muncul. Baru: frame 0-7,0 dtk video lama dipakai ulang, fase zoom (7,0 sampai 9,3 dtk) dirender ulang pakai `scripts/rulvix_intro_outro.py` dari `ic_launcher_foreground.png` (kamera masuk tembus lubang huruf R, blur gerak + aberasi warna, blur vertikal bikin merah melar jadi garis tegak, 190 berkas cahaya warna-warni, kilau lensa, fade ke hitam). Durasi total 9,3 dtk (dulu 9,15), tetap 810x1440, 60 fps, tanpa suara, ~0,9 MB. Kode Kotlin gak berubah. Belum dites di HP.

## v31 (intro, versi simpel)
- User gak mau efek cahaya ala Netflix. Fase zoom v30 diganti: R+ zoom masuk tembus lubang huruf R sampai layar hitam, tanpa berkas cahaya/kilau/blur vertikal. Durasi video 8,4 dtk. Skrip: `scripts/rulvix_intro_outro.py` (sambung dari frame 7,0 video lama). Kode Kotlin gak berubah. Belum dites di HP.

## v32 (tahap 1 dari 5: Lanjut nonton + Favorit channel)
- `data/recent/RecentWatchStore.kt` (@Singleton, SharedPreferences JSON, maks 15): judul yang dibuka di `WebViewActivity` dicatat lewat `record(id, isTv)` (di onCreate). Yang disimpan cuma judul yang DIBUKA, bukan posisi menit film (situs stream cuma ngasih resume TV, dan itu sudah diurus Room `last_watched_episodes`). Sengaja bukan Room supaya gak perlu migrasi (schema JSON + AutoMigration).
- `HomeViewModel`: `recent` (flow dari store) + `resolveMeta()` ambil judul/poster lewat `GetMovieDetailsUseCase`/`GetTvShowDetailsUseCase` (pertama kali saja, lalu disimpan di store). Baris nampil kalau judul sudah ada.
- `ui/home/component/ContinueWatching.kt`: baris poster 110dp + tanda silang hapus. Ketuk = buka `WebViewActivity` lagi (film: pemutar, serial: halaman episode).
- Favorit channel: `LiveFavorites` (di LiveChannel.kt, SharedPreferences `live_favorites`, simpan `channelKey`), `LiveUiState.favorites`, `visible` naruh favorit di atas, chip "Favorit" (`FavoritesGroup`), ikon love `ic_heart_filled/outline` di baris channel, baris Live TV di tab TV Shows juga favorit duluan.
- BELUM dikompilasi dan BELUM dites di HP (kode Kotlin cuma dicek kurung seimbang).
- Digabung ke v33 (lihat bawah), bukan bertahap.

## v33 (semua fitur sisa digabung)
- Navigasi: `TopLevelDestination.Football` gantiin Wishlist. Wishlist = destination biasa (`WishlistRoute` + tombol back), dibuka lewat ikon love di `RulvixHeader` (`LocalOpenWishlist` CompositionLocal, diprovide di `ZedMoviesNavHost`). Wishlist gabungan film+serial (urut judul, tanpa tab), serial berlabel "TV" (`VerticalFeedItem(showLabel)`).
- Pencarian: `SearchResultsContainer` (smallcomponent/Container.kt) gabung dua paging source (movie + tv) selang-seling per index, label TV. Filter genre yang gak cocok buat satu jenis menyembunyikan jenis itu.
- `ui/football/FootballScreen.kt`: channel Live TV yang group/namanya mengandung sport/bola/soccer/football/liga + kartu "jadwal, skor, klasemen segera hadir". Belum ada API sepak bola.
- Skeleton: `Modifier.shimmer()` (RulvixComponents.kt) di `PosterPlaceholder` dan daftar channel loading.
- PiP Live TV: `LivePlayerActivity` (`onUserLeaveHint` -> `enterPictureInPictureMode`, tombol disembunyiin, X jendela = finish) + manifest `supportsPictureInPicture`. PiP pemutar film/serial (WebViewActivity) sudah ada dari template.
- Status channel: `LiveStatus` (probe 2 sumber native pertama, cache 10 mnt, maks 4 paralel) -> titik hijau/merah/abu di `ChannelRow`. Hijau bukan jaminan lancar; channel web-only abu.
- Animasi: fade-in gambar (Image.kt), `animateItem()` di daftar channel/wishlist/lanjut nonton. Shared element transition BELUM dibuat (sengaja, riskan tanpa kompilasi).
- Onboarding: `ui/Onboarding.kt`, tampil sekali setelah intro (flag `rulvix_prefs.onboarded`).
- AMOLED: `ThemeSettings` (SharedPreferences `rulvix_theme`), `AmoledColorScheme`/`AmoledzedMoviesColors` (Color.kt), switch di Settings. Cuma berlaku di tema gelap.
- Pengingat tayang: `notification/Reminders.kt` (SharedPreferences + AlarmManager.set inexact, receiver juga reschedule saat BOOT_COMPLETED). Tombol "Ingatkan saya" di `DetailsItem` untuk judul belum rilis; bunyi jam 09.00 di hari Play kebuka (rilis + `ReleaseUnlockDelayDays`). Izin POST_NOTIFICATIONS diminta di Android 13+.
- Kualitas manual (no 4) dan Football penuh (API) ditunda.
- BELUM dikompilasi dan BELUM dites di HP (cuma cek kurung seimbang + XML valid + cek nama fungsi yang dipanggil).

## v34 (bahasa ID/EN, navbar melayang, detail ala Netflix)
- Bahasa: `values/strings.xml` = English (default), `values-in/strings.xml` = Indonesia. Pilihan bahasa di Settings (`AppLanguage`: System/ID/EN, SharedPreferences) dan tiap Activity punya `attachBaseContext` -> `AppLanguage.wrap(base)`; ganti bahasa = `recreate()`. Tanpa appcompat. Locale qualifier menang atas `values-night`, jadi `values-in` aman.
- Teks hardcode Indonesia dipindah ke resource: Settings, UpdateDialog, CrashDialog, PersonScreen (gender/departemen/tanggal ikut locale), BrowseGridCard, HomeBanner, ContinueWatching, dialog skip + loading di LivePlayerActivity/LiveWebActivity, notifikasi pengingat.
- MASIH Indonesia saja (sengaja, teknis): alasan gagal `LiveHls`/`failDetail`, error `LiveRepository`, `VidioLive`, nama grup channel dari playlist, catatan RELEASE_NOTES (isi dialog update).
- Navbar melayang: `ZedMoviesBottomBar` Surface transparan + `shadow` + margin 18/12dp; pil tetap `primaryVariant` 96% opak.
- Detail: backdrop 600dp dengan gradien vertikal (0.25 -> 0.72 -> solid), poster 230x322dp, `RatingItem(big = true)` = tombol Play 54dp selebar layar (aksen merah, ikon 30dp), `TrailerItem` lebar. Chip rating bintang pindah ke atas tombol. Logika terkunci/belum rilis/shake tetap.
- README sekarang 2 bahasa: `README.md` (ID) dan `README.en.md`.
- BELUM dikompilasi dan BELUM dites di HP (cek kurung seimbang + XML valid saja). Anime tab dan sumber cadangan otomatis BELUM dikerjakan (nunggu jawaban user: domain cadangan, sumber anime, nasib Football).

## v36 (navbar ala Telegram, liquid glass, Football diperbanyak)
- User batalin tab Anime (v35 dibuang, TIDAK ada di v36): Football tetap. Football: sumber olahraga ditambah di `RulvixConfig.PLAYLISTS` (`PlaylistSource.keepForeign`, `sportsOnly` baru; parser `M3uParser.parse(.., keepForeign, sportsOnly)`): iptv-org sports (keepForeign), Free-TV/IPTV, mjh.nz Pluto + Samsung TV Plus (disaring cuma olahraga). Alamat BELUM dites dari sini. `FootballRoute` cek status tiap channel olahraga bertahap di latar belakang (`LiveStatus.check`, 3 sumber native pertama) dan menyembunyikan yang Down. "Bisa semua" TIDAK bisa dijamin: stream gratis mati/ganti alamat sewaktu-waktu, dan status hijau cuma berarti playlist-nya terbaca.
- Layout: tab bawah SEKARANG MENUMPUK di atas konten (`ZedMoviesApp`: Scaffold tanpa bottomBar, `Box` + `AnimatedVisibility` align bawah). Konten tahu tingginya lewat `LocalBottomBarPadding` (0 kalau bar disembunyiin); layar tingkat atas nambah padding bawah: `BrowseScreenContent`, `TvBrowseContent`, `HomeScreen`, `LiveChannelList`, `SettingsScreen`. Layar baru di tab tingkat atas WAJIB ikut nambah padding itu.
- `ZedMoviesBottomBar`: pil Telegram (tinggi 66dp, margin 18/14dp, ikon 26dp + nama 10sp lineHeight 13sp, nama pendek `nav_*`), kapsul pilihan, gesture tekan+geser (`awaitEachGesture`), kapsul membesar dan mantul (spring). Mode glass: konten direkam ke `GraphicsLayer` (`drawWithContent` di NavHost), bar menggambar salinannya dengan `BlurEffect` (blur asli cuma Android 12+) + tint putih + garis tepi gradien, TANPA glow; lensa menggambar salinan tajam yang ikut membesar bareng kapsul (graphicsLayer scale), ikon di dekat lensa ikut membesar.
- `ThemeSettings.liquidGlass` (default false, switch di Settings). Di mode glass `primaryVariant` jadi tint putih/hitam transparan (kartu, chip, kolom cari), `Modifier.liquidGlass(shape)` nambah isian + garis tepi di chip genre dan kartu Settings. Belum di semua komponen (header, dialog, tombol detail, baris channel masih tint saja). Bukan refraksi sungguhan seperti iOS (itu butuh shader AGSL, Android 13+, belum dibuat).
- BELUM dikompilasi/dites di HP. API graphics layer (`GraphicsLayer.record`, `drawLayer`, `renderEffect`) dipakai dari ingatan dokumentasi Compose BOM 2026.09: kalau build gagal, kemungkinan besar di `ZedMoviesBottomBar.kt` / `ZedMoviesApp.kt`.


- v37: perbaikan build v36 (import Composable dobel di ZedMoviesApp.kt). Sisanya sama dengan v36.

## v38 (liquid glass dirapihin)
- Keluhan user v37: glow/"AI slop", belum semua jadi kaca, lensa kurang gede, minta getar. Perbaikan: isian kaca datar (putih 3,5-7%), TANPA gradient fill; garis tepi 0,8dp alpha 0,32 -> 0,06 -> 0,18 (`GlassBorderBrush`); bayangan bar dikecilin; `primaryVariant` mode glass 6%.
- Lensa: skala tekan 1,6x/1,5x (keluar dari tinggi bar), isi di bawahnya dibesarkan lagi (`withTransform` scale pivot tengah), ikon dekat lensa membesar sampai 1,32x.
- Haptic (mode glass saja): `LongPress` saat tekan, `TextHandleMove` tiap lewat batas tab selama geser.
- `Modifier.liquidGlass` ditambah ke: kolom cari header, baris channel + logo + kartu Live, notifikasi, Lanjut nonton, dialog update, tombol back/wishlist. Blur backdrop asli HANYA di tab bawah: permukaan di dalam konten tidak bisa merekam layer yang sedang merekam dirinya sendiri (rekursi), jadi cuma tint + garis tepi.

## v39 (liquid glass refraksi asli)
- `ui/component/GlassFx.kt`: shader AGSL (`RuntimeShader`, API 33) untuk kapsul: zoom di tengah (`magnify`<1), kompresi di tepi (`rimBend`, mirip lensa cembung/gelembung), dispersi warna tipis (`aberration`), garis pantulan tipis kiri-atas/kanan-bawah (`spec`), tanpa glow. `GlassFx.effect(...)` return null di API < 33 -> `ZedMoviesBottomBar` pakai cadangan (kapsul + pembesaran biasa seperti v38).
- Pil bar: layer blur + shader (chain blur lalu refraksi tipis). Lensa: layer sendiri (ukuran kapsul + `LensPad` 20dp supaya ada isi di luar tepi buat disampel), tekanan (`press`) mengatur kuat zoom/bengkok/dispersi. Uniform di-set ulang tiap recomposition lewat `SideEffect`.
- Hemat baterai: `ZedMoviesApp` -> `glass = liquidGlass && lifecycle RESUMED`. Pemutar film (WebViewActivity), Live (LivePlayerActivity) dan trailer = Activity terpisah, jadi layar utama STOPPED dan rekaman/blur/shader berhenti. Balik dari mini player/PiP/pemutar = RESUMED lagi, kaca nyala dari awal.
- BELUM dikompilasi/dites; shader AGSL salah ketik baru ketahuan di perangkat (crash saat `RuntimeShader(...)`). Kalau crash di Android 13+: cek AGSL di `GlassFx.Agsl`.


## v40 (perbaikan navbar + kaca)
- Akar bug "kapsul merah setengah" + lensa kaca geser: Box lensa pakai `size(w, 94dp)` padahal induknya cuma 66dp, jadi ukurannya dipotong induk. Sekarang dibungkus `wrapContentSize(TopStart, unbounded = true)`.
- Pil kaca: bayangan `shadow` dimatiin di mode kaca (tembus ke isi kaca bikin gelap), blur 26 -> 3 (Android 13+) / 8 (cadangan).
- Shader `GlassFx.kt` ditulis ulang: bezel refraksi berbasis jarak ke tepi (bisa melipat), dispersi warna, garis pantulan + pita lembut di tepi, tint tipis. Belum pernah dijalankan; kalau crash cek AGSL / `ZedMoviesBottomBar.kt`.

## v43 (tampilan ala Netflix)
- Tab bawah = Home, Live TV, Search, Settings (`TopLevelDestination`). Movies/TV Shows/Football dihapus dari navigasi; Search & Live jadi tab (nambah `LocalBottomBarPadding`). `ui/movies` dan `ui/tvshows` masih ada di kode tapi nggak dipasang di NavHost.
- Home gabung film+serial (`HomeScreen.kt`, `home/component/NetflixRows.kt`): chip Shows/Movies/My List, baris trending/popular/top rated + baris per genre dari data yang sudah ke-load. `HomeViewModel` sekarang ngeload Movie Trending/Popular/TopRated/NowPlaying dan TV Trending/Popular/TopRated.
- Detail (`details/components/Details.kt`): trailer YouTube inline muted (`InlineTrailer` di Trailer.kt), Play putih, tab Episodes/More Like This/Cast. Data episode + rekomendasi dari `DetailsExtrasViewModel` (endpoint baru `tv/{id}/season/{n}` dan `.../recommendations` di `TvShowService`/`MovieService`). TV show NGGAK lagi lompat ke halaman series; episode dibuka langsung lewat `WebViewActivity` extras `season` + `episode`.
- Tema gelap diganti palet Netflix (hitam pekat, abu #262626, merah #E50914).
- Belum dikompilasi (cuma cek kurung). Kalau gagal build, curiganya: `Trailer.kt` (API YouTubePlayer mute/unMute/IFramePlayerOptions), `Details.kt`, `NetflixRows.kt`.
