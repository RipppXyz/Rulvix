package com.zobaer53.zedmovies.update

import androidx.core.content.FileProvider

/** FileProvider khusus APK update, biar gak bentrok sama FileProvider library lain. */
class UpdateFileProvider : FileProvider()
