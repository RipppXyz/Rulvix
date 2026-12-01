package com.zobaer53.zedmovies.ui.webview

import android.os.Build
import android.os.Bundle
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Modifier
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import android.app.PictureInPictureParams
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.util.Rational
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.material3.Icon
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import com.zobaer53.zedmovies.R
import java.lang.ref.WeakReference
import dagger.hilt.android.AndroidEntryPoint
import io.github.edsuns.adfilter.AdFilter


@AndroidEntryPoint
class WebViewActivity : ComponentActivity()  {
    private val viewModel: PlaybackViewModel by viewModels()
    private val controller = PlayerController()

    // True while the player is the small floating window (Android picture-in-picture).
    private var isMiniPlayer by mutableStateOf(false)

    // False on the site's non-video pages (the show page): there Back just goes back.
    private var isVideoPage by mutableStateOf(true)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Starting another title replaces a player that is still floating, so two never play at once.
        current?.get()?.takeIf { it !== this }?.finishAndRemoveTask()
        current = WeakReference(this)
        val tmdbId = intent.getIntExtra("tmdbId", 0)
        if (tmdbId <= 0) {
            finish()
            return
        }

        // Draw edge to edge (including the camera cutout) with system bars hidden.
        WindowCompat.setDecorFitsSystemWindows(window, false)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            window.attributes.layoutInDisplayCutoutMode =
                WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        }
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }
        val filter = AdFilter.create(this)
        val type = intent.getStringExtra("type") ?: ""
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsMiniPlayer()) {
            // Android 12+: pressing Home or swiping up also shrinks the video instead of pausing it.
            setPictureInPictureParams(miniPlayerParams().setAutoEnterEnabled(false).build())
        }
        setContent {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
              Box {
                // A TV show the user has watched opens at its last watched episode.
                val streamUrl by produceState<String?>(initialValue = null) {
                    value = buildStreamUrl(tmdbId, type)
                }
                streamUrl?.let { url ->
                    VideoWebView(
                        url = url,
                        tmdbId = tmdbId,
                        lifecycleOwner = this@WebViewActivity,
                        controller = controller,
                        onEpisodeOpened = viewModel::onEpisodeOpened,
                        onWatchProgress = viewModel::onSiteWatchProgress,
                        onPageChanged = ::onPageChanged
                    )
                }
                PlayerControls(
                    controller = controller,
                    lifecycleOwner = this@WebViewActivity,
                    hidden = isMiniPlayer,
                    onBack = ::minimizeOrClose,
                    onPlayingChanged = ::keepScreenOn
                )
              }
            }
        }
    }

    private fun onPageChanged(video: Boolean) {
        isVideoPage = video
        // Home / swipe-up only shrinks to the floating window while a video page is showing.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsMiniPlayer()) {
            setPictureInPictureParams(miniPlayerParams().setAutoEnterEnabled(video).build())
        }
    }

    /** The screen stays on while the video plays and may time out normally while it is paused. */
    private fun keepScreenOn(playing: Boolean) {
        if (playing) {
            window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        } else {
            window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        }
    }

    /** Back arrow: shrink the video into the floating window and show the app behind it. */
    private fun minimizeOrClose() {
        if (!isVideoPage) {
            // Not a video: behave exactly like the system Back (step back / leave the player).
            onBackPressedDispatcher.onBackPressed()
            return
        }
        if (!enterMiniPlayer()) finish()
    }

    private fun supportsMiniPlayer() =
        packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    private fun miniPlayerParams() = PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9))

    private fun enterMiniPlayer(): Boolean {
        if (!supportsMiniPlayer()) return false
        return try {
            enterPictureInPictureMode(miniPlayerParams().build())
        } catch (e: IllegalStateException) {
            false
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        // Before Android 12 there is no auto-enter, so shrink by hand when the user leaves.
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && isVideoPage) enterMiniPlayer()
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isMiniPlayer = isInPictureInPictureMode
    }

    override fun onStop() {
        super.onStop()
        // Closing the floating window stops this activity without finishing it: end playback too.
        if (isInPictureInPictureMode && lifecycle.currentState == Lifecycle.State.CREATED) {
            finishAndRemoveTask()
        }
    }

    override fun onDestroy() {
        if (current?.get() === this) current = null
        super.onDestroy()
    }

    private companion object {
        var current: WeakReference<WebViewActivity>? = null
    }
}

