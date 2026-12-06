package com.zobaer53.zedmovies.ui.live

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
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
import com.zobaer53.zedmovies.RulvixConfig
import java.util.concurrent.TimeUnit
import okhttp3.OkHttpClient
import okhttp3.Request

/**
 * Pemutar channel TV: fullscreen landscape, HLS native lewat Media3.
 *
 * Start cepat: semua stream langsung milik channel dicek BARENGAN (cuma minta awal playlistnya,
 * maksimal [RulvixConfig.NATIVE_PROBE_TIMEOUT_SECONDS] detik), terus yang hidup dengan urutan
 * paling depan yang diputar. Kalau gak ada yang hidup atau yang diputar mogok, lanjut ke sumber
 * berikutnya (halaman web) tanpa ngulang yang udah ketahuan mati. Sumber yang berhasil diingat
 * ([LiveHistory]) biar buka berikutnya langsung ke situ.
 */
@androidx.annotation.OptIn(UnstableApi::class)
class LivePlayerActivity : ComponentActivity() {
    private var player: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var errorView: TextView
    private lateinit var loadingView: View
    private val handler = Handler(Looper.getMainLooper())

    private var channelName = ""
    private lateinit var liveBadge: TextView
    private var sources: List<LiveSource> = emptyList()
    private var sourceIndex = 0
    private var begun = false
    private var hasPlayed = false
    private var retries = 0

    /** Nomor cek terbaru; hasil cek yang lebih lama diabaikan. */
    private var probeId = 0

    /** Sumber yang udah ketahuan mati di sesi ini, jangan dicoba lagi. */
    private val dead = HashSet<Int>()

    /** Mau lanjut ke sumber ini, tapi app lagi di background (Android ngelarang buka layar dari sana). */
    private var pendingPlayFrom: Int? = null

    private var rememberUrl: String? = null

    /**
     * Layar lagi tampil. Sengaja BUKAN `lifecycle.currentState`: di dalam onStart() statusnya belum
     * STARTED, jadi pengecekan lewat itu bikin pemutar nunda terus dan gak pernah mulai.
     */
    private var foreground = false

