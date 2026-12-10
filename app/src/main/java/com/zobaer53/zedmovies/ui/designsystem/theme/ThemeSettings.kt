package com.zobaer53.zedmovies.ui.designsystem.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Setelan tampilan yang disimpan di SharedPreferences. [amoled] cuma berlaku di tema gelap. */
object ThemeSettings {
    private const val File = "rulvix_theme"
    private const val KeyAmoled = "amoled"

    var amoled by mutableStateOf(false)
        private set

    fun init(context: Context) {
        amoled = runCatching {
            context.applicationContext.getSharedPreferences(File, Context.MODE_PRIVATE).getBoolean(KeyAmoled, false)
        }.getOrDefault(false)
    }

    fun setAmoled(context: Context, value: Boolean) {
        amoled = value
        runCatching {
            context.applicationContext.getSharedPreferences(File, Context.MODE_PRIVATE)
                .edit().putBoolean(KeyAmoled, value).apply()
        }
    }
}
