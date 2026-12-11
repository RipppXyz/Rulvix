<p align="center">
  <img src="docs/banner.png" alt="Rulvix+ Superapp" width="100%">
</p>

<h1 align="center">
  <img src="docs/logo.png" alt="Logo Rulvix+" width="56" align="absmiddle">
  Rulvix+
</h1>

**Bahasa Indonesia** | [English](README.en.md)

Aplikasi Android buat nonton film dan serial TV. Cari judul, lihat sinopsis dan pemerannya, simpan ke wishlist, lalu putar. Data judul dan poster dari TMDB.

Rulvix+ (nama paket tetap `com.stream.rulvix`) adalah fork dari [NoFlix](https://github.com/zobaer53/NoFlix) karya zobaer53 (Apache License 2.0), dengan banyak perubahan. Daftar lengkapnya ada di bagian [Beda dari NoFlix](#beda-dari-noflix).

[![Download Now](docs/download.svg)](https://github.com/RipppXyz/Rulvix/releases/latest/download/Rulvix.apk)

![versi](https://img.shields.io/github/v/release/RipppXyz/Rulvix?label=versi&style=flat-square&color=e50914)
![diunduh](https://img.shields.io/github/downloads/RipppXyz/Rulvix/total?label=diunduh&style=flat-square&color=444444)
![lisensi](https://img.shields.io/badge/lisensi-Apache%202.0-444444?style=flat-square)
![android](https://img.shields.io/badge/Android-8.0%2B-444444?style=flat-square)

## Tampilan

<p align="center">
  <img src="docs/screenshots/home.png" width="19%" alt="Beranda">
  <img src="docs/screenshots/movies.png" width="19%" alt="Movies">
  <img src="docs/screenshots/tvshow.png" width="19%" alt="TV Show">
  <img src="docs/screenshots/actor.png" width="19%" alt="Halaman aktor">
  <img src="docs/screenshots/player.png" width="19%" alt="Player">
</p>

## Fitur

- Banner beranda: 5 judul yang paling ramai ditonton hari ini, bisa digeser.
- Halaman Movies dan TV Show dengan filter genre, kartu 2 kolom, dan label umur (SU, 13+, 16+, 17+, 18+).
- Halaman aktor: biodata, film dan serial yang pernah dimainkan, dikelompokkan per tahun.
- Wishlist (film dan serial digabung, serial berlabel TV): ikon love di samping lonceng, atau menu titik tiga di kartu.
- Pencarian gabungan film dan serial.
- Lanjut nonton di beranda, favorit channel Live TV, status channel (hijau/merah), dan Live TV bisa jadi jendela kecil (PiP).
- Dua bahasa: Indonesia dan Inggris (ikut bahasa HP, atau pilih sendiri di Pengaturan).
- Tab bawah melayang ala Telegram, halaman detail dengan tombol Play besar, mode AMOLED, onboarding, dan pengingat tayang.
- Mode liquid glass (Pengaturan, default mati): permukaan kaca bening dan tab bawah yang membesar kayak lensa kalau ditekan dan digeser.
- Tab Football: channel olahraga gratis dari seluruh dunia, channel yang mati disembunyiin otomatis.
- Channel TV langsung di halaman TV Show, dari playlist publik plus situs web cadangan (ad blocker), pindah sumber otomatis kalau ada yang mati, bisa dicari dan difilter kategori.
- Settings: info versi dan perangkat, link repo, dan tombol cek update manual.
- Serial TV langsung ke daftar episode, dan lanjut dari menit terakhir kalau pemutar sempat crash.
- Mini player (picture-in-picture) lewat tombol panah di kiri atas player.
- Spinner loading pas video lagi buffering.
- Mode hemat RAM: di HP dengan RAM kecil, kualitas video dibatasi ke 720p atau 480p.
- Pemblokir iklan bawaan.
- Intro animasi pas app dibuka: huruf R digambar lewat garis, teks muncul, tanda + digambar, ditutup zoom ala Netflix. Ketuk layar buat lewati.
- Update otomatis: app ngasih tau pas ada versi baru, tinggal tekan Update.

## Pasang

1. Download `Rulvix.apk` lewat tombol di atas atau dari halaman [Releases](https://github.com/RipppXyz/Rulvix/releases).
2. Buka filenya. Kalau HP nanya soal install dari sumber tidak dikenal, izinkan (cuma sekali).
3. Tekan Install.

Update berikutnya muncul di dalam app.

## Build sendiri

Butuh JDK 17, Android SDK (platform 37), NDK `28.2.13676358`, dan CMake `3.22.1`.

```
git clone https://github.com/RipppXyz/Rulvix.git
cd Rulvix
echo "API_KEY=isi_api_key_tmdb_kamu" >> local.properties
./gradlew assembleDebug
```

API key TMDB gratis, daftar di [themoviedb.org](https://www.themoviedb.org/settings/api).

### Lewat GitHub Actions

1. Fork repo ini.
2. Di Settings, Secrets and variables, Actions, isi: `API_KEY`, `RELEASE_KEYSTORE_BASE64` (isi keystore dalam base64), `RELEASE_STORE_PASSWORD`, `RELEASE_KEY_ALIAS`, `RELEASE_KEY_PASSWORD`.
3. Push ke `main`, atau jalanin workflow **Build APK** manual. APK muncul di tab Releases fork kamu, dan app hasil build itu ngecek update ke repo fork-nya.

Catatan buat yang kerja di kode ada di [DEV_NOTES.md](DEV_NOTES.md).

## Beda dari NoFlix

- Nama, ikon, dan tema merah-hitam baru.
- Halaman Movies dan TV Show dengan kartu 2 kolom, label umur, dan menu wishlist.
- Banner beranda dari trending harian TMDB.
- Halaman aktor.
- Sinopsis dan biografi yang kosong di bahasa lokal diisi pakai versi Inggris.
- Serial TV langsung ke daftar episode.
- Perbaikan pemutar: spinner buffering, lanjut setelah crash, mode hemat RAM.
- Update otomatis lewat GitHub Releases.
- Dua bahasa (ID/EN), tab bawah melayang, dan halaman detail ala layanan streaming besar.
- Workflow build dan rilis GitHub Actions.

## Credit

- [NoFlix](https://github.com/zobaer53/NoFlix) oleh zobaer53, dasar dari proyek ini.
- [AdblockAndroid](https://github.com/Edsuns/AdblockAndroid) oleh Edsuns, dengan engine ad-block dari Brave.
- Daftar filter [AdGuard](https://adguard.com/).
- [Android YouTube Player](https://github.com/PierfrancescoSoffritti/android-youtube-player) oleh Pierfrancesco Soffritti.
- Data dari [TMDB](https://www.themoviedb.org/). Produk ini memakai API TMDB tapi tidak didukung atau disertifikasi oleh TMDB.

## Lisensi

[Apache License 2.0](LICENSE.txt). Lihat juga [NOTICE](NOTICE).

## Disclaimer

Rulvix tidak menyimpan atau menyediakan file video. Pemutaran memakai situs pihak ketiga yang dibuka di dalam app, dan isinya bukan tanggung jawab pengembang. Pakai dengan bijak dan sesuai hukum yang berlaku di tempatmu. Proyek ini dibuat untuk belajar.
