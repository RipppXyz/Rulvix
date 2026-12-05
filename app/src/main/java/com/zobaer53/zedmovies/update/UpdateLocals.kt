package com.zobaer53.zedmovies.update

import androidx.compose.runtime.staticCompositionLocalOf

/**
 * UpdateViewModel milik activity, dibagi ke seluruh layar supaya tombol "Cek update" di Settings
 * dan dialog update memakai state yang sama.
 */
val LocalUpdateViewModel = staticCompositionLocalOf<UpdateViewModel?> { null }
