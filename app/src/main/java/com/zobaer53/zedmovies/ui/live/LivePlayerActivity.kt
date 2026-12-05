package com.zobaer53.zedmovies.ui.live

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.View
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
import androidx.media3.common.MimeTypes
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
            // Siaran langsung: gak ada mundur/maju 10 detik dan gak ada durasi.
            setShowRewindButton(false)
            setShowFastForwardButton(false)
            setControllerVisibilityListener(
                PlayerView.ControllerVisibilityListener { hideTimeViews() }
            )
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
        val liveBadge = TextView(this).apply {
            text = "\u25CF LIVE   ${intent.getStringExtra(ExtraName).orEmpty()}"
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(28, 12, 28, 12)
            background = GradientDrawable().apply {
                cornerRadius = 60f
                setColor(Color.parseColor("#CC1A1A"))
            }
        }
        setContentView(
            FrameLayout(this).apply {
                setBackgroundColor(Color.BLACK)
                addView(playerView, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                addView(liveBadge, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    setMargins(48, 40, 0, 0)
                })
                addView(errorView, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                ))
            }
        )
    }

    override fun onStart() {
        super.onStart()
        if (player == null) startPlayer()
        player?.let {
            // Balik dari background: loncat ke siaran yang lagi tayang, bukan lanjut dari yang ketinggalan.
            if (it.isCurrentMediaItemLive) it.seekToDefaultPosition()
            it.playWhenReady = true
        }
        hideTimeViews()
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
        intent.getStringExtra(ExtraOrigin)?.let { headers["Origin"] = it }
        intent.getStringExtra(ExtraCookie)?.let { headers["Cookie"] = it }
        val dataSource = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
            .setDefaultRequestProperties(headers)
            .also { factory -> intent.getStringExtra(ExtraUserAgent)?.let { factory.setUserAgent(it) } }

        val exo = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .build()
        exo.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    // Ketinggalan dari siaran: loncat ke yang lagi tayang dan muat ulang.
                    exo.seekToDefaultPosition()
                    exo.prepare()
                } else {
                    showError()
                }
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) errorView.visibility = android.view.View.GONE
            }
        })
        // Kualitas: selalu coba yang tertinggi yang didukung HP (HD kalau streamnya ada).
        exo.trackSelectionParameters = exo.trackSelectionParameters.buildUpon()
            .setForceHighestSupportedBitrate(true)
            .build()
        playerView.player = exo
        // Alamat tanpa ekstensi hampir selalu HLS; tandain biar ExoPlayer gak bingung.
        val lastSegment = url.substringBefore('?').substringAfterLast('/')
        val item = MediaItem.Builder().setUri(url)
            .apply { if (!lastSegment.contains('.')) setMimeType(MimeTypes.APPLICATION_M3U8) }
            .build()
        exo.setMediaItem(item)
        exo.prepare()
        player = exo
    }

    /** Sembunyiin garis durasi dan angka waktu, karena siaran langsung gak punya awal dan akhir. */
    private fun hideTimeViews() {
        for (name in listOf("exo_progress", "exo_position", "exo_duration", "exo_time")) {
            val id = resources.getIdentifier(name, "id", packageName)
            if (id != 0) playerView.findViewById<View>(id)?.visibility = View.GONE
        }
    }

    private fun showError() {
        errorView.visibility = android.view.View.VISIBLE
    }

    companion object {
        const val ExtraName = "live_name"
        const val ExtraUrl = "live_url"
        const val ExtraReferrer = "live_referrer"
        const val ExtraUserAgent = "live_user_agent"
        const val ExtraOrigin = "live_origin"
        const val ExtraCookie = "live_cookie"
    }
}

/** Buka pemutar channel TV fullscreen. */
fun launchLivePlayer(context: Context, channel: LiveChannel) {
    if (channel.isWeb) {
        context.startActivity(
            Intent(context, LiveWebActivity::class.java).apply {
                putExtra(LivePlayerActivity.ExtraName, channel.name)
                putExtra(LivePlayerActivity.ExtraUrl, channel.url)
            }
        )
        return
    }
    context.startActivity(
        Intent(context, LivePlayerActivity::class.java).apply {
            putExtra(LivePlayerActivity.ExtraName, channel.name)
            putExtra(LivePlayerActivity.ExtraUrl, channel.url)
            putExtra(LivePlayerActivity.ExtraReferrer, channel.referrer)
            putExtra(LivePlayerActivity.ExtraUserAgent, channel.userAgent)
        }
    )
}
