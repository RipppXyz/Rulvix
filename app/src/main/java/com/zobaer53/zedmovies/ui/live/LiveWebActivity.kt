package com.zobaer53.zedmovies.ui.live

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
import io.github.edsuns.adfilter.AdFilter

/**
 * Channel TV dari situs web (misalnya MNCTV). Halaman situs dimuat di belakang layar dengan ad
 * blocker, lalu alamat stream video (.m3u8) yang diminta halaman itu ditangkap dan diputar di
 * pemutar native ([LivePlayerActivity]). Hasilnya video doang: tanpa halaman situs, tanpa iklan
 * halaman, dengan kontrol di bawah, sama kayak channel playlist.
 *
 * Kalau stream gak ketemu dalam [SniffTimeoutMs], halaman ditampilin sebagai cadangan dengan
 * cuma elemen video-nya (sisanya disembunyiin) dan tombol play/mute di bawah.
 */
class LiveWebActivity : ComponentActivity() {
    private val handler = Handler(Looper.getMainLooper())
    private lateinit var root: FrameLayout
    private lateinit var status: TextView
    private lateinit var progress: ProgressBar
    private lateinit var controls: LinearLayout
    private var webView: WebView? = null
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null
    private var handedOff = false
    private var fallbackShown = false
    private var pageUrl = ""
    private var channelName = ""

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
        }
        CookieManager.getInstance().setAcceptThirdPartyCookies(web, true)
        web.webViewClient = LiveWebClient(
            allowedBases = allowedBases(url),
            onStream = ::onStreamFound,
            onPageDone = ::onPageDone,
            onRendererGone = { finish() }
        )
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

        // Layar tunggu.
        val waiting = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.BLACK)
        }
        progress = ProgressBar(this).apply { isIndeterminate = true }
        status = TextView(this).apply {
            text = "Nyiapin siaran $channelName..."
            setTextColor(Color.WHITE)
            textSize = 14f
            gravity = Gravity.CENTER
            setPadding(48, 32, 48, 0)
        }
        waiting.addView(progress, LinearLayout.LayoutParams(96, 96))
        waiting.addView(status)
        waiting.tag = "waiting"
        root.addView(waiting, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)

        // Kontrol cadangan di bawah (cuma muncul kalau pakai mode cadangan).
        controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            visibility = View.GONE
            setBackgroundColor(Color.parseColor("#99000000"))
            addView(controlButton("⏯  Play / Jeda") { runVideoJs("var v=document.querySelector('video');if(v){v.paused?v.play():v.pause();}") })
            addView(controlButton("🔊  Suara") { runVideoJs("var v=document.querySelector('video');if(v){v.muted=!v.muted;}") })
        }
        root.addView(controls, FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT, Gravity.BOTTOM
        ))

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

        onBackPressedDispatcher.addCallback(this, object : OnBackPressedCallback(true) {
            override fun handleOnBackPressed() {
                if (customView != null) hideCustomView() else finish()
            }
        })

        handler.postDelayed(::showFallback, SniffTimeoutMs)
        web.loadUrl(url)
    }

    private fun controlButton(label: String, onClick: () -> Unit) = TextView(this).apply {
        text = label
        setTextColor(Color.WHITE)
        textSize = 15f
        gravity = Gravity.CENTER
        setPadding(40, 28, 40, 28)
        setOnClickListener { onClick() }
    }

    private fun runVideoJs(script: String) {
        webView?.evaluateJavascript("(function(){$script})()", null)
    }

    /** Stream video ketemu: lempar ke pemutar native dan tutup layar tunggu ini. */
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
        }
        startActivity(intent)
        finish()
    }

    /** Halaman selesai dimuat: pancing pemutar situs mulai (autoplay) biar stream-nya diminta. */
    private fun onPageDone() {
        if (handedOff) return
        runVideoJs(KickPlaybackScript)
    }

    /** Stream gak ketemu: tampilin halaman tapi cuma videonya. */
    private fun showFallback() {
        if (handedOff || fallbackShown || isFinishing) return
        fallbackShown = true
        root.findViewWithTag<View>("waiting")?.visibility = View.GONE
        webView?.visibility = View.VISIBLE
        controls.visibility = View.VISIBLE
        webView?.evaluateJavascript(VideoOnlyScript, null)
    }

    /** Daftar filter iklan dipasang sekali waktu pertama (sama dengan pemutar film). */
    private fun installFilterLists(filter: AdFilter) {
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

    private fun hideCustomView() {
        val view = customView ?: return
        root.removeView(view)
        customView = null
        webView?.visibility = View.VISIBLE
        customViewCallback?.onCustomViewHidden()
        customViewCallback = null
    }

    override fun onPause() {
        webView?.onPause()
        super.onPause()
    }

    override fun onResume() {
        super.onResume()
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
        private val onStream: (String, Map<String, String>) -> Unit,
        private val onPageDone: () -> Unit,
        private val onRendererGone: () -> Unit
    ) : WebViewClient() {
        private val filter = AdFilter.get()
        private val main = Handler(Looper.getMainLooper())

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
                if (request.url.path.orEmpty().lowercase().endsWith(".m3u8")) {
                    val headers = HashMap(request.requestHeaders)
                    main.post { onStream(address, headers) }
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

        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
            onRendererGone()
            return true
        }
    }

    private companion object {
        const val SniffTimeoutMs = 25_000L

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
                if(++n>20)clearInterval(t);
              },1000);
            })();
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
                'z-index:2147483647!important;background:#000!important}';
              document.head.appendChild(s);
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
