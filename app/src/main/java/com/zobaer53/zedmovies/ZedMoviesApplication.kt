package com.zobaer53.zedmovies

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class zedMoviesApplication : Application() {
    override fun onCreate() {
        // Installed first so even a crash while Hilt starts up is recorded.
        CrashReporter.install(this)
        super.onCreate()
    }
}
