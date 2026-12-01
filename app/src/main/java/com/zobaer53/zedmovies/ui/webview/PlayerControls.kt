package com.zobaer53.zedmovies.ui.webview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.zobaer53.zedmovies.R
import kotlinx.coroutines.delay

private const val PollFoundMillis = 5000L
private const val PollMissingMillis = 5000L

/**
 * Hanya tombol back kiri atas. Layer ini TIDAK menangkap sentuhan apa pun di atas video, jadi
 * semua kontrol dan menu situs (play/pause, progress, subtitle, server, kualitas) bekerja normal.
 *
 * Satu-satunya pekerjaan lain: tiap 5 dtk (hanya saat layar RESUMED dan bukan mini player)
 * bertanya ke halaman apakah video sedang diputar, supaya layar tidak mati saat menonton.
 */
@Composable
fun PlayerControls(
    controller: PlayerController,
    lifecycleOwner: LifecycleOwner,
    hidden: Boolean,
    onBack: () -> Unit,
    onPlayingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val currentOnPlayingChanged by rememberUpdatedState(onPlayingChanged)

    LaunchedEffect(hidden, lifecycleOwner) {
        if (hidden) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val latest = controller.state()
                if (latest != null) currentOnPlayingChanged(latest.playing)
                delay(if (latest == null) PollMissingMillis else PollFoundMillis)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = !hidden,
            enter = fadeIn(tween(180)),
            exit = fadeOut(tween(220)),
            modifier = Modifier.align(Alignment.TopStart)
        ) {
            Box(
                modifier = Modifier
                    .safeDrawingPadding()
                    .padding(start = 12.dp, top = 12.dp)
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_back),
                    contentDescription = stringResource(id = R.string.minimize_player),
                    tint = Color.White
                )
            }
        }
    }
}
