package com.zobaer53.zedmovies.ui.designsystem.theme

import android.content.Context
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** Setelan tampilan yang disimpan di SharedPreferences. [amoled] cuma berlaku di tema gelap. */
object ThemeSettings {
    private const val File = "rulvix_theme"
    private const val KeyAmoled = "amoled"
    private const val KeyGlass = "liquid_glass"

    var amoled by mutableStateOf(false)
        private set

    /** Mode liquid glass (default MATI). Permukaan jadi kaca bening, navbar bawah punya efek lensa. */
    var liquidGlass by mutableStateOf(false)
        private set

    fun init(context: Context) {
        amoled = runCatching {
            context.applicationContext.getSharedPreferences(File, Context.MODE_PRIVATE).getBoolean(KeyAmoled, false)
        }.getOrDefault(false)
        liquidGlass = runCatching {
            context.applicationContext.getSharedPreferences(File, Context.MODE_PRIVATE).getBoolean(KeyGlass, false)
        }.getOrDefault(false)
    }

    fun setLiquidGlass(context: Context, value: Boolean) {
        liquidGlass = value
        runCatching {
            context.applicationContext.getSharedPreferences(File, Context.MODE_PRIVATE)
                .edit().putBoolean(KeyGlass, value).apply()
        }
    }

    fun setAmoled(context: Context, value: Boolean) {
        amoled = value
        runCatching {
            context.applicationContext.getSharedPreferences(File, Context.MODE_PRIVATE)
                .edit().putBoolean(KeyAmoled, value).apply()
        }
    }
}
