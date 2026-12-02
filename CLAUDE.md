# CLAUDE.md

Catatan buat Claude tiap kali kerja di repo ini. Baca dulu sebelum ngubah apa-apa.

## Soal proyek
- Rulvix: app Android (Kotlin + Jetpack Compose + Hilt), fork dari NoFlix (Apache 2.0).
- Jangan hapus `LICENSE.txt` dan `NOTICE`. Itu kewajiban lisensi Apache.
- Folder `ReuStream-main/` di dalam repo itu salinan lama. Jangan diedit, sebaiknya dihapus.
- Gak ada akses internet di sandbox, jadi build gak bisa dites. Tulis kode yang hati-hati
  (import lengkap, tipe jelas) dan bilang ke user kalo belum dites.

## Cara ngomong ke user
- Bahasa Indonesia santai kayak temen, penjelasan simpel banget, langkah per langkah.
- Kasih file full (atau zip full) plus instruksi persis: file mana, taruh di mana, ganti apa.
- User gak mau ribet. Jangan nanya banyak-banyak.

## Versi (otomatis)
- JANGAN edit `versionCode` / `versionName` manual. GitHub Actions yang naikin tiap build
  (`1.0.<nomor build>`) dan langsung bikin rilis di repo publik.
- Mau ganti awalan versi (misal 2.0.x): ubah `BASE_VERSION` di `.github/workflows/build.yml`.
- Tiap ada perubahan yang kerasa buat user, update `RELEASE_NOTES.txt` (1-3 baris, bahasa awam).
  Isinya tampil publik dan muncul di dialog update. Jangan tulis rahasia, token, atau nama repo private.

## Sistem update di app (folder `app/src/main/java/.../update/`)
- Cek rilis ke GitHub cuma pas app dibuka, maksimal 1 jam sekali. Tombol "Nanti" = diingetin 5 jam lagi.
- JANGAN nambah polling, service, WorkManager, atau loop di background (boros batre).
- Semua error ditelen, jangan sampe bikin crash. Jangan ubah nama file APK `Rulvix.apk`
  atau authority `${applicationId}.updates` tanpa ngubah build.yml dan manifest sekaligus.
- Update cuma bisa nimpa kalo APK ditandatangani kunci yang sama. Kunci ada di GitHub Secrets.
  Jangan pernah commit keystore atau `local.properties`.

## Repo publik
- Isi README, tombol download, dan lisensi repo publik ada di `release-repo/` (template).
  `__REPO__` diganti otomatis sama build.yml. Kodenya sendiri tetap di repo private ini.
- README ditulis santai gaya orang biasa: pendek, gak pake emoji berderet, gak ada daftar fitur kembar.
