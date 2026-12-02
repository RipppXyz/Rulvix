package com.zobaer53.zedmovies.update

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.core.content.FileProvider
import androidx.core.content.pm.PackageInfoCompat
import java.io.File
import java.net.HttpURLConnection
import java.net.URL
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

/** Download APK ke cache app, cek isinya bener, terus buka layar install bawaan Android. */
object UpdateInstaller {
    private fun dir(context: Context) = File(context.cacheDir, "updates")

    suspend fun cleanup(context: Context) {
        withContext(Dispatchers.IO) {
            try {
                dir(context).deleteRecursively()
            } catch (e: Exception) {
                // gak penting
            }
        }
    }

    fun canInstall(context: Context): Boolean = context.packageManager.canRequestPackageInstalls()

    fun openInstallSettings(context: Context) {
        val intent = Intent(
            Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES,
            Uri.parse("package:${context.packageName}")
        ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }

    /** Return file APK kalo sukses, null kalo gagal atau APK-nya gak valid. */
    suspend fun download(context: Context, info: UpdateInfo, onProgress: (Float) -> Unit): File? =
        withContext(Dispatchers.IO) {
            val folder = dir(context)
            folder.mkdirs()
            val part = File(folder, "${UpdateChecker.APK_NAME}.part")
            val out = File(folder, UpdateChecker.APK_NAME)
            part.delete()
            out.delete()
            var conn: HttpURLConnection? = null
            try {
                conn = (URL(info.apkUrl).openConnection() as HttpURLConnection).apply {
                    connectTimeout = 15_000
                    readTimeout = 30_000
                    instanceFollowRedirects = true
                    setRequestProperty("User-Agent", "Rulvix-Updater")
                }
                if (conn.responseCode != 200) return@withContext null
                val total = if (conn.contentLengthLong > 0) conn.contentLengthLong else info.sizeBytes
                conn.inputStream.use { input ->
                    part.outputStream().use { output ->
                        val buffer = ByteArray(32 * 1024)
                        var done = 0L
                        var lastPercent = -1
                        while (true) {
                            val n = input.read(buffer)
                            if (n < 0) break
                            ensureActive()
                            output.write(buffer, 0, n)
                            done += n
                            if (total > 0) {
                                val percent = (done * 100 / total).toInt()
                                if (percent != lastPercent) {
                                    lastPercent = percent
                                    onProgress(percent / 100f)
                                }
                            }
                        }
                    }
                }
                if (!part.renameTo(out)) return@withContext null
                if (!isValidApk(context, out, info.versionCode)) {
                    out.delete()
                    return@withContext null
                }
                out
            } catch (e: CancellationException) {
                part.delete()
                throw e
            } catch (e: Exception) {
                part.delete()
                null
            } finally {
                conn?.disconnect()
            }
        }

    /** APK harus punya package yang sama dengan app ini dan versinya sesuai rilis. */
    private fun isValidApk(context: Context, file: File, minCode: Long): Boolean {
        val archive = context.packageManager.getPackageArchiveInfo(file.absolutePath, 0) ?: return false
        return archive.packageName == context.packageName &&
            PackageInfoCompat.getLongVersionCode(archive) >= minCode
    }

    fun install(context: Context, file: File) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.updates", file)
        val intent = Intent(Intent.ACTION_VIEW)
            .setDataAndType(uri, "application/vnd.android.package-archive")
            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
        context.startActivity(intent)
    }
}
