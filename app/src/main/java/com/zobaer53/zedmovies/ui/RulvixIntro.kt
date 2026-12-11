package com.zobaer53.zedmovies.ui

import android.media.MediaPlayer
import android.net.Uri
import android.widget.VideoView
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import com.zobaer53.zedmovies.R

/**
 * Pembuka Rulvix+: huruf R digambar lewat garis, teks "ulvix" muncul lalu masuk lagi, tanda + digambar,
 * ditutup zoom ala Netflix. Isinya video (res/raw/rulvix_intro.mp4, 9:16, 60 fps, tanpa suara) yang
 * dirender dari skrip animasi, jadi hasilnya sama persis di semua HP. Ketuk layar buat lewati.
 * Digambar di atas app biar app bisa loading di belakangnya.
 */
@Composable
fun RulvixIntro(onFinished: () -> Unit) {
    val view = LocalView.current
    // Light status/nav icons over the black intro, then put back whatever the app had chosen.
    DisposableEffect(view) {
        val window = view.context.findWindow()
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        val prevStatus = controller?.isAppearanceLightStatusBars
        val prevNav = controller?.isAppearanceLightNavigationBars
        controller?.isAppearanceLightStatusBars = false
        controller?.isAppearanceLightNavigationBars = false
        onDispose {
            if (controller != null && prevStatus != null && prevNav != null) {
                controller.isAppearanceLightStatusBars = prevStatus
                controller.isAppearanceLightNavigationBars = prevNav
            }
        }
    }

    // videoDone: video selesai, dilewati, atau gagal diputar (apa pun, lanjut ke app).
    var videoDone by remember { mutableStateOf(false) }
    // playing: gambar pertama sudah tampil. Sebelum itu ditutup hitam biar gak ada kilatan warna window.
    var playing by remember { mutableStateOf(false) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(videoDone) {
        if (videoDone) {
            // Video diakhiri hitam, jadi cukup memudarkan lapisan hitam ini buat nampilin app.
            overlayAlpha.animateTo(0f, tween(350, easing = LinearEasing))
            onFinished()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(overlayAlpha.value)
            .background(Color.Black),
        contentAlignment = Alignment.Center
    ) {
        // Video dicabut dulu sebelum memudar (SurfaceView gak ikut transparan kalau induknya di-alpha).
        if (!videoDone) {
            AndroidView(
                modifier = Modifier.aspectRatio(9f / 16f),
                factory = { ctx ->
                    VideoView(ctx).apply {
                        // Jangan rebut audio focus: musik user tetap jalan.
                        setAudioFocusRequest(android.media.AudioManager.AUDIOFOCUS_NONE)
                        val musicOn = (ctx.getSystemService(android.content.Context.AUDIO_SERVICE) as android.media.AudioManager).isMusicActive
                        setVideoURI(Uri.parse("android.resource://${ctx.packageName}/${R.raw.rulvix_intro}"))
                        setOnPreparedListener { mp ->
                            mp.isLooping = false
                            if (musicOn) mp.setVolume(0f, 0f)
                            start()
                        }
                        setOnInfoListener { _, what, _ ->
                            if (what == MediaPlayer.MEDIA_INFO_VIDEO_RENDERING_START) playing = true
                            false
                        }
                        setOnCompletionListener { videoDone = true }
                        setOnErrorListener { _, _, _ ->
                            videoDone = true
                            true
                        }
                    }
                }
            )
            if (!playing) Box(Modifier.fillMaxSize().background(Color.Black))
        }
        // Lapisan sentuh paling atas: ketuk di mana saja = lewati. Juga nahan sentuhan ke app di bawahnya.
        Box(
            Modifier
                .fillMaxSize()
                .pointerInput(Unit) { detectTapGestures { videoDone = true } }
        )
    }
}

private tailrec fun android.content.Context.findWindow(): android.view.Window? = when (this) {
    is android.app.Activity -> window
    is android.content.ContextWrapper -> baseContext.findWindow()
    else -> null
}
