package com.zobaer53.zedmovies.ui.live

import android.annotation.SuppressLint
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
import android.view.WindowManager
import android.webkit.CookieManager
import android.webkit.WebChromeClient
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import android.webkit.RenderProcessGoneDetail
import android.widget.FrameLayout
import android.widget.ProgressBar
import android.widget.TextView
import androidx.activity.ComponentActivity
import androidx.activity.OnBackPressedCallback
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import io.github.edsuns.adfilter.AdFilter

/**
 * Channel TV lewat situs web, buat channel yang gak punya stream langsung di playlist gratisan
 * (misalnya MNCTV). Pakai ad blocker yang sama kayak pemutar film. Navigasi ke situs lain
 * (iklan pindah halaman) dan popup diblok, jadi halaman cuma bisa tetap di situs channel-nya.
 * Video bisa fullscreen dari tombol di player situsnya.
 */
class LiveWebActivity : ComponentActivity() {
    private lateinit var root: FrameLayout
    private var webView: WebView? = null
    private var customView: View? = null
    private var customViewCallback: WebChromeClient.CustomViewCallback? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val url = intent.getStringExtra(LivePlayerActivity.ExtraUrl)
        if (url.isNullOrBlank() || !url.startsWith("https://")) {
            finish()
            return
        }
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

        val progress = ProgressBar(this).apply { isIndeterminate = true }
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
        val allowed = allowedBases(url)
        web.webViewClient = LiveWebClient(
            allowedBases = allowed,
            onLoadingChanged = { loading -> progress.visibility = if (loading) View.VISIBLE else View.GONE },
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
        root.addView(web, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
        root.addView(progress, FrameLayout.LayoutParams(96, 96, Gravity.CENTER))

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
        web.loadUrl(url)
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
        private val onLoadingChanged: (Boolean) -> Unit,
        private val onRendererGone: () -> Unit
    ) : WebViewClient() {
        private val filter = AdFilter.get()

        override fun shouldInterceptRequest(view: WebView?, request: WebResourceRequest?): WebResourceResponse? {
            if (view == null || request == null) return null
            return try {
                filter.shouldIntercept(view, request).resourceResponse
            } catch (e: Exception) {
                null
            }
        }

        // Iklan sering pindahin halaman ke situs lain. Cuma situs channel yang boleh dibuka.
        override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
            if (request == null || !request.isForMainFrame) return false
            val host = request.url.host.orEmpty()
            val ok = request.url.scheme == "https" && allowedBases.any { host == it || host.endsWith(".$it") }
            return !ok
        }

        override fun onPageStarted(view: WebView?, url: String?, favicon: android.graphics.Bitmap?) {
            onLoadingChanged(true)
            filter.performScript(view, url)
        }

        override fun onPageFinished(view: WebView?, url: String?) {
            onLoadingChanged(false)
        }

        override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
            onRendererGone()
            return true
        }
    }

    private companion object {
        /** Situs satu grup perusahaan yang boleh saling pindah halaman. */
        val MncFamily = setOf("inews.id", "rctiplus.com", "rctiplus.id", "mncgroup.com")

        val SecondLevel = setOf("co", "or", "go", "ac", "web", "sch", "my")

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
