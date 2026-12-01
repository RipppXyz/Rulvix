# Rulvix

Fork NoFlix (Apache-2.0) untuk Android. Lihat `NOTICE` buat kredit dan atribusi TMDB.

## Build lewat GitHub Actions

1. Settings -> Secrets and variables -> Actions -> New repository secret
   - Name: `API_KEY`, isi: API key TMDB.
2. Tab Actions -> "Build APK" -> Run workflow.
3. Kalau hijau, buka build-nya, bagian Artifacts -> download `Rulvix-apk`.

## Tampilan

- Tab bawah: Home, Movies, TV Shows, Wishlist. Movies dan TV Shows dipisah, masing-masing punya filter genre sendiri.
- Lonceng di header: daftar film yang rilis dalam 30 hari terakhir (data TMDB "now playing"). Titik merah hilang setelah daftarnya dibuka.
- Tombol panah di kiri atas player mengecilkan video jadi jendela mini (picture-in-picture) yang bisa digeser, jadi aplikasi tetap bisa dipakai.
