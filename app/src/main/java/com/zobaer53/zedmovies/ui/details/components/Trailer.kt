package com.zobaer53.zedmovies.ui.details.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.pierfrancescosoffritti.androidyoutubeplayer.core.player.utils.loadOrCueVideo
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesIcon
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.ui.trailer.TrailerActivity

/** Opens the YouTube trailer; styled like the Play chip ([RatingItem][com.zobaer53.zedmovies.ui.smallcomponent.RatingItem]). */
@Composable
internal fun TrailerItem(
    trailerKey: String,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    // Not Card(onClick): that enforces a 48dp touch target and would sit taller than the Play chip.
    Card(
        modifier = modifier
            .clip(zedMoviesTheme.shapes.small)
            .clickable { context.startActivity(TrailerActivity.intent(context, trailerKey)) },
        shape = zedMoviesTheme.shapes.small,
        colors = CardDefaults.cardColors(
            containerColor = zedMoviesTheme.colors.mediaScrim,
            contentColor = zedMoviesTheme.colors.textOnMedia
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(
                    horizontal = zedMoviesTheme.spacing.small,
                    vertical = 12.dp
                ),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            zedMoviesIcon(
                modifier = Modifier.size(22.dp),
                iconResourceId = R.drawable.ic_film,
                contentDescription = null
            )
            Spacer(modifier = Modifier.width(zedMoviesTheme.spacing.extraSmall))
            Text(
                text = stringResource(id = R.string.trailer),
                style = zedMoviesTheme.typography.semiBold.h5
            )
        }
    }
}

private val TrailerIconSize = 16.dp

/**
 * Trailer yang nyatu di bagian atas halaman detail, ala Netflix: 16:9, otomatis jalan tanpa suara, ada tombol
 * suara di pojok kanan bawah. Selama belum jalan (atau kalau trailer nggak ada / gagal) yang tampil gambar backdrop.
 */
@Composable
internal fun InlineTrailer(
    trailerKey: String?,
    imageUrl: String?,
    title: String,
    modifier: Modifier = Modifier
) {
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
    var muted by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }
    var failed by androidx.compose.runtime.remember(trailerKey) { androidx.compose.runtime.mutableStateOf(false) }
    var playing by androidx.compose.runtime.remember(trailerKey) { androidx.compose.runtime.mutableStateOf(false) }
    var player by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf<com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer?>(null) }

    androidx.compose.foundation.layout.Box(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clipToBounds()
            .background(androidx.compose.ui.graphics.Color.Black)
    ) {
        com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesNetworkImage(
            modifier = Modifier.fillMaxSize(),
            model = imageUrl,
            contentDescription = title
        )
        if (trailerKey != null && !failed) {
            androidx.compose.ui.viewinterop.AndroidView(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        scaleX = 1.22f
                        scaleY = 1.22f
                    }
                    .alpha(if (playing) 1f else 0f),
                factory = { ctx ->
                    com.pierfrancescosoffritti.androidyoutubeplayer.core.player.views.YouTubePlayerView(ctx).apply {
                        enableAutomaticInitialization = false
                        lifecycleOwner.lifecycle.addObserver(this)
                        initialize(
                            object : com.pierfrancescosoffritti.androidyoutubeplayer.core.player.listeners.AbstractYouTubePlayerListener() {
                                override fun onReady(youTubePlayer: com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer) {
                                    player = youTubePlayer
                                    youTubePlayer.loadOrCueVideo(lifecycleOwner.lifecycle, trailerKey, 0f)
                                    youTubePlayer.mute()
                                }

                                override fun onStateChange(
                                    youTubePlayer: com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer,
                                    state: com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerState
                                ) {
                                    when (state) {
                                        com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerState.PLAYING -> playing = true
                                        com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerState.ENDED -> {
                                            youTubePlayer.seekTo(0f)
                                            youTubePlayer.play()
                                        }
                                        else -> Unit
                                    }
                                }

                                override fun onError(
                                    youTubePlayer: com.pierfrancescosoffritti.androidyoutubeplayer.core.player.YouTubePlayer,
                                    error: com.pierfrancescosoffritti.androidyoutubeplayer.core.player.PlayerConstants.PlayerError
                                ) {
                                    failed = true
                                }
                            },
                            com.pierfrancescosoffritti.androidyoutubeplayer.core.player.options.IFramePlayerOptions.Builder(ctx)
                                .controls(0)
                                .fullscreen(0)
                                .rel(0)
                                .ivLoadPolicy(3)
                                .ccLoadPolicy(0)
                                .build()
                        )
                    }
                },
                onRelease = { it.release() }
            )
            // Lapisan transparan: sentuhan nggak masuk ke WebView, jadi halaman tetap enak di-scroll.
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .fillMaxSize()
                    .clickable(
                        interactionSource = androidx.compose.runtime.remember { androidx.compose.foundation.interaction.MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            )
            androidx.compose.foundation.layout.Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .aspectRatio(16f / 4f)
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            listOf(androidx.compose.ui.graphics.Color.Transparent, zedMoviesTheme.colors.primary)
                        )
                    )
            )
            if (playing) {
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(12.dp)
                        .size(34.dp)
                        .clip(androidx.compose.foundation.shape.CircleShape)
                        .background(androidx.compose.ui.graphics.Color.Black.copy(alpha = 0.6f))
                        .clickable {
                            val p = player
                            if (p != null) {
                                if (muted) p.unMute() else p.mute()
                                muted = !muted
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.material3.Icon(
                        painter = androidx.compose.ui.res.painterResource(
                            id = if (muted) R.drawable.ic_volume_off else R.drawable.ic_volume_up
                        ),
                        contentDescription = stringResource(id = if (muted) R.string.unmute else R.string.mute),
                        tint = androidx.compose.ui.graphics.Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}
