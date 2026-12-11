package com.zobaer53.zedmovies.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.BorderStroke
import com.zobaer53.zedmovies.ui.designsystem.theme.ThemeSettings

/**
 * Tinggi tab bawah yang melayang. Layar tingkat atas (Home, Movies, TV, Football, Settings) menambah
 * ini ke padding bawah daftarnya, soalnya tab bawah sekarang MENUMPUK di atas konten (bukan lagi
 * mengambil jatah layout), supaya konten bisa lewat di belakang kaca.
 */
val LocalBottomBarPadding = compositionLocalOf<Dp> { 0.dp }

/** Garis tepi kaca: terang di pojok atas-kiri dan bawah-kanan, hampir hilang di tengah (pantulan tepi iPhone). */
val GlassBorderBrush: Brush = Brush.linearGradient(
    listOf(Color.White.copy(alpha = 0.65f), Color.White.copy(alpha = 0.08f), Color.White.copy(alpha = 0.40f))
)

/**
 * Permukaan kaca bening kalau mode liquid glass aktif di Settings; kalau mati, modifier ini TIDAK
 * ngapa-ngapain. Tanpa glow: cuma isian putih tipis + garis tepi.
 */
fun Modifier.liquidGlass(shape: Shape): Modifier =
    if (ThemeSettings.liquidGlass) {
        this
            .background(
                Brush.verticalGradient(listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.06f))),
                shape
            )
            .border(BorderStroke(1.dp, GlassBorderBrush), shape)
    } else {
        this
    }
