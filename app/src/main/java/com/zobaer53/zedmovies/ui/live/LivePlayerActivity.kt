package com.zobaer53.zedmovies.ui.live

import android.content.Context
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.os.Build
import android.util.Rational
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
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.zobaer53.zedmovies.ui.AppLanguage.wrap(newBase))
    }

    private var player: ExoPlayer? = null
    private lateinit var playerView: PlayerView
    private lateinit var errorView: TextView
    private lateinit var loadingView: View
    private lateinit var loadingText: TextView

    /** Keterangan di layar tunggu: lagi ngecek / lagi muter sumber berapa. */
    private var loadingNote = ""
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

    /** Resolusi tertinggi tiap sumber yang lolos cek (nomor sumber -> tinggi piksel), buat milih gambar paling tajam. */
    private val heights = HashMap<Int, Int>()

    /** Alamat stream beneran buat sumber yang perlu dicari dulu (Vidio): nomor sumber -> alamat bertoken. */
    private val resolvedUrls = HashMap<Int, String>()
    private var gracePosted = false

    /** Alasan tiap sumber gagal (nomor sumber -> alasan), ditampilin di layar error biar gampang dilacak. */
    private val failReasons = LinkedHashMap<Int, String>()

    /** Mau lanjut ke sumber ini, tapi app lagi di background (Android ngelarang buka layar dari sana). */
    private var pendingPlayFrom: Int? = null

    private var rememberUrl: String? = null

    /**
     * Layar lagi tampil. Sengaja BUKAN `lifecycle.currentState`: di dalam onStart() statusnya belum
     * STARTED, jadi pengecekan lewat itu bikin pemutar nunda terus dan gak pernah mulai.
     */
    private var foreground = false

    /** Tombol (keluar, skip) yang disembunyiin waktu jadi jendela kecil (PiP). */
    private var pipHidden: List<View> = emptyList()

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
        // Alasan gagal dari layar sebelumnya (pemutar native / halaman web): ikut dibawa, dan sumber itu dianggap mati.
        failFromJson(intent.getStringExtra(ExtraFail)).let {
            failReasons.putAll(it)
            dead.addAll(it.keys)
        }
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        playerView = PlayerView(this).apply {
            setBackgroundColor(Color.BLACK)
            // Siaran langsung: gak ada pause, kecepatan, atau seek. Cuma tombol skip dan keluar punya kita.
            useController = false
            setShowBuffering(PlayerView.SHOW_BUFFERING_WHEN_PLAYING)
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
            textSize = 11f
            setPadding(22, 8, 22, 8)
            background = GradientDrawable().apply {
                cornerRadius = 60f
                setColor(Color.parseColor("#99CC1A1A"))
            }
        }
        // Layar tunggu: hitam + spinner, sama persis dengan yang dipakai halaman web channel.
        loadingView = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
            addView(ProgressBar(this@LivePlayerActivity).apply { isIndeterminate = true }, LinearLayout.LayoutParams(96, 96))
            addView(TextView(this@LivePlayerActivity).apply {
                text = loadingNote.ifEmpty { getString(R.string.live_connecting) }
                setTextColor(Color.WHITE)
                textSize = 12f
                gravity = Gravity.CENTER
                setPadding(48, 24, 48, 0)
                loadingText = this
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
        pipHidden = listOf(close, skip)
        setContentView(
            FrameLayout(this).apply {
                setBackgroundColor(Color.BLACK)
                // Ketuk layar: badge LIVE muncul lagi sebentar.
                setOnClickListener {
                    showBadge()
                    if (hasPlayed) scheduleBadgeHide()
                }
                addView(playerView, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                addView(loadingView, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                addView(errorView, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT
                ))
                addView(liveBadge, FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    gravity = Gravity.TOP or Gravity.START
                    setMargins(32, 24, 0, 0)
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
    }

    private fun canPip() = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
        packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    /** Tekan Home / geser naik waktu siaran jalan: siaran mengecil jadi jendela kecil, bukan berhenti. */
    private fun enterPip() {
        if (!canPip() || player?.isPlaying != true) return
        try {
            enterPictureInPictureMode(PictureInPictureParams.Builder().setAspectRatio(Rational(16, 9)).build())
        } catch (e: Exception) {
            // Gak bisa jadi PiP (setelan HP / sistem): diem aja, pemutar berhenti seperti biasa.
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        enterPip()
    }

    override fun onPictureInPictureModeChanged(isInPictureInPictureMode: Boolean, newConfig: Configuration) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        com.zobaer53.zedmovies.notification.MiniPlayerNotif.update(this, isInPictureInPictureMode, channelName)
        val v = if (isInPictureInPictureMode) View.GONE else View.VISIBLE
        pipHidden.forEach { it.visibility = v }
        if (isInPictureInPictureMode) liveBadge.visibility = View.GONE
    }

    override fun onStop() {
        super.onStop()
        // Jendela kecil ditutup (X): activity cuma ke-stop, jadi selesaikan sekalian biar siaran berhenti.
        if (canPip() && isInPictureInPictureMode) {
            finishAndRemoveTask()
            return
        }
        foreground = false
        handler.removeCallbacks(startTimeout)
        player?.playWhenReady = false
    }

    override fun onDestroy() {
        com.zobaer53.zedmovies.notification.MiniPlayerNotif.update(this, false, "")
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
            if (startLiveSource(this, channelName, sources, index, failReasons)) finish() else showError()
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
        gracePosted = false
        loadingView.visibility = View.VISIBLE
        val results = arrayOfNulls<Boolean>(candidates.size)
        candidates.forEachIndexed { k, idx ->
            Thread {
                val result = probeSource(sources[idx])
                handler.post { onProbeResult(id, candidates, results, k, idx, result) }
            }.start()
        }
    }

    private fun onProbeResult(
        id: Int, candidates: List<Int>, results: Array<Boolean?>, k: Int, idx: Int, result: LiveHls.LiveProbe
    ) {
        if (id != probeId || isFinishing) return
        val ok = result.why == null
        results[k] = ok
        if (ok) {
            result.resolvedUrl?.let { resolvedUrls[idx] = it }
            // Di atas batas pemutar gak ada gunanya (gambarnya tetap diturunin), jadi dihitung sama tingginya.
            heights[idx] = minOf(RulvixConfig.MAX_VIDEO_HEIGHT, when {
                result.height > 0 -> result.height
                sources[idx].quality > 0 -> sources[idx].quality
                else -> LiveHls.guessHeight(sources[idx].url)
            })
        } else {
            dead.add(idx)
            failReasons[idx] = result.why!!
        }
        loadingNote = getString(R.string.live_checking_sources, results.count { it != null }, results.size)
        refreshLoadingText()
        decide(id, candidates, results, force = false)
    }

    /**
     * Pilih sumber yang diputar: dari semua yang hidup, ambil yang resolusinya paling tinggi (sama tinggi =
     * yang paling depan). Kalau masih ada yang belum jawab, tunggu sebentar biar sumber yang lebih tajam
     * sempat ikut dinilai, tapi jangan nahan layar lama-lama.
     */
    private fun decide(id: Int, candidates: List<Int>, results: Array<Boolean?>, force: Boolean) {
        if (id != probeId || isFinishing) return
        val live = candidates.indices.filter { results[it] == true }
        val pending = results.any { it == null }
        if (live.isNotEmpty()) {
            // Channel yang punya host andalan (RulvixConfig.PREFERRED_HOSTS): kalau ada yang hidup, cuma itu yang dipilih.
            val preferred = RulvixConfig.PREFERRED_HOSTS[channelKey(channelName)]
            val preferredLive = if (preferred == null) emptyList() else live.filter { i ->
                val u = sources[candidates[i]].url
                preferred.any { u.contains(it, ignoreCase = true) }
            }
            if (pending && !force) {
                if (!gracePosted) {
                    gracePosted = true
                    // Host andalan belum ada yang jawab: tunggu agak lama biar sempat ikut dinilai.
                    val wait = if (preferred != null && preferredLive.isEmpty()) 2_500L else 800L
                    handler.postDelayed({ decide(id, candidates, results, true) }, wait)
                }
                return
            }
            // Resolusi paling tinggi menang; kalau sama tinggi, host andalan didahulukan, lalu yang paling depan.
            val topHeight = live.maxOf { heights[candidates[it]] ?: 0 }
            val top = live.filter { (heights[candidates[it]] ?: 0) >= topHeight }
            val pool = top.filter { it in preferredLive }.ifEmpty { top }
            val best = pool.first()
            probeId++
            startSource(candidates[best])
            return
        }
        if (pending) return
        // Semua stream langsung mati: lanjut ke halaman web kalau ada.
        val next = (candidates.last() + 1 until sources.size).firstOrNull()
        probeId++
        if (next != null) playFrom(next) else showError()
    }

    /**
     * Cek sebelum diputar: server jawab dan isinya playlist HLS siaran LANGSUNG (bukan video biasa
     * kayak iklan atau promo yang diulang), lihat [LiveHls].
     */
    private fun probeSource(source: LiveSource): LiveHls.LiveProbe {
        if (urlBelongsToOther(channelName, source.url)) return LiveHls.LiveProbe("alamatnya nyebut channel lain", 0)
        // Halaman live Vidio: cari alamat HLS bertoken dulu, baru dicek seperti stream biasa.
        VidioLive.idOf(source.url)?.let { vidioId ->
            val resolved = VidioLive.resolve(probeClient, vidioId, source.userAgent ?: BrowserUserAgent)
            val streamUrl = resolved.url ?: return LiveHls.LiveProbe(resolved.why, 0)
            val checked = LiveHls.probe(probeClient, streamUrl, VidioLive.Referrer, source.userAgent, null)
            return LiveHls.LiveProbe(checked.why, checked.height, if (checked.why == null) streamUrl else null)
        }
        var result = LiveHls.probe(probeClient, source.url, source.referrer, source.userAgent, null)
        // DNS sering kedip sesaat di HP: coba sekali lagi biar stream yang sebenernya hidup gak ikut dibuang.
        if (result.why == "server gak ketemu") {
            Thread.sleep(400)
            result = LiveHls.probe(probeClient, source.url, source.referrer, source.userAgent, null)
        }
        return result
    }

    /** Layar tunggu: keterangan + daftar sumber yang udah gagal (alasannya), biar kelihatan kenapa lama. */
    private fun refreshLoadingText() {
        val failed = if (failReasons.isEmpty()) "" else
            "\n\n" + failDetail(sources, failReasons.entries.toList().takeLast(8).associate { it.key to it.value })
        loadingText.text = loadingNote.ifEmpty { getString(R.string.live_connecting) } + failed
    }

    private fun startSource(index: Int) {
        sourceIndex = index
        loadingNote = getString(R.string.live_playing_source, index + 1, sources.size)
        refreshLoadingText()
        updateBadge()
        val source = sources[index]
        rememberUrl = source.url
        hasPlayed = false
        retries = 0
        releasePlayer()
        val resolvedUrl = resolvedUrls[index]
        val referrer = if (resolvedUrl != null) VidioLive.Referrer else source.referrer
        startExo(
            url = resolvedUrl ?: source.url,
            referrer = referrer,
            origin = referrer?.let(::originOf),
            userAgent = source.userAgent,
            cookie = null
        )
    }

    /**
     * Minta keyakinan dulu biar gak kepencet: skip itu permanen buat sumber ini. Tampilannya dibikin
     * jelas buat orang tua: tombol BATAL gede dan merah (itu pilihan aman), "Ya, skip" kecil dan kalem.
     */
    private fun confirmSkip() {
        if (isFinishing) return
        val d = resources.displayMetrics.density
        fun dp(v: Int) = (v * d).toInt()
        val dialog = android.app.Dialog(this)
        dialog.requestWindowFeature(android.view.Window.FEATURE_NO_TITLE)

        val title = TextView(this).apply {
            text = getString(R.string.live_skip_title)
            setTextColor(Color.WHITE)
            textSize = 18f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
        }
        val message = TextView(this).apply {
            text = getString(R.string.live_skip_msg_player)
            setTextColor(Color.parseColor("#DDDDDD"))
            textSize = 14f
            setPadding(0, dp(10), 0, dp(6))
        }
        val note = TextView(this).apply {
            val host = sources.getOrNull(sourceIndex)?.url?.let { Regex("""^https?://([^/?#]+)""").find(it)?.groupValues?.get(1) }
            // Sumber lain yang gagal dites (alasannya): buat diagnosa, screenshot dialog ini.
            val failed = if (failReasons.isEmpty()) "" else
                "\n\n" + getString(R.string.live_skip_failed_header) + "\n" + failDetail(sources, failReasons.filterKeys { it != sourceIndex }.entries.take(8).associate { it.key to it.value })
            text = getString(R.string.live_skip_note, channelName) +
                (if (host != null) "\n" + getString(R.string.live_skip_addr, host, sourceIndex + 1, sources.size) else "") + failed
            setTextColor(Color.parseColor("#999999"))
            textSize = 11f
            setPadding(0, 0, 0, dp(14))
        }
        val cancel = TextView(this).apply {
            text = getString(R.string.live_skip_cancel)
            setTextColor(Color.WHITE)
            textSize = 16f
            typeface = android.graphics.Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.parseColor("#D32F2F"))
            }
            setOnClickListener { dialog.dismiss() }
        }
        val confirm = TextView(this).apply {
            text = getString(R.string.live_skip_confirm)
            setTextColor(Color.parseColor("#BBBBBB"))
            textSize = 13f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                cornerRadius = dp(12).toFloat()
                setColor(Color.TRANSPARENT)
                setStroke(dp(1), Color.parseColor("#555555"))
            }
            setOnClickListener {
                dialog.dismiss()
                skipCurrent()
            }
        }
        val buttons = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            // BATAL lebih lebar dan lebih tinggi dari "Ya, skip".
            addView(cancel, LinearLayout.LayoutParams(0, dp(52), 1.5f))
            addView(View(this@LivePlayerActivity), LinearLayout.LayoutParams(dp(12), 1))
            addView(confirm, LinearLayout.LayoutParams(0, dp(52), 1f))
        }
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(18), dp(22), dp(18))
            background = GradientDrawable().apply {
                cornerRadius = dp(18).toFloat()
                setColor(Color.parseColor("#262626"))
            }
            addView(title)
            addView(message)
            addView(note)
            addView(buttons)
        }
        dialog.setContentView(card)
        dialog.window?.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(Color.TRANSPARENT))
        dialog.show()
        dialog.window?.setLayout(
            (resources.displayMetrics.widthPixels * 0.6f).toInt(),
            ViewGroup.LayoutParams.WRAP_CONTENT
        )
    }

    /** Tombol skip: tandai sumber ini jelek selamanya (buat channel ini) dan pindah ke sumber lain. */
    private fun skipCurrent() {
        if (isFinishing) return
        val next = sources.indices.firstOrNull { it != sourceIndex && it !in dead }
        if (next == null) {
            Toast.makeText(this, getString(R.string.live_no_other_source), Toast.LENGTH_SHORT).show()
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
        playFrom(next)
    }

    /** Badge LIVE nunjukin sumber ke berapa yang lagi dipakai, biar jelas pas ngelaporin yang item. */
    private fun updateBadge() {
        if (sources.size > 1) {
            liveBadge.text = "\u25CF LIVE   $channelName  \u00B7  sumber ${sourceIndex + 1}/${sources.size}"
        }
        showBadge()
    }

    /** Badge LIVE ngilang sendiri beberapa detik setelah gambar tampil, biar layar TV keliatan penuh. */
    private val hideBadge = Runnable {
        if (hasPlayed) liveBadge.animate().alpha(0f).setDuration(400).start()
    }

    private fun showBadge() {
        handler.removeCallbacks(hideBadge)
        liveBadge.animate().cancel()
        liveBadge.alpha = 1f
    }

    private fun scheduleBadgeHide() {
        handler.removeCallbacks(hideBadge)
        handler.postDelayed(hideBadge, 4_000L)
    }

    /** Sumber yang lagi diputar gagal: tandai mati dan lanjut ke sumber berikutnya. */
    private fun onSourceFailed() {
        if (isFinishing) return
        handler.removeCallbacks(startTimeout)
        dead.add(sourceIndex)
        releasePlayer()
        refreshLoadingText()
        // Lanjut ke sumber hidup mana pun yang belum dicoba (bukan cuma yang di belakang nomor ini).
        val next = sources.indices.firstOrNull { it !in dead }
        if (next != null) {
            Toast.makeText(this, getString(R.string.live_source_dead), Toast.LENGTH_SHORT).show()
            playFrom(next)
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
                    failReasons[sourceIndex] = "error pemutar (${error.errorCodeName})"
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
                scheduleBadgeHide()
                handler.removeCallbacks(startTimeout)
                loadingView.visibility = View.GONE
                errorView.visibility = View.GONE
            }
        })
        // Kualitas: selalu coba yang tertinggi yang didukung HP (HD kalau streamnya ada).
        exo.trackSelectionParameters = exo.trackSelectionParameters.buildUpon()
            .setForceHighestSupportedBitrate(true)
            // Batas 720p biar HP RAM kecil gak ngos-ngosan dan panas (lihat RulvixConfig.MAX_VIDEO_HEIGHT).
            .setMaxVideoSize(RulvixConfig.MAX_VIDEO_HEIGHT * 16 / 9, RulvixConfig.MAX_VIDEO_HEIGHT)
            .build()
        playerView.player = exo
        // Alamat tanpa ekstensi hampir selalu HLS; tandain biar ExoPlayer gak bingung.
        val lastSegment = url.substringBefore('?').substringAfterLast('/')
        val item = MediaItem.Builder().setUri(url)
            .apply { if (!lastSegment.contains('.')) setMimeType(MimeTypes.APPLICATION_M3U8) }
            .build()
        exo.setMediaItem(item)
        exo.setPlaybackSpeed(1f)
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

    private val startTimeout = Runnable {
        if (!hasPlayed) {
            failReasons[sourceIndex] = "lolos cek tapi gak mulai main dalam ${RulvixConfig.NATIVE_START_TIMEOUT_SECONDS} dtk"
            onSourceFailed()
        }
    }

    /** Stream yang lolos cek tapi gak mulai main dalam beberapa detik dianggap mati. */
    private fun armStartTimeout() {
        handler.removeCallbacks(startTimeout)
        if (!hasPlayed && player != null) {
            handler.postDelayed(startTimeout, TimeUnit.SECONDS.toMillis(RulvixConfig.NATIVE_START_TIMEOUT_SECONDS))
        }
    }

    private fun originOf(url: String): String? =
        Regex("""^(https?://[^/?#]+)""").find(url)?.groupValues?.get(1)

    private fun showError() {
        loadingView.visibility = View.GONE
        // Detail per sumber: kalau channel gagal terus, screenshot layar ini biar kelihatan sumber mana kenapa.
        if (failReasons.isNotEmpty()) {
            errorView.textSize = 13f
            errorView.text = getString(R.string.live_play_error) + "\n\n" + failDetail(sources, failReasons)
        }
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

        /** Alasan gagal sumber-sumber sebelumnya (JSON), biar layar error akhir nampilin semuanya. */
        const val ExtraFail = "live_fail"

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
fun startLiveSource(
    context: Context,
    name: String,
    sources: List<LiveSource>,
    index: Int,
    reasons: Map<Int, String> = emptyMap()
): Boolean {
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
        putExtra(LivePlayerActivity.ExtraFail, reasons.toFailJson())
    }
    context.startActivity(intent)
    return true
}