    private val probeClient by lazy {
        OkHttpClient.Builder()
            .callTimeout(RulvixConfig.NATIVE_PROBE_TIMEOUT_SECONDS, TimeUnit.SECONDS)
            .followRedirects(true)
            .followSslRedirects(true)
            .build()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        channelName = intent.getStringExtra(ExtraName).orEmpty()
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
            visibility = View.GONE
        }
        liveBadge = TextView(this).apply {
            text = "● LIVE   $channelName"
            setTextColor(Color.WHITE)
            textSize = 13f
            setPadding(28, 12, 28, 12)
            background = GradientDrawable().apply {
                cornerRadius = 60f
                setColor(Color.parseColor("#CC1A1A"))
            }
        }
        // Layar tunggu: hitam + spinner, sama persis dengan yang dipakai halaman web channel.
        loadingView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            addView(ProgressBar(this@LivePlayerActivity).apply { isIndeterminate = true }, LinearLayout.LayoutParams(96, 96))
            addView(TextView(this@LivePlayerActivity).apply {
                text = "Nyambungin siaran..."
                setTextColor(Color.WHITE)
                textSize = 13f
                gravity = Gravity.CENTER
                setPadding(48, 24, 48, 0)
            })
        }
        // Tombol keluar di pojok kanan atas, selalu kelihatan (keluar beneran, bukan mini player).
        val close = TextView(this).apply {
            text = "✕"
            setTextColor(Color.WHITE)
            textSize = 18f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#99000000"))
            }
            setOnClickListener { finish() }
        }
        // Skip: sumber ini item / salah channel? Tandai jelek (gak dipakai lagi) dan pindah ke sumber lain.
        val skip = TextView(this).apply {
            text = "\u23ED"
            setTextColor(Color.WHITE)
            textSize = 18f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#99000000"))
            }
            setOnClickListener { confirmSkip() }
        }
        setContentView(
            FrameLayout(this).apply {
                setBackgroundColor(Color.BLACK)
                addView(playerView, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                addView(loadingView, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                addView(errorView, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                ))
                addView(liveBadge, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    setMargins(48, 40, 0, 0)
                })
                addView(close, FrameLayout.LayoutParams(112, 112, Gravity.TOP or Gravity.END).apply {
                    setMargins(0, 40, 40, 0)
                })
                addView(skip, FrameLayout.LayoutParams(112, 112, Gravity.TOP or Gravity.END).apply {
                    setMargins(0, 40, 176, 0)
                })
            }
        )
    }

    override fun onStart() {
        super.onStart()
        foreground = true
        if (!begun) {
            begun = true
            begin()
        } else {
            player?.let {
                // Balik dari background: loncat ke siaran yang lagi tayang, bukan lanjut dari yang ketinggalan.
                if (it.isCurrentMediaItemLive) it.seekToDefaultPosition()
                it.playWhenReady = true
            }
            armStartTimeout()
        }
        pendingPlayFrom?.let {
            pendingPlayFrom = null
            playFrom(it)
        }
        hideTimeViews()
    }

    override fun onStop() {
        super.onStop()
        foreground = false
        handler.removeCallbacks(startTimeout)
        player?.playWhenReady = false
    }

    override fun onDestroy() {
        probeId++
        handler.removeCallbacksAndMessages(null)
        playerView.player = null
        player?.release()
        player = null
        super.onDestroy()
    }

    // ───────────────────────── alur pemilihan sumber ─────────────────────────

    private fun begin() {
        when {
            // Stream hasil tangkapan halaman web: masih segar, langsung putar.
            intent.getBooleanExtra(ExtraSniffed, false) || sources.isEmpty() -> {
                val url = intent.getStringExtra(ExtraUrl)
                if (url.isNullOrBlank()) {
                    showError()
                    return
                }
                rememberUrl = intent.getStringExtra(ExtraRemember)
                val referrer = intent.getStringExtra(ExtraReferrer)
                startExo(
                    url = url,
                    referrer = referrer,
                    origin = intent.getStringExtra(ExtraOrigin) ?: referrer?.let(::originOf),
                    userAgent = intent.getStringExtra(ExtraUserAgent),
                    cookie = intent.getStringExtra(ExtraCookie)
                )
            }
            else -> playFrom(sourceIndex)
        }
    }

    /** Mulai dari sumber ke-[index]: stream langsung dicek barengan, halaman web dibuka di layar web. */
    private fun playFrom(index: Int) {
        if (isFinishing) return
        if (!foreground) {
            pendingPlayFrom = index
            return
        }
        if (index >= sources.size) {
            showError()
            return
        }
        if (sources[index].isWeb) {
            if (startLiveSource(this, channelName, sources, index)) finish() else showError()
            return
        }
        // Barisan stream langsung dari index sampai ketemu halaman web, tanpa yang udah mati.
        val candidates = (index until sources.size)
            .takeWhile { !sources[it].isWeb }
            .filter { it !in dead }
        if (candidates.isEmpty()) {
            playFrom((index until sources.size).firstOrNull { sources[it].isWeb } ?: sources.size)
            return
        }
        probe(candidates)
    }

    private fun probe(candidates: List<Int>) {
        val id = ++probeId
        loadingView.visibility = View.VISIBLE
        val results = arrayOfNulls<Boolean>(candidates.size)
        candidates.forEachIndexed { k, idx ->
            Thread {
                val ok = probeSource(sources[idx])
                handler.post { onProbeResult(id, candidates, results, k, ok) }
            }.start()
        }
    }

    private fun onProbeResult(id: Int, candidates: List<Int>, results: Array<Boolean?>, k: Int, ok: Boolean) {
        if (id != probeId || isFinishing) return
        results[k] = ok
        if (!ok) dead.add(candidates[k])
        // Pilih yang hidup dengan urutan paling depan; tunggu dulu kalau yang lebih depan belum jawab.
        for (i in candidates.indices) {
            when (results[i]) {
                null -> return
                true -> {
                    probeId++
                    startSource(candidates[i])
                    return
                }
                false -> Unit
            }
        }
        // Semua stream langsung mati: lanjut ke halaman web kalau ada.
        val next = (candidates.last() + 1 until sources.size).firstOrNull()
        probeId++
        if (next != null) playFrom(next) else showError()
    }

    /** Cek ringan: server jawab 200 dan isinya beneran playlist HLS (#EXTM3U), bukan halaman error/login. */
    private fun probeSource(source: LiveSource): Boolean = try {
        if (urlBelongsToOther(channelName, source.url)) {
            false
        } else {
            val builder = Request.Builder().url(source.url)
                .header("User-Agent", source.userAgent ?: BrowserUserAgent)
            source.referrer?.let {
                builder.header("Referer", it)
                originOf(it)?.let { origin -> builder.header("Origin", origin) }
            }
            probeClient.newCall(builder.build()).execute().use { response ->
                if (!response.isSuccessful) {
                    false
                } else {
                    val buffer = ByteArray(512)
                    val read = response.body.byteStream().read(buffer)
                    read > 0 && String(buffer, 0, read).contains("#EXTM3U")
                }
            }
        }
    } catch (e: Exception) {
        false
    }

    private fun startSource(index: Int) {
        sourceIndex = index
        updateBadge()
        val source = sources[index]
        rememberUrl = source.url
        hasPlayed = false
        retries = 0
        releasePlayer()
        startExo(
            url = source.url,
            referrer = source.referrer,
            origin = source.referrer?.let(::originOf),
            userAgent = source.userAgent,
            cookie = null
        )
    }

    /** Minta keyakinan dulu biar gak kepencet: skip itu permanen buat sumber ini. */
    private fun confirmSkip() {
        if (isFinishing) return
        android.app.AlertDialog.Builder(this)
            .setTitle("Skip sumber ini?")
            .setMessage(
                "Pakai ini kalau videonya item atau malah muter channel lain.\n\n" +
                    "Sumber ini bakal ditandai jelek dan GAK AKAN ditampilin lagi buat $channelName. " +
                    "Lanjut pindah ke sumber lain?"
            )
            .setPositiveButton("Ya, skip") { _, _ -> skipCurrent() }
            .setNegativeButton("Batal", null)
            .show()
    }

    /** Tombol skip: tandai sumber ini jelek selamanya (buat channel ini) dan pindah ke sumber lain. */
    private fun skipCurrent() {
        if (isFinishing) return
        if (sourceIndex + 1 >= sources.size) {
            Toast.makeText(this, "Gak ada sumber lain buat channel ini.", Toast.LENGTH_SHORT).show()
            return
        }
        val bad = rememberUrl ?: sources.getOrNull(sourceIndex)?.url
        bad?.let { LiveHistory.markBad(this, channelName, it) }
        handler.removeCallbacks(startTimeout)
        probeId++
        dead.add(sourceIndex)
        releasePlayer()
        hasPlayed = false
        loadingView.visibility = View.VISIBLE
        playFrom(sourceIndex + 1)
    }

    /** Badge LIVE nunjukin sumber ke berapa yang lagi dipakai, biar jelas pas ngelaporin yang item. */
    private fun updateBadge() {
        if (sources.size > 1) {
            liveBadge.text = "\u25CF LIVE   $channelName  \u00B7  sumber ${sourceIndex + 1}/${sources.size}"
        }
    }

    /** Sumber yang lagi diputar gagal: tandai mati dan lanjut ke sumber berikutnya. */
    private fun onSourceFailed() {
        if (isFinishing) return
        handler.removeCallbacks(startTimeout)
        dead.add(sourceIndex)
        releasePlayer()
        if (sourceIndex + 1 < sources.size) {
            Toast.makeText(this, "Sumber ini lagi mati, nyoba sumber lain...", Toast.LENGTH_SHORT).show()
            playFrom(sourceIndex + 1)
        } else {
            showError()
        }
    }

    // ───────────────────────── pemutar ─────────────────────────

    private fun startExo(url: String, referrer: String?, origin: String?, userAgent: String?, cookie: String?) {
        val headers = HashMap<String, String>()
        referrer?.let { headers["Referer"] = it }
        // Banyak CDN ngecek Origin juga; kalau gak dikasih, diturunin dari Referer.
        origin?.let { headers["Origin"] = it }
        cookie?.let { headers["Cookie"] = it }
        val dataSource = DefaultHttpDataSource.Factory()
            .setConnectTimeoutMs(8_000)
            .setReadTimeoutMs(10_000)
            // Redirect http ke https (dan sebaliknya) sering dipakai CDN channel TV.
            .setAllowCrossProtocolRedirects(true)
            // Sebagian server nolak user-agent bawaan ExoPlayer, jadi pakai user-agent browser.
            .setUserAgent(userAgent ?: BrowserUserAgent)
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
                    onSourceFailed()
                }
            }

            /**
             * Sumber dianggap berhasil kalau GAMBAR pertama beneran tampil. Stream yang "hidup" tapi
             * cuma suara atau layar item gak pernah sampai sini, jadi kena timeout dan otomatis dilewat.
             */
            override fun onRenderedFirstFrame() {
                if (!hasPlayed) rememberUrl?.let { LiveHistory.remember(this@LivePlayerActivity, channelName, it) }
                hasPlayed = true
                retries = 0
                handler.removeCallbacks(startTimeout)
                loadingView.visibility = View.GONE
                errorView.visibility = View.GONE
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
        exo.playWhenReady = true
        player = exo
        armStartTimeout()
    }

    private fun releasePlayer() {
        playerView.player = null
        player?.release()
        player = null
    }

    private val startTimeout = Runnable { if (!hasPlayed) onSourceFailed() }

    /** Stream yang lolos cek tapi gak mulai main dalam beberapa detik dianggap mati. */
    private fun armStartTimeout() {
        handler.removeCallbacks(startTimeout)
        if (!hasPlayed && player != null) {
            handler.postDelayed(startTimeout, TimeUnit.SECONDS.toMillis(RulvixConfig.NATIVE_START_TIMEOUT_SECONDS))
        }
    }

    private fun originOf(url: String): String? =
        Regex("""^(https?://[^/?#]+)""").find(url)?.groupValues?.get(1)

    /** Sembunyiin garis durasi dan angka waktu, karena siaran langsung gak punya awal dan akhir. */
    private fun hideTimeViews() {
        for (name in listOf("exo_progress", "exo_position", "exo_duration", "exo_time")) {
            val id = resources.getIdentifier(name, "id", packageName)
            if (id != 0) playerView.findViewById<View>(id)?.visibility = View.GONE
        }
    }

    private fun showError() {
        loadingView.visibility = View.GONE
        errorView.visibility = View.VISIBLE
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

        /** Stream ini hasil tangkapan halaman web (segar): langsung putar tanpa dicek dulu. */
        const val ExtraSniffed = "live_sniffed"

        /** Alamat yang diingat kalau stream ini berhasil main (halaman webnya, bukan alamat stream yang sering ganti). */
        const val ExtraRemember = "live_remember"

        const val BrowserUserAgent =
            "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) " +
                "Chrome/124.0.0.0 Mobile Safari/537.36"
    }
}

/** Buka pemutar channel TV fullscreen, mulai dari sumber yang terakhir berhasil (kalau ada). */
fun launchLivePlayer(context: Context, channel: LiveChannel) {
    startLiveSource(context, channel.name, LiveHistory.prioritize(context, channel), 0)
}

/**
 * Buka sumber ke-[index] dari rantai [sources]: pemutar native buat stream langsung, atau
 * [LiveWebActivity] buat halaman situs web. Balikin false kalau index udah di luar daftar.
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
