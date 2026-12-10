package com.zobaer53.zedmovies.ui.live

import com.zobaer53.zedmovies.R
import android.annotation.SuppressLint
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
import android.webkit.CookieManager
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebChromeClient
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.zobaer53.zedmovies.RulvixConfig
import io.github.edsuns.adfilter.AdFilter
import java.util.concurrent.TimeUnit

/**
 * Channel TV dari situs web (misalnya MNCTV). Halaman situs dimuat di belakang layar dengan ad
 * blocker, lalu alamat stream video (.m3u8) yang diminta halaman itu ditangkap dan diputar di
 * pemutar native ([LivePlayerActivity]). Hasilnya video doang: tanpa halaman situs, tanpa iklan
 * halaman, sama kayak channel playlist.
 *
 * Kalau stream gak ketemu dalam [RulvixConfig.WEB_SNIFF_TIMEOUT_SECONDS] detik, lanjut ke sumber
 * berikutnya; kalau ini yang terakhir, halaman ditampilin dengan cuma elemen video-nya
 * (sisanya disembunyiin).
 */
class LiveWebActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: android.content.Context) {
        super.attachBaseContext(com.zobaer53.zedmovies.ui.AppLanguage.wrap(newBase))
    }

    private val handler = Handler(Looper.getMainLooper())
    private lateinit var root: FrameLayout
    private lateinit var status: TextView
    private lateinit var progress: ProgressBar
    private var webView: WebView? = null
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var handedOff = false
    private var foreground = true
    private var fallbackShown = false
    private var pageUrl = ""
    private var channelName = ""

    // Rantai sumber channel ini dan posisi halaman yang lagi dicoba.
    private var sources: List<LiveSource> = emptyList()
    private var sourceIndex = 0

    /** Alasan gagal tiap sumber (nomor -> alasan), dibawa dari layar sebelumnya dan diteruskan ke berikutnya. */
    private val failReasons = LinkedHashMap<Int, String>()

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(LivePlayerActivity.ExtraUrl)
        if (url.isNullOrBlank() || !url.startsWith("https://")) {
            finish()
            return
        }
        pageUrl = url
        channelName = intent.getStringExtra(LivePlayerActivity.ExtraName).orEmpty()
        sources = sourcesFromJson(intent.getStringExtra(LivePlayerActivity.ExtraSources))
        sourceIndex = intent.getIntExtra(LivePlayerActivity.ExtraIndex, 0)
        failReasons.putAll(failFromJson(intent.getStringExtra(LivePlayerActivity.ExtraFail)))
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowInsetsControllerCompat(window, window.decorView).apply {
            hide(WindowInsetsCompat.Type.systemBars())
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        }

        val filter = AdFilter.create(this)
        installFilterLists(filter)

        root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK) }
        setContentView(root)

        // WebView dipasang tapi disembunyiin (tetap jalan) selama nyari stream.
        val web = WebView(this).also { webView = it }
        filter.setupWebView(web)
        web.settings.apply {
            javaScriptEnabled = true
            domStorageEnabled = true
            mediaPlaybackRequiresUserGesture = false
            javaScriptCanOpenWindowsAutomatically = false
            setSupportMultipleWindows(false)
            // Gambar gak dibutuhin buat nangkep stream: diblok biar halaman cepat kelar. Dibuka lagi di mode cadangan.
            blockNetworkImage = true
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
        val client = LiveWebClient(
            allowedBases = allowedBases(url),
            accept = { address -> !urlBelongsToOther(channelName, address) },
            onStream = ::onStreamCandidate,
            onPageDone = ::onPageDone,
            onPageFailed = ::onPageFailed,
            onRendererGone = { finish() }
        )
        client.fallbackAgent = web.settings.userAgentString
        client.fallbackReferrer = url
        web.webViewClient = client
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowCustomView(view: View?, callback: CustomViewCallback?) {
                if (view == null || customView != null) {
                    callback?.onCustomViewHidden()
                    return
                }
                customView = view
                customViewCallback = callback
                web.visibility = View.GONE
                root.addView(view, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
            }

            override fun onHideCustomView() = hideCustomView()
        }
        web.visibility = View.INVISIBLE
        root.addView(web, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

        // Layar tunggu: hitam + spinner + badge LIVE, sama persis dengan pemutar channel.
        val waiting = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
        }
        progress = ProgressBar(this).apply { isIndeterminate = true }
        status = TextView(this).apply {
            text = getString(R.string.live_connecting)
            setTextColor(Color.WHITE)
            textSize = 13f
            gravity = Gravity.CENTER
            setPadding(48, 24, 48, 0)
        }
        waiting.addView(progress, LinearLayout.LayoutParams(96, 96))
        waiting.addView(status)
        waiting.tag = "waiting"
        root.addView(waiting, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        val liveBadge = TextView(this).apply {
            text = "\u25CF LIVE   $channelName"
            setTextColor(Color.WHITE)
            textSize = 11f
            setPadding(22, 8, 22, 8)
            background = GradientDrawable().apply {
                cornerRadius = 60f
                setColor(Color.parseColor("#99CC1A1A"))
            }
        }
        root.addView(liveBadge, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.TOP or Gravity.START
        ).apply { setMargins(32, 24, 0, 0) })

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
        root.addView(close, FrameLayout.LayoutParams(112, 112, Gravity.TOP or Gravity.END).apply {
            setMargins(0, 40, 40, 0)
        })
        // Skip: halaman ini item / salah channel? Tandai jelek dan pindah ke sumber lain.
        val skip = TextView(this).apply {
            text = "\u23ED"
            setTextColor(Color.WHITE)
            textSize = 18f
            gravity = Gravity.CENTER
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(Color.parseColor("#99000000"))
            }
            setOnClickListener {
                if (isFinishing) return@setOnClickListener
                android.app.AlertDialog.Builder(this@LiveWebActivity)
                    .setTitle(getString(R.string.live_web_skip_title))
                    .setMessage(getString(R.string.live_web_skip_msg, channelName))
                    .setPositiveButton(getString(R.string.live_skip_confirm)) { _, _ ->
                        if (sourceIndex + 1 >= sources.size) {
                            android.widget.Toast.makeText(
                                this@LiveWebActivity, getString(R.string.live_no_other_source), android.widget.Toast.LENGTH_SHORT
                            ).show()
                        } else {
                            LiveHistory.markBad(this@LiveWebActivity, channelName, pageUrl)
                            failReasons[sourceIndex] = "di-skip manual"
                            openNextSource()
                        }
                    }
                    .setNegativeButton(getString(R.string.upd_btn_cancel), null)
                    .show()
            }
        }
        root.addView(skip, FrameLayout.LayoutParams(112, 112, Gravity.TOP or Gravity.END).apply {
            setMargins(0, 40, 176, 0)
        })

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (customView != null) hideCustomView() else finish()
            }
        })

        handler.postDelayed(::onSniffTimeout, TimeUnit.SECONDS.toMillis(RulvixConfig.WEB_SNIFF_TIMEOUT_SECONDS))
        web.loadUrl(url)
    }

    private fun runVideoJs(script: String) {
        webView?.evaluateJavascript("(function(){$script})()", null)
    }

    /** Satu stream yang lolos cek: [score] = tebakan ketajaman (resolusi x10, +5 kalau playlist induk), [seq] = urutan diminta halaman. */
    private class Candidate(val url: String, val headers: Map<String, String>, val score: Int, val seq: Int)

    private val candidates = ArrayList<Candidate>()

    /**
     * Halaman sering minta beberapa playlist (induk dulu, lalu satu kualitas yang biasanya paling rendah).
     * Jangan ambil yang kebetulan menang balapan: kumpulin sebentar, lalu pilih yang paling tajam
     * (seri = yang diminta paling awal, biasanya playlist induk).
     */
    private fun onStreamCandidate(streamUrl: String, headers: Map<String, String>, score: Int, seq: Int) {
        if (handedOff || isFinishing) return
        candidates.add(Candidate(streamUrl, headers, score, seq))
        if (candidates.size == 1) handler.postDelayed(::pickCandidate, 1_500L)
    }

    private fun pickCandidate() {
        if (handedOff || isFinishing) return
        val best = candidates.maxWithOrNull(compareBy<Candidate> { it.score }.thenByDescending { it.seq }) ?: return
        onStreamFound(best.url, best.headers)
    }

    /** Stream video dipilih: lempar ke pemutar native dan tutup layar tunggu ini. */
    private fun onStreamFound(streamUrl: String, headers: Map<String, String>) {
        if (handedOff || isFinishing) return
        handedOff = true
        handler.removeCallbacksAndMessages(null)
        val web = webView
        val intent = Intent(this, LivePlayerActivity::class.java).apply {
            putExtra(LivePlayerActivity.ExtraName, channelName)
            putExtra(LivePlayerActivity.ExtraUrl, streamUrl)
            putExtra(LivePlayerActivity.ExtraReferrer, headers["Referer"] ?: headers["referer"] ?: pageUrl)
            putExtra(LivePlayerActivity.ExtraOrigin, headers["Origin"] ?: headers["origin"])
            putExtra(
                LivePlayerActivity.ExtraUserAgent,
                headers["User-Agent"] ?: headers["user-agent"] ?: web?.settings?.userAgentString
            )
            putExtra(LivePlayerActivity.ExtraCookie, CookieManager.getInstance().getCookie(streamUrl))
            putExtra(LivePlayerActivity.ExtraSniffed, true)
            // Kalau main, yang diingat halaman webnya (alamat stream sering ganti-ganti).
            putExtra(LivePlayerActivity.ExtraRemember, pageUrl)
            // Kalau stream yang ketangkep ini mati, pemutar lanjut ke sumber setelah halaman ini.
            putExtra(LivePlayerActivity.ExtraSources, sources.toJsonString())
            putExtra(LivePlayerActivity.ExtraIndex, sourceIndex)
            putExtra(LivePlayerActivity.ExtraFail, failReasons.toFailJson())
        }
        startActivity(intent)
        finish()
    }

    /** Halaman selesai dimuat: pancing pemutar situs mulai (autoplay) biar stream-nya diminta. */
    private fun onPageDone() {
        if (handedOff) return
        runVideoJs(KickPlaybackScript)
    }

    /** Halaman gak ngasih stream tepat waktu: pindah ke sumber berikutnya, atau tampilin halaman kalau ini yang terakhir. */
    private fun onSniffTimeout() {
        if (handedOff || isFinishing) return
        // Lagi di background: Android ngelarang buka layar dari sana, tunggu balik dulu.
        if (!foreground) {
            handler.postDelayed(::onSniffTimeout, 3_000L)
            return
        }
        // Ada kandidat yang lagi nunggu dipilih: pakai itu, jangan pindah sumber.
        if (candidates.isNotEmpty()) {
            pickCandidate()
            return
        }
        failReasons[sourceIndex] = "halaman web: gak ada stream siaran dalam ${RulvixConfig.WEB_SNIFF_TIMEOUT_SECONDS} dtk"
        if (!openNextSource()) showFallback()
    }

    /** Halaman gagal dimuat sama sekali (offline, diblok): langsung coba sumber berikutnya. */
    private fun onPageFailed() {
        if (handedOff || isFinishing) return
        failReasons[sourceIndex] = "halaman web gagal dibuka (internet / diblok)"
        if (!openNextSource()) showNoVideo()
    }

    private fun openNextSource(): Boolean {
        if (sourceIndex + 1 >= sources.size) return false
        handedOff = true
        handler.removeCallbacksAndMessages(null)
        if (!startLiveSource(this, channelName, sources, sourceIndex + 1, failReasons)) {
            handedOff = false
            return false
        }
        finish()
        return true
    }

    /** Stream gak ketemu: tampilin halaman tapi cuma videonya. */
    private fun showFallback() {
        if (handedOff || fallbackShown || isFinishing) return
        fallbackShown = true
        root.findViewWithTag<View>("waiting")?.visibility = View.GONE
        webView?.visibility = View.VISIBLE
        webView?.settings?.blockNetworkImage = false
        webView?.evaluateJavascript(VideoOnlyScript, null)
        // Kalau beberapa detik kemudian ternyata gak ada video yang main, jangan biarin layar hitam kosong: kasih tahu kenapa.
        handler.postDelayed(::checkFallbackVideo, 12_000L)
    }

    /** Cek halaman cadangan: ada video yang beneran main (atau player di iframe)? Kalau nggak, tampilin pesan + alasan. */
    private fun checkFallbackVideo() {
        if (handedOff || isFinishing || customView != null) return
        webView?.evaluateJavascript(CheckVideoScript) { result ->
            if (handedOff || isFinishing) return@evaluateJavascript
            val r = result.orEmpty()
            if (r.contains("none")) {
                failReasons[sourceIndex] = "halaman web kebuka tapi gak ada video yang main (butuh login / app?)"
                showNoVideo()
            } else if (r.contains("iframe")) {
                // Player ada di dalam iframe: gak bisa dicek dari sini. Tampilin catatan kecil biar gak hitam tanpa penjelasan.
                failReasons[sourceIndex] = "halaman web punya player di iframe, gak bisa dipastikan main"
                showHint()
            }
        }
    }

    /** Catatan kecil di atas halaman (gak nutupin sentuhan): kalau layar tetap hitam, ini daftar alasan gagalnya. */
    private fun showHint() {
        if (isFinishing) return
        val hint = TextView(this).apply {
            setTextColor(Color.WHITE)
            textSize = 11f
            setPadding(24, 16, 24, 16)
            setBackgroundColor(Color.parseColor("#B0000000"))
            text = "Kalau layar tetap hitam, sumber ini gagal. Tekan skip, atau screenshot ini.\n" +
                failDetail(sources, failReasons)
            isClickable = false
        }
        root.addView(hint, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
        ))
    }

    /** Semua sumber habis dan gak ada gambar: layar pesan dengan daftar alasan gagal per sumber (screenshot buat diagnosa). */
    private fun showNoVideo() {
        if (isFinishing) return
        webView?.visibility = View.INVISIBLE
        root.findViewWithTag<View>("waiting")?.visibility = View.VISIBLE
        progress.visibility = View.GONE
        status.textSize = 13f
        status.text = getString(com.zobaer53.zedmovies.R.string.live_play_error) + "\n\n" +
            failDetail(sources, failReasons)
    }

    /** Daftar filter iklan dipasang sekali waktu pertama (sama dengan pemutar film). */
    private fun installFilterLists(filter: AdFilter) {
        installExtraFilterLists(filter)
        if (filter.hasInstallation) return
        val lists = mapOf(
            "AdGuard Base" to "https://filters.adtidy.org/extension/chromium/filters/2.txt",
            "EasyPrivacy Lite" to "https://filters.adtidy.org/extension/chromium/filters/118_optimized.txt",
            "AdGuard Tracking Protection" to "https://filters.adtidy.org/extension/chromium/filters/3.txt",
            "AdGuard Annoyances" to "https://filters.adtidy.org/extension/chromium/filters/14.txt",
            "NoCoin Filter List" to "https://filters.adtidy.org/extension/chromium/filters/242.txt"
        )
        for ((name, address) in lists) {
            val subscription = filter.viewModel.addFilter(name, address)
            filter.viewModel.download(subscription.id)
        }
    }

    /**
     * Daftar tambahan iklan mobile/Indonesia ([RulvixConfig.EXTRA_AD_FILTERS]), dipasang sekali per
     * versi daftar walau filter dasar sudah terpasang dari pemutar film. Yang URL-nya sudah ada dilewat.
     */
    private fun installExtraFilterLists(filter: AdFilter) {
        val prefs = getSharedPreferences("live_filters", MODE_PRIVATE)
        if (prefs.getInt("extra_version", 0) >= RulvixConfig.EXTRA_AD_FILTERS_VERSION) return
        val installed = filter.viewModel.filters.value?.values?.map { it.url }.orEmpty()
        for ((name, address) in RulvixConfig.EXTRA_AD_FILTERS) {
            if (address in installed) continue
            val subscription = filter.viewModel.addFilter(name, address)
            filter.viewModel.download(subscription.id)
        }
        prefs.edit().putInt("extra_version", RulvixConfig.EXTRA_AD_FILTERS_VERSION).apply()
    }

    private fun hideCustomView() {
        val view = customView ?: return
        root.removeView(view)
        customView = null
        webView?.visibility = View.VISIBLE
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
    }

    override fun onPause() {
        foreground = false
        webView?.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
        foreground = true
        webView?.onResume()
    }

    override fun onDestroy() {
        handler.removeCallbacksAndMessages(null)
        webView?.let {
            (it.parent as? ViewGroup)?.removeView(it)
            it.stopLoading()
            it.destroy()
        }
        webView = null
        super.onDestroy()
    }

    private class LiveWebClient(
        private val allowedBases: Set<String>,
        private val accept: (String) -> Boolean,
        private val onStream: (String, Map<String, String>, Int, Int) -> Unit,
        private val onPageDone: () -> Unit,
        private val onPageFailed: () -> Unit,
        private val onRendererGone: () -> Unit
    ) : WebViewClient() {
        private val filter = AdFilter.get()
        private val main = Handler(Looper.getMainLooper())
        /** Diisi activity; dibaca dari thread lain, jadi jangan sentuh WebView dari sana. */
        @Volatile var fallbackAgent: String? = null
        @Volatile var fallbackReferrer: String? = null
        private val checked: MutableSet<String> = java.util.concurrent.ConcurrentHashMap.newKeySet()
        private val seqCounter = java.util.concurrent.atomic.AtomicInteger()
        private val checkClient = okhttp3.OkHttpClient.Builder().callTimeout(4, TimeUnit.SECONDS).build()

        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
            if (view == null || request == null) return null
            val result = try {
                filter.shouldIntercept(view, request)
            } catch (e: Exception) {
                return null
            }
            // Stream video (playlist HLS) yang lolos dari filter iklan: itu yang kita cari.
            if (!result.shouldBlock && !request.isForMainFrame) {
                val address = request.url.toString()
                if (request.url.path.orEmpty().lowercase().endsWith(".m3u8") && !looksLikeAd(address) && accept(address)) {
                    // Satu alamat dicek sekali. Iklan video (VOD) dibuang, siaran langsung diteruskan ke pemutar.
                    if (checked.add(address)) {
                        val seq = seqCounter.incrementAndGet()
                        val headers = HashMap(request.requestHeaders)
                        val cookie = CookieManager.getInstance().getCookie(address)
                        val agent = headers["User-Agent"] ?: headers["user-agent"] ?: fallbackAgent
                        val referrer = headers["Referer"] ?: headers["referer"] ?: fallbackReferrer
                        Thread {
                            val p = LiveHls.probe(checkClient, address, referrer, agent, cookie)
                            // Video biasa (iklan) dibuang; gagal cek karena jaringan/header tetap dianggap hidup (kayak sebelumnya).
                            val notLive = p.why == "bukan playlist HLS" || p.why == "video biasa, bukan siaran langsung"
                            if (!notLive) {
                                val height = if (p.height > 0) p.height else LiveHls.guessHeight(address)
                                val score = height * 10 + if (p.master) 5 else 0
                                main.post { onStream(address, headers, score, seq) }
                            }
                        }.start()
                    }
                }
            }
            return result.resourceResponse
        }

        // Iklan sering pindahin halaman ke situs lain. Cuma situs channel yang boleh dibuka.
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            if (request == null || !request.isForMainFrame) return false
            val host = request.url.host.orEmpty()
            val ok = request.url.scheme == "https" && allowedBases.any { host == it || host.endsWith(".$it") }
            return !ok
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
            filter.performScript(view, url)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            onPageDone()
        }

        override fun onReceivedError(view: WebView?, request: WebResourceRequest?, error: WebResourceError?) {
            if (request?.isForMainFrame == true) main.post { onPageFailed() }
        }

        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
            onRendererGone()
            return true
        }
    }

    private companion object {
        /** Alamat playlist iklan video (VAST/preroll) yang lolos filter jangan dikira siaran. */
        val AdHints = listOf("/ads/", "/ad/", "adserver", "preroll", "vast", "doubleclick", "imasdk", "adsystem", "advert")

        fun looksLikeAd(url: String): Boolean {
            val lower = url.lowercase()
            return AdHints.any { lower.contains(it) }
        }

        /** Situs satu grup perusahaan yang boleh saling pindah halaman. */
        val MncFamily = setOf("inews.id", "rctiplus.com", "rctiplus.id", "mncgroup.com")

        val SecondLevel = setOf("co", "or", "go", "ac", "web", "sch", "my")

        /** Maksa video situs mulai jalan (dibisukan dulu biar autoplay diizinkan). */
        const val KickPlaybackScript = """
            (function(){
              var n=0;
              var t=setInterval(function(){
                document.querySelectorAll('video').forEach(function(v){
                  try{ v.muted=true; var p=v.play(); if(p&&p.catch)p.catch(function(){}); }catch(e){}
                });
                if(n%3===0){
                  document.querySelectorAll('.vjs-big-play-button,.jw-icon-display,.plyr__control--overlaid,[aria-label="Play"],[class*="play-button"],[class*="PlayButton"]').forEach(function(b){
                    try{ b.click(); }catch(e){}
                  });
                }
                if(++n>20)clearInterval(t);
              },1000);
            })();
        """

        /** Hasil: "ok" ada video main, "iframe" ada player di iframe (gak bisa dicek), "none" gak ada apa-apa. */
        const val CheckVideoScript = """
            (function(){
              var vs=document.querySelectorAll('video');
              for(var i=0;i<vs.length;i++){var v=vs[i]; if(v.readyState>=2&&v.videoWidth>0&&!v.paused)return 'ok';}
              var fs=document.querySelectorAll('iframe');
              for(var j=0;j<fs.length;j++){var r=fs[j].getBoundingClientRect(); if(r.width*r.height>40000)return 'iframe';}
              return 'none';
            })()
        """

        /** Sembunyiin semua isi halaman kecuali video, video dibikin penuh satu layar. */
        const val VideoOnlyScript = """
            (function(){
              if(window.__rulvixVideoOnly)return; window.__rulvixVideoOnly=1;
              var s=document.createElement('style');
              s.textContent='html,body{background:#000!important;overflow:hidden!important}'+
                'body *{visibility:hidden!important}'+
                'video{visibility:visible!important;position:fixed!important;top:0!important;left:0!important;'+
                'width:100vw!important;height:100vh!important;object-fit:contain!important;'+
                'z-index:2147483647!important;background:#000!important}'+
                'iframe.__rx{visibility:visible!important;position:fixed!important;top:0!important;left:0!important;'+
                'width:100vw!important;height:100vh!important;border:0!important;'+
                'z-index:2147483647!important;background:#000!important}';
              document.head.appendChild(s);
              /* Player di dalam iframe (video gak ada di halaman utama): iframe terbesar yang dipenuhin layar. */
              setInterval(function(){
                if(document.querySelector('video'))return;
                var best=null,area=0;
                document.querySelectorAll('iframe').forEach(function(f){
                  var r=f.getBoundingClientRect(),a=r.width*r.height;
                  if(a>area){area=a;best=f;}
                });
                if(best&&area>40000)best.classList.add('__rx');
              },1500);
              setInterval(function(){
                document.querySelectorAll('video').forEach(function(v){
                  try{ v.controls=false; v.muted=false; if(v.paused){var p=v.play(); if(p&&p.catch)p.catch(function(){});} }catch(e){}
                });
              },1500);
            })();
        """

        fun baseDomain(host: String): String {
            val parts = host.split('.')
            if (parts.size <= 2) return host
            val n = if (parts[parts.size - 2] in SecondLevel) 3 else 2
            return parts.takeLast(n.coerceAtMost(parts.size)).joinToString(".")
        }

        fun allowedBases(url: String): Set<String> {
            val host = android.net.Uri.parse(url).host.orEmpty()
            val base = baseDomain(host)
            return if (base in MncFamily) MncFamily else setOf(base)
        }
    }
}
