package com.zobaer53.zedmovies.ui.webview

import android.graphics.Bitmap
import android.util.Log
import android.webkit.RenderProcessGoneDetail
import android.webkit.WebResourceRequest
import android.webkit.WebResourceResponse
import android.webkit.WebView
import android.webkit.WebViewClient
import com.zobaer53.zedmovies.BuildConfig
import io.github.edsuns.adfilter.AdFilter

class MyWebClient(
    private val pageAccess: (String) -> StreamPageAccess = { StreamPageAccess.Allowed },
    private val onUrlChange: (WebView, String) -> Unit = { _, _ -> },
    private val onPageLoaded: (WebView, String) -> Unit = { _, _ -> },
    private val onRendererGone: (WebView) -> Unit = {},
    /** Batas tinggi video (0 = tanpa batas); lihat [maxVideoHeightForDevice]. */
    private val maxVideoHeight: Int = 0
) : WebViewClient() {

    private val filter = AdFilter.get()
    private val allowedMediaHosts = java.util.concurrent.ConcurrentHashMap.newKeySet<String>()

    private fun isMediaPath(path: String?): Boolean {
        val p = path?.lowercase() ?: return false
        return p.endsWith(".m3u8") || p.endsWith(".ts") || p.endsWith(".m4s") || p.endsWith(".mp4") ||
            p.endsWith(".webm") || p.endsWith(".aac") || p.endsWith(".mp3")
    }

    override fun shouldInterceptRequest(
        view: WebView?,
        request: WebResourceRequest?
    ): WebResourceResponse? {
        // Video segments come by the hundred (and again after every seek). Once a host has served
        // one media file the ad filter let through, its later media requests skip the filter.
        val host = request?.url?.host
        val isMedia = request != null && !request.isForMainFrame && isMediaPath(request.url.path)
        val isPlaylist = isMedia && request!!.url.path?.lowercase()?.endsWith(".m3u8") == true
        if (isMedia && host != null && host in allowedMediaHosts) {
            return if (isPlaylist) fetchCappedPlaylist(request!!, maxVideoHeight) else null
        }
        val result = filter.shouldIntercept(view!!, request!!)
        if (isMedia && host != null && !result.shouldBlock) allowedMediaHosts.add(host)
        // Debug builds log blocked requests; .maestro/run.sh counts them.
        if (result.shouldBlock && BuildConfig.DEBUG) Log.d("NoFlixAdBlock", "blocked ${result.resourceUrl}")
        if (isPlaylist && !result.shouldBlock) fetchCappedPlaylist(request, maxVideoHeight)?.let { return it }
        return result.resourceResponse
    }

    // The site's ad scripts send the whole page to other domains ("click-under" redirects on a
    // tap). The player only ever needs the title it was opened for, so top-level navigations
    // elsewhere are dropped, and the site's watch page is swapped for the bare player (see
    // streamPageAccess). The site's in-page (pushState) route changes don't come through here:
    // the URL-change callback handles those. The first loadUrl() doesn't either.
    override fun shouldOverrideUrlLoading(view: WebView?, request: WebResourceRequest?): Boolean {
        if (request == null || !request.isForMainFrame) return false
        val url = request.url.toString()
        if (isStreamSiteUrl(url)) {
            when (val access = pageAccess(url)) {
                StreamPageAccess.Allowed -> return false
                is StreamPageAccess.Redirect -> {
                    // From a site page, go through its saved progress to keep the resume position.
                    if (isStreamSiteUrl(view?.url)) {
                        view?.evaluateJavascript(streamOpenPlayerScript(url, access.url, replace = false), null)
                    } else {
                        view?.loadUrl(access.url)
                    }
                    return true
                }
                StreamPageAccess.Blocked -> Unit
            }
        }
        if (BuildConfig.DEBUG) Log.d("NoFlixAdBlock", "blocked navigation to $url")
        return true
    }

    override fun onPageStarted(view: WebView?, url: String?, favicon: Bitmap?) {
        filter.performScript(view, url)
    }

    override fun onPageCommitVisible(view: WebView?, url: String?) {
        injectStreamPageStyle(view, url)
    }

    override fun onPageFinished(view: WebView?, url: String?) {
        injectStreamPageStyle(view, url)
        if (view != null && url != null) onPageLoaded(view, url)
    }

    override fun doUpdateVisitedHistory(view: WebView?, url: String?, isReload: Boolean) {
        if (view != null && url != null) onUrlChange(view, url)
    }

    // The renderer can die (a Chromium crash, or the system reclaiming its memory). Returning
    // false kills the whole app; returning true keeps it alive, but this WebView is unusable
    // from now on and must be removed and destroyed, which onRendererGone arranges.
    override fun onRenderProcessGone(view: WebView?, detail: RenderProcessGoneDetail?): Boolean {
        Log.w("NoFlixWebView", "renderer gone, crashed=${detail?.didCrash()}")
        view?.let(onRendererGone)
        return true
    }

    private fun injectStreamPageStyle(view: WebView?, url: String?) {
        if (isStreamSiteUrl(url)) view?.evaluateJavascript(STREAM_PAGE_SCRIPT, null)
    }
}

