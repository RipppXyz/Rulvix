# Catatan pengembangan

Biar kerja bareng gak salah jalan. Baca sebelum ngubah apa-apa.

## Proyek
- Rulvix: app Android (Kotlin, Jetpack Compose, Hilt, Room, Retrofit), fork dari NoFlix (Apache 2.0).
- Jangan hapus `LICENSE.txt` dan `NOTICE`. Itu kewajiban lisensi.
- Data judul dan aktor dari TMDB. Video diputar situs pihak ketiga di dalam WebView
  (`app/src/main/java/com/zobaer53/zedmovies/ui/webview/`). Menu pilih server di pojok kanan atas
  player itu milik situs dan sengaja tidak diubah.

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
- Jangan nambah polling, service, WorkManager, atau loop di background (boros batre).
- Semua error ditelen, jangan sampe bikin crash. Nama file APK `Rulvix.apk` dan authority
  `${applicationId}.updates` jangan diubah tanpa ngubah `build.yml` dan manifest sekaligus.
- Update cuma bisa nimpa kalau APK ditandatangani kunci yang sama. Kunci ada di GitHub Secrets.
  Jangan commit keystore atau `local.properties`.

## Label umur
- `app/src/main/assets/ratings.json` dibikin `scripts/build_ratings.py` sebelum APK dibuat
  (task Gradle `generateRatings`). Gagal atau offline = dilewat, build tetap jalan.

## Live TV
- Channel TV: baris "Live TV Channels" di atas halaman TV Show (`ui/tvshows/TvShowsScreen.kt`), "See all" buka halaman
  daftar channel (`ui/live/navigation/LiveDestination.kt`). Kodenya di `ui/live/`. Daftar channel diambil dari playlist M3U publik
  (alamat di `LiveRepository.kt`, bisa diganti), disimpan di cache 6 jam. Cuma channel https yang dipakai.
- Diputar native lewat Media3 (`LivePlayerActivity`, UI live tanpa durasi). Channel yang gak ada stream gratisnya
  (MNCTV dll) lewat situs web di `LiveWebActivity`: halaman dimuat tersembunyi dengan ad blocker, alamat .m3u8 yang
  diminta halaman ditangkap lalu diputar di pemutar native yang sama (video doang). Kalau gak ketemu 25 detik, mode
  cadangan: halaman tampil cuma videonya. Terpisah dari player film.
- Sumber playlist dan daftar channel web ada di `LiveRepository.kt`. Cuma channel ber-logo yang tampil.
- Stream milik pihak ketiga: bisa mati atau diblok kapan aja. Bukan tanggung jawab app.

## Settings
- Tab Settings (`ui/settings/`): info versi, HP, developer, repo, dan tombol "Cek update" yang langsung nanya GitHub
  (gak ikut batas 2 jam). `UpdateViewModel` dibagi lewat `LocalUpdateViewModel` dari `ZedMoviesActivity`.
- Menu bawah: Home, Movies, TV Show, Wish list, Settings.

## Gaya
- README dan dokumentasi: ringkas, bahasa biasa, gak usah berlebihan.
- Folder `ReuStream-main/` kalau ada di dalam repo itu salinan lama, abaikan atau hapus.
