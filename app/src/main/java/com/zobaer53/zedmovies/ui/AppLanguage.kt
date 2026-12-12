package com.zobaer53.zedmovies.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.res.Configuration
import java.util.Locale

/**
 * Pilihan bahasa app: Inggris (default), Indonesia, atau ikut sistem. Disimpan di
 * SharedPreferences dan dipasang di tiap Activity lewat [wrap] di attachBaseContext.
 * Ganti bahasa = simpan pilihan lalu recreate() activity yang lagi tampil.
 */
object AppLanguage {
    const val System = "system"
    const val Indonesian = "id"
    const val English = "en"

    private const val File = "rulvix_lang"
    private const val Key = "lang"

    fun saved(context: Context): String = runCatching {
        context.applicationContext.getSharedPreferences(File, Context.MODE_PRIVATE).getString(Key, English) ?: English
    }.getOrDefault(English)

    fun set(context: Context, tag: String) {
        runCatching {
            context.applicationContext.getSharedPreferences(File, Context.MODE_PRIVATE).edit().putString(Key, tag).apply()
        }
    }

    /** Locale yang dipakai app sekarang (buat format tanggal dsb). */
    fun locale(context: Context): Locale = when (saved(context)) {
        Indonesian -> Locale("id", "ID")
        English -> Locale.ENGLISH
        else -> Locale.getDefault()
    }

    fun wrap(base: Context): Context {
        val tag = saved(base)
        if (tag == System) return base
        val locale = if (tag == Indonesian) Locale("id", "ID") else Locale.ENGLISH
        Locale.setDefault(locale)
        val config = Configuration(base.resources.configuration)
        config.setLocale(locale)
        return base.createConfigurationContext(config)
    }

    fun Context.findActivity(): Activity? {
        var c: Context? = this
        while (c is ContextWrapper) {
            if (c is Activity) return c
            c = c.baseContext
        }
        return null
    }
}
