package com.zobaer53.zedmovies.update

import android.content.Context
import androidx.core.content.pm.PackageInfoCompat
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/** Info rilis terbaru dari GitHub Releases. */
data class UpdateInfo(
    val versionCode: Long,
    val versionName: String,
    val apkUrl: String,
    val notes: String,
    val sizeBytes: Long
) {
    fun toJson(): String = JSONObject()
        .put("c", versionCode).put("n", versionName).put("u", apkUrl)
        .put("t", notes).put("s", sizeBytes).toString()

    companion object {
        fun fromJson(text: String): UpdateInfo? = try {
            val o = JSONObject(text)
            UpdateInfo(o.getLong("c"), o.getString("n"), o.getString("u"), o.optString("t"), o.optLong("s"))
        } catch (e: Exception) {
            null
        }
    }
}

/**
 * Ngecek rilis terbaru ke GitHub. Dipanggil CUMA pas app dibuka (bukan di background),
 * dan paling cepat 2 jam sekali (dan diam jam 22.00-03.00). Semua error ditelen: gagal ngecek = diem aja.
 */
object UpdateChecker {
    private const val PREFS = "update_prefs"
    private const val KEY_LAST_CHECK = "last_check"
    private const val KEY_SNOOZE_UNTIL = "snooze_until"
    private const val KEY_SNOOZE_CODE = "snooze_code"
    private const val KEY_CACHED = "cached_info"

    /** Nama file APK di rilis. Harus sama persis dengan yang diupload build.yml. */
    const val APK_NAME = "Rulvix.apk"

    private const val CHECK_EVERY_MS = 2 * 60 * 60 * 1000L
    /** Tombol "Nanti": diingetin lagi setelah 5 jam. */
    private const val SNOOZE_MS = 5 * 60 * 60 * 1000L

    private fun prefs(context: Context) =
        context.applicationContext.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun installedVersionCode(context: Context): Long = try {
        PackageInfoCompat.getLongVersionCode(
            context.packageManager.getPackageInfo(context.packageName, 0)
        )
    } catch (e: Exception) {
        Long.MAX_VALUE // gak bisa baca versi sendiri -> jangan pernah nawarin update
    }

    /** Jam 22.00 sampai 02.59 waktu HP: gak ngecek dan gak munculin dialog update. */
    fun isQuietHour(): Boolean {
        val hour = java.util.Calendar.getInstance().get(java.util.Calendar.HOUR_OF_DAY)
        return hour >= 22 || hour < 3
    }

    fun isDue(context: Context): Boolean {
        val last = prefs(context).getLong(KEY_LAST_CHECK, 0L)
        val now = System.currentTimeMillis()
        return last > now || now - last >= CHECK_EVERY_MS
    }

    fun markChecked(context: Context) {
        prefs(context).edit().putLong(KEY_LAST_CHECK, System.currentTimeMillis()).apply()
    }

    fun snooze(context: Context, versionCode: Long) {
        prefs(context).edit()
            .putLong(KEY_SNOOZE_UNTIL, System.currentTimeMillis() + SNOOZE_MS)
            .putLong(KEY_SNOOZE_CODE, versionCode)
            .apply()
    }

    /** Versi yang lebih baru dari yang di-snooze langsung ditawarin lagi. */
    fun isSnoozed(context: Context, versionCode: Long): Boolean {
        val p = prefs(context)
        return p.getLong(KEY_SNOOZE_CODE, -1L) == versionCode &&
            System.currentTimeMillis() < p.getLong(KEY_SNOOZE_UNTIL, 0L)
    }

    fun saveCached(context: Context, info: UpdateInfo) {
        prefs(context).edit().putString(KEY_CACHED, info.toJson()).apply()
    }

    fun loadCached(context: Context): UpdateInfo? =
        prefs(context).getString(KEY_CACHED, null)?.let { UpdateInfo.fromJson(it) }

    /**
     * Rilis terbaru. Jalur utama: API GitHub (lengkap dengan catatan rilis). API tanpa login dibatasi
     * 60 permintaan per jam per alamat IP (jaringan seluler yang dipakai ramai-ramai gampang kena
     * 403), jadi kalau gagal dicoba jalur cadangan lewat halaman rilis biasa yang gak kena batas itu.
     */
    suspend fun fetchLatest(repo: String): UpdateInfo? = withContext(Dispatchers.IO) {
        fetchViaApi(repo) ?: fetchViaReleasePage(repo)
    }

    private fun fetchViaApi(repo: String): UpdateInfo? {
        var conn: HttpURLConnection? = null
        return try {
            conn = (URL("https://api.github.com/repos/$repo/releases/latest").openConnection() as HttpURLConnection).apply {
                connectTimeout = 10_000
                readTimeout = 10_000
                setRequestProperty("Accept", "application/vnd.github+json")
                setRequestProperty("User-Agent", "Rulvix-Updater")
            }
            if (conn.responseCode != 200) return null
            val json = JSONObject(conn.inputStream.bufferedReader().use { it.readText() })
            val tag = json.optString("tag_name")
            // Tag-nya "v2.0.12": angka terakhir = versionCode (nomor build).
            val code = Regex("(\\d+)\\D*$").find(tag)?.groupValues?.get(1)?.toLongOrNull() ?: return null
            val assets = json.optJSONArray("assets") ?: return null
            var url: String? = null
            var size = 0L
            for (i in 0 until assets.length()) {
                val a = assets.getJSONObject(i)
                if (a.optString("name") == APK_NAME) {
                    url = a.optString("browser_download_url")
                    size = a.optLong("size")
                    break
                }
            }
            if (url.isNullOrBlank() || !url.startsWith("https://")) return null
            // Catatan rilis: maksimal 12 poin, dipotong per baris (bukan di tengah kalimat).
            val notes = json.optString("body").lines()
                .map { it.trim() }.filter { it.isNotEmpty() }
                .take(12).joinToString("\n")
            UpdateInfo(code, tag.removePrefix("v"), url, notes, size)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    /**
     * Cadangan tanpa API: `github.com/<repo>/releases/latest` mengalihkan ke `/releases/tag/<tag>`,
     * dan APK-nya selalu di `/releases/download/<tag>/Rulvix.apk`. Catatan rilis gak ikut (kosong).
     */
    private fun fetchViaReleasePage(repo: String): UpdateInfo? {
        var conn: HttpURLConnection? = null
        return try {
            conn = openNoRedirect("https://github.com/$repo/releases/latest", "GET")
            if (conn.responseCode !in 300..399) return null
            val location = conn.getHeaderField("Location") ?: return null
            conn.disconnect()
            val tag = location.substringAfter("/releases/tag/", "").substringBefore('?').substringBefore('/')
            if (tag.isBlank()) return null
            val code = Regex("(\\d+)\\D*$").find(tag)?.groupValues?.get(1)?.toLongOrNull() ?: return null
            val apk = "https://github.com/$repo/releases/download/$tag/$APK_NAME"
            // APK-nya beneran ada? (200 atau dialihkan ke penyimpanan file = ada, 404 = belum ada)
            conn = openNoRedirect(apk, "HEAD")
            if (conn.responseCode !in 200..399) return null
            UpdateInfo(code, tag.removePrefix("v"), apk, "", 0L)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            null
        } finally {
            conn?.disconnect()
        }
    }

    private fun openNoRedirect(address: String, method: String): HttpURLConnection =
        (URL(address).openConnection() as HttpURLConnection).apply {
            instanceFollowRedirects = false
            requestMethod = method
            connectTimeout = 10_000
            readTimeout = 10_000
            setRequestProperty("User-Agent", "Rulvix-Updater")
        }
}
