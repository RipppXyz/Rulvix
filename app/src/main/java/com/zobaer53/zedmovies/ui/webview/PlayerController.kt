package com.zobaer53.zedmovies.ui.webview

import android.webkit.WebView
import kotlinx.coroutines.suspendCancellableCoroutine
import org.json.JSONObject
import org.json.JSONTokener
import kotlin.coroutines.resume

/** What the page's <video> is doing right now. */
data class PlayerState(
    val playing: Boolean,
    val positionSeconds: Double,
    val durationSeconds: Double,
    val buffering: Boolean
)

/**
 * Reads and drives the page's <video> element from the app's own controls. It finds the video in
 * the page or in a same-origin frame; when there is none, [state] is null and the app leaves the
 * site's own controls alone. Call every method on the main thread.
 */
class PlayerController {
    var webView: WebView? = null

    suspend fun state(): PlayerState? {
        val raw = eval(
            "(function(){$FIND var v=nfxFind(document);" +
                "if(!v||!isFinite(v.duration)||v.duration<=0)return null;" +
                "return JSON.stringify({p:!v.paused&&!v.ended,t:v.currentTime,d:v.duration," +
                "w:(!v.paused&&v.readyState<3)});})()"
        ) ?: return null
        return try {
            val json = JSONObject(JSONTokener(raw).nextValue() as? String ?: return null)
            PlayerState(
                playing = json.getBoolean("p"),
                positionSeconds = json.getDouble("t"),
                durationSeconds = json.getDouble("d"),
                buffering = json.getBoolean("w")
            )
        } catch (e: Exception) {
            null
        }
    }

    suspend fun play() = command("v.play&&v.play().catch(function(){});")

    suspend fun pause() = command("v.pause();")

    suspend fun toggle() = command("if(v.paused){v.play().catch(function(){});}else{v.pause();}")

    suspend fun seekBy(seconds: Int) = command(
        "v.currentTime=Math.min(Math.max(0,v.currentTime+($seconds)),v.duration||v.currentTime);"
    )

    suspend fun seekTo(seconds: Double) = command(
        "v.currentTime=Math.min(Math.max(0,$seconds),v.duration||$seconds);"
    )

    private suspend fun command(body: String) {
        eval("(function(){$FIND var v=nfxFind(document);if(!v)return null;$body return 'ok';})()")
    }

    private suspend fun eval(script: String): String? = suspendCancellableCoroutine { cont ->
        val view = webView
        if (view == null) {
            cont.resume(null)
        } else {
            view.evaluateJavascript(script) { result ->
                if (cont.isActive) cont.resume(result?.takeIf { it != "null" })
            }
        }
    }

    private companion object {
        const val FIND =
            "function nfxFind(d){var v=d.querySelector('video');if(v)return v;" +
                "var f=d.querySelectorAll('iframe');" +
                "for(var i=0;i<f.length;i++){try{var x=nfxFind(f[i].contentDocument);if(x)return x;}catch(e){}}" +
                "return null;}"
    }
}
