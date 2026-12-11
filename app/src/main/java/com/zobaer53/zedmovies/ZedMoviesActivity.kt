
package com.zobaer53.zedmovies

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import android.graphics.Color
import android.os.Build
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import com.zobaer53.zedmovies.ui.Onboarding
import com.zobaer53.zedmovies.ui.OnboardingScreen
import com.zobaer53.zedmovies.ui.RulvixIntro
import com.zobaer53.zedmovies.ui.designsystem.theme.ThemeSettings
import com.zobaer53.zedmovies.ui.zedMoviesApp
import com.zobaer53.zedmovies.update.LocalUpdateViewModel
import com.zobaer53.zedmovies.update.UpdateDialog
import com.zobaer53.zedmovies.update.UpdateViewModel
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class zedMoviesActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.zobaer53.zedmovies.ui.AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (android.os.Build.VERSION.SDK_INT >= 33 && savedInstanceState == null &&
            checkSelfPermission(android.Manifest.permission.POST_NOTIFICATIONS) != android.content.pm.PackageManager.PERMISSION_GRANTED
        ) requestPermissions(arrayOf(android.Manifest.permission.POST_NOTIFICATIONS), 7)

        // No scrim behind 3-button navigation (API < 35): the app's background shows through,
        // as before edge-to-edge. Icon colors are set by SystemBarsAppearance.
        enableEdgeToEdge(
            navigationBarStyle = SystemBarStyle.auto(Color.TRANSPARENT, Color.TRANSPARENT)
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            window.isNavigationBarContrastEnforced = false
        }

        ThemeSettings.init(applicationContext)
        setContent {
            var showOnboarding by rememberSaveable { mutableStateOf(!Onboarding.isDone(applicationContext)) }
            // Saved so rotation or process-restore of the same launch doesn't replay the intro.
            var showIntro by rememberSaveable { mutableStateOf(true) }
            // A crash from the last run is shown once so its stack trace can be copied.
            var crashLog by remember { mutableStateOf(CrashReporter.read(applicationContext)) }
            val updateViewModel: UpdateViewModel = hiltViewModel()
            CompositionLocalProvider(LocalUpdateViewModel provides updateViewModel) {
            Box {
                zedMoviesApp()
                if (showIntro) RulvixIntro(onFinished = { showIntro = false })
                if (!showIntro && showOnboarding) {
                    OnboardingScreen(onDone = {
                        Onboarding.markDone(applicationContext)
                        showOnboarding = false
                    })
                }
                if (!showIntro && !showOnboarding && crashLog == null) UpdateDialog(updateViewModel)
                crashLog?.let { log ->
                    CrashDialog(log = log, onDismiss = {
                        CrashReporter.clear(applicationContext)
                        crashLog = null
                    })
                }
            }
            }
        }
    }
}
