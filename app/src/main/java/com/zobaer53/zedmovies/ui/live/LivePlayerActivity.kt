package com.zobaer53.zedmovies.ui.live

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DefaultHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.zobaer53.zedmovies.R

/**
 * Pemutar channel TV: fullscreen, HLS native lewat Media3. Pemutar dilepas pas layar
 * ditutup, dan dijeda pas app ke background.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class LivePlayerActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var errorView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        playerView = PlayerView(this).apply {
            setBackgroundColor(Color.BLACK)
            setShowNextButton(false)
            setShowPreviousButton(false)
            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
            controllerShowTimeoutMs = 3500
        }
        errorView = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 15f
            gravity = Gravity.CENTER
            setPadding(64, 0, 64, 0)
            text = getString(R.string.live_play_error)
            visibility = android.view.View.GONE
        }
        setContentView(
            FrameLayout(this).apply {
                setBackgroundColor(Color.BLACK)
                addView(playerView, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                addView(errorView, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                ))
            }
        )
    }

    override fun onStart() {
        super.onStart()
        if (player == null) startPlayer()
        player?.playWhenReady = true
    }

    override fun onStop() {
        super.onStop()
        player?.playWhenReady = false
    }

    override fun onDestroy() {
        playerView.player = null
        player?.release()
        player = null
        super.onDestroy()
    }

    private fun startPlayer() {
        val url = intent.getStringExtra(ExtraUrl)
        if (url.isNullOrBlank()) {
            showError()
            return
        }
        val headers = HashMap<String, String>()
        intent.getStringExtra(ExtraReferrer)?.let { headers["Referer"] = it }
        val dataSource = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
            .setDefaultRequestProperties(headers)
            .also { factory -> intent.getStringExtra(ExtraUserAgent)?.let { factory.setUserAgent(it) } }

        val exo = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .build()
        exo.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) = showError()
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) errorView.visibility = android.view.View.GONE
            }
        })
        playerView.player = exo
        exo.setMediaItem(MediaItem.fromUri(url))
        exo.prepare()
        player = exo
    }

    private fun showError() {
        errorView.visibility = android.view.View.VISIBLE
    }

    companion object {
        const val ExtraName = "live_name"
        const val ExtraUrl = "live_url"
        const val ExtraReferrer = "live_referrer"
        const val ExtraUserAgent = "live_user_agent"
    }
}

/** Buka pemutar channel TV fullscreen. */
fun launchLivePlayer(context: Context, channel: LiveChannel) {
    context.startActivity(
        Intent(context, LivePlayerActivity::class.java).apply {
            putExtra(LivePlayerActivity.ExtraName, channel.name)
            putExtra(LivePlayerActivity.ExtraUrl, channel.url)
            putExtra(LivePlayerActivity.ExtraReferrer, channel.referrer)
            putExtra(LivePlayerActivity.ExtraUserAgent, channel.userAgent)
        }
    )
}
