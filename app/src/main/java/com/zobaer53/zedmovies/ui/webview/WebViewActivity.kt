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
import coil3.SingletonImageLoader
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
import com.zobaer53.zedmovies.data.recent.RecentWatchStore
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
import io.github.edsuns.adfilter.AdFilter


@AndroidEntryPoint
class WebViewActivity : ComponentActivity()  {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.zobaer53.zedmovies.ui.AppLanguage.wrap(newBase))
    }

    @Inject lateinit var recentWatchStore: RecentWatchStore

    private val viewModel: PlaybackViewModel by viewModels()
    private val controller = PlayerController()

    // True while the player is the small floating window (Android picture-in-picture).
    private var isMiniPlayer by mutableStateOf(false)

    // True while a video is on screen (a movie, or a TV episode). False on a TV show's series
    // page: there is no video to shrink, so the arrow goes back and Home does not shrink it.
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
        val isTv = type.trim().lowercase() == "tv"
        // Dari daftar episode di halaman detail: langsung ke episode itu, bukan halaman series.
        val epSeason = intent.getIntExtra("season", 0)
        val epNumber = intent.getIntExtra("episode", 0)
        val directEpisode = isTv && epSeason > 0 && epNumber > 0
        isVideoPage = !isTv || directEpisode
        // Masuk daftar "Lanjut nonton" di home.
        recentWatchStore.record(tmdbId, isTv)
        // Lega-in memori buat player: gambar poster di layar belakang dibuang dari RAM
        // (dimuat ulang dari cache disk pas balik).
        SingletonImageLoader.get(this).memoryCache?.clear()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && supportsMiniPlayer()) {
            // Android 12+: pressing Home or swiping up also shrinks the video instead of pausing it.
            setPictureInPictureParams(miniPlayerParams().setAutoEnterEnabled(!isTv || directEpisode).build())
        }
        setContent {
            Surface(
                modifier = Modifier.fillMaxSize(),
                color = MaterialTheme.colorScheme.background
            ) {
              Box {
                // A TV show always opens on its series page (episode list), on the season the
                // user watched last, so another episode can be picked. Movies open the player.
                val streamUrl by produceState<String?>(initialValue = null) {
                    value = if (directEpisode) {
                        buildStreamEpisodeUrl(StreamEpisode(tmdbId, epSeason, epNumber))
                    } else if (isTv) {
                        val resume = viewModel.getLastWatchedEpisode(tmdbId)
                        buildStreamShowUrl(tmdbId, resume?.season)
                    } else {
                        buildStreamUrl(tmdbId, type, null)
                    }
                }
                streamUrl?.let { url ->
                    VideoWebView(
                        url = url,
                        tmdbId = tmdbId,
                        lifecycleOwner = this@WebViewActivity,
                        controller = controller,
                        onEpisodeOpened = viewModel::onEpisodeOpened,
                        onWatchProgress = viewModel::onSiteWatchProgress,
                        onPageChange = ::onPageChanged
                    )
                }
                PlayerControls(
                    controller = controller,
                    lifecycleOwner = this@WebViewActivity,
                    hidden = isMiniPlayer,
                    // On a video the arrow shrinks it; on the series page it just goes back.
                    onBack = { if (isVideoPage) minimizeOrClose() else finish() },
                    onPlayingChanged = ::keepScreenOn
                )
              }
            }
        }
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        if (level >= android.content.ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW) SingletonImageLoader.get(this).memoryCache?.clear()
    }

    /** Called whenever the player's page changes: only a video page may shrink into the mini player. */
    private fun onPageChanged(url: String) {
        val video = isStreamWatchUrl(url)
        isVideoPage = video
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
        com.zobaer53.zedmovies.notification.MiniPlayerNotif.update(this, isInPictureInPictureMode, intent.getStringExtra("movieName").orEmpty())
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
        com.zobaer53.zedmovies.notification.MiniPlayerNotif.update(this, false, "")
        if (current?.get() === this) current = null
        super.onDestroy()
    }

    private companion object {
        var current: WeakReference<WebViewActivity>? = null
    }
}

