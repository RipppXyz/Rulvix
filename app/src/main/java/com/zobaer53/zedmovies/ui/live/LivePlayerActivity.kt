package com.zobaer53.zedmovies.ui.live

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.widget.Toast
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
import java.util.concurrent.TimeUnit
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.RulvixConfig

/**
 * Pemutar channel TV: fullscreen, HLS native lewat Media3. Pemutar dilepas pas layar
 * ditutup, dan dijeda pas app ke background.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class LivePlayerActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var errorView: TextView
    private val handler = Handler(Looper.getMainLooper())

    // Rantai sumber channel ini dan posisi sumber yang lagi diputar. Kalau gagal, lanjut ke berikutnya.
    private var sources: List<LiveSource> = emptyList()
    private var sourceIndex = 0
    private var hasPlayed = false
    private var retries = 0
    private var switching = false
    /** Sumber gagal pas app lagi di background (Android ngelarang buka layar dari sana): dilanjut pas balik. */
    private var pendingNext = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        sources = sourcesFromJson(intent.getStringExtra(ExtraSources))
        sourceIndex = intent.getIntExtra(ExtraIndex, 0)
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
        if (player == null) startPlayer() else armStartTimeout()
        if (pendingNext) {
            pendingNext = false
            tryNextSource()
        }
        player?.let {
            // Balik dari background: loncat ke siaran yang lagi tayang, bukan lanjut dari yang ketinggalan.
            if (it.isCurrentMediaItemLive) it.seekToDefaultPosition()
            it.playWhenReady = true
        }
        hideTimeViews()
    }

    override fun onStop() {
        super.onStop()
        handler.removeCallbacks(startTimeout)
        player?.playWhenReady = false
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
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
        val referrer = intent.getStringExtra(ExtraReferrer)
        referrer?.let { headers["Referer"] = it }
        // Banyak CDN ngecek Origin juga; kalau gak dikasih, turunin dari Referer.
        val origin = intent.getStringExtra(ExtraOrigin) ?: referrer?.let(::originOf)
        origin?.let { headers["Origin"] = it }
        intent.getStringExtra(ExtraCookie)?.let { headers["Cookie"] = it }
        val dataSource = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(10_000)
            .setReadTimeoutMs(15_000)
            // Redirect http ke https (dan sebaliknya) sering dipakai CDN channel TV.
            .setAllowCrossProtocolRedirects(true)
            // Sebagian server nolak user-agent bawaan ExoPlayer, jadi pakai user-agent browser.
            .setUserAgent(intent.getStringExtra(ExtraUserAgent) ?: BrowserUserAgent)
            .setDefaultRequestProperties(headers)

        val exo = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSource))
            .build()
        exo.addListener(object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                if (error.errorCode == PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) {
                    // Ketinggalan dari siaran: loncat ke yang lagi tayang dan muat ulang.
                    exo.seekToDefaultPosition()
                    exo.prepare()
                } else if (hasPlayed && retries < 2) {
                    // Sempat jalan lalu putus (sinyal): coba sambung lagi dulu sebelum pindah sumber.
                    retries++
                    exo.prepare()
                } else {
                    tryNextSource()
                }
            }
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_READY) {
                    hasPlayed = true
                    retries = 0
                    handler.removeCallbacks(startTimeout)
                    errorView.visibility = android.view.View.GONE
                }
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
        armStartTimeout()
    }

    /** Stream yang gak mulai main dalam beberapa detik dianggap mati. */
    private fun armStartTimeout() {
        handler.removeCallbacks(startTimeout)
        if (!hasPlayed) {
            handler.postDelayed(startTimeout, TimeUnit.SECONDS.toMillis(RulvixConfig.NATIVE_START_TIMEOUT_SECONDS))
        }
    }

    private val startTimeout = Runnable { if (!hasPlayed) tryNextSource() }

    /** Sumber ini gagal: buka sumber berikutnya di rantai, atau tampilin error kalau udah habis. */
    private fun tryNextSource() {
        if (switching || isFinishing) return
        handler.removeCallbacks(startTimeout)
        if (!lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) {
            pendingNext = true
            return
        }
        val next = sourceIndex + 1
        if (next < sources.size) {
            switching = true
            Toast.makeText(this, "Sumber ini lagi mati, nyoba sumber lain...", Toast.LENGTH_SHORT).show()
            if (startLiveSource(this, intent.getStringExtra(ExtraName).orEmpty(), sources, next)) {
                finish()
                return
            }
            switching = false
        }
        showError()
    }

    private fun originOf(url: String): String? {
        val match = Regex("""^(https?://[^/?#]+)""").find(url) ?: return null
        return match.groupValues[1]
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
        /** Rantai semua sumber channel (JSON) dan posisi sumber yang lagi dipakai. */
        const val ExtraSources = "live_sources"
        const val ExtraIndex = "live_index"

        const val BrowserUserAgent =
            "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/124.0.0.0 Mobile Safari/537.36"
    }
}

/** Buka pemutar channel TV fullscreen, mulai dari sumber pertama. */
fun launchLivePlayer(context: Context, channel: LiveChannel) {
    startLiveSource(context, channel.name, channel.sources, 0)
}

/**
 * Buka sumber ke-[index] dari rantai [sources]: pemutar native buat stream langsung, atau
 * [LiveWebActivity] buat halaman situs web. Kalau sumber itu gagal, layarnya sendiri manggil
 * fungsi ini lagi dengan index berikutnya. Balikin false kalau index udah di luar daftar.
 */
fun startLiveSource(context: Context, name: String, sources: List<LiveSource>, index: Int): Boolean {
    val source = sources.getOrNull(index) ?: return false
    val intent = Intent(
        context,
        if (source.isWeb) LiveWebActivity::class.java else LivePlayerActivity::class.java
    ).apply {
        putExtra(LivePlayerActivity.ExtraName, name)
        putExtra(LivePlayerActivity.ExtraUrl, source.url)
        putExtra(LivePlayerActivity.ExtraReferrer, source.referrer)
        putExtra(LivePlayerActivity.ExtraUserAgent, source.userAgent)
        putExtra(LivePlayerActivity.ExtraSources, sources.toJsonString())
        putExtra(LivePlayerActivity.ExtraIndex, index)
    }
    context.startActivity(intent)
    return true
}
