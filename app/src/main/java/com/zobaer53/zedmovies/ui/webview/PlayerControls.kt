package com.zobaer53.zedmovies.ui.webview

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.ui.details.components.formatPlaybackTime
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SeekSeconds = 10
private const val AutoHideMillis = 3500L
private const val FlashMillis = 700L

private data class SeekFlash(val forward: Boolean, val total: Int, val id: Int)

/**
 * YouTube-style controls over the player: tap to show or hide them, double-tap the left or right
 * side to jump 10 s back or forward, double-tap the middle to play or pause, drag the bar to seek.
 * They only take over once a <video> was found in the page ([PlayerController.state] not null);
 * until then the site's own controls stay usable and only the back button is drawn.
 *
 * Battery: nothing runs while [hidden] (mini player); the page is asked for its state every
 * half second while the controls are on screen and every few seconds otherwise.
 */
@Composable
fun PlayerControls(
    controller: PlayerController,
    hidden: Boolean,
    onBack: () -> Unit,
    onPlayingChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    var state by remember { mutableStateOf<PlayerState?>(null) }
    var visible by remember { mutableStateOf(true) }
    var scrub by remember { mutableStateOf<Float?>(null) }
    var flash by remember { mutableStateOf<SeekFlash?>(null) }
    var interaction by remember { mutableIntStateOf(0) }
    val scope = rememberCoroutineScope()

    LaunchedEffect(hidden, visible) {
        if (hidden) return@LaunchedEffect
        while (true) {
            val latest = controller.state()
            state = latest
            if (latest != null) onPlayingChanged(latest.playing)
            delay(
                when {
                    latest == null -> 1000L
                    visible -> 500L
                    else -> 3000L
                }
            )
        }
    }

    val playing = state?.playing == true
    LaunchedEffect(visible, playing, scrub, interaction) {
        if (visible && playing && scrub == null && state != null) {
            delay(AutoHideMillis)
            visible = false
        }
    }
    LaunchedEffect(flash?.id) {
        if (flash != null) {
            delay(FlashMillis)
            flash = null
        }
    }

    fun seek(forward: Boolean) {
        val current = state ?: return
        val delta = if (forward) SeekSeconds else -SeekSeconds
        val previous = flash
        flash = SeekFlash(
            forward = forward,
            total = if (previous != null && previous.forward == forward) previous.total + SeekSeconds else SeekSeconds,
            id = (previous?.id ?: 0) + 1
        )
        state = current.copy(
            positionSeconds = (current.positionSeconds + delta).coerceIn(0.0, current.durationSeconds)
        )
        scope.launch { controller.seekBy(delta) }
    }

    fun togglePlay() {
        val current = state ?: return
        state = current.copy(playing = !current.playing)
        onPlayingChanged(!current.playing)
        interaction++
        scope.launch { controller.toggle() }
    }

    val current = state
    Box(modifier = modifier.fillMaxSize()) {
        if (current != null && !hidden) {
            // Catches every touch over the video, so taps never reach the page's own controls.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(Unit) {
                        detectTapGestures(
                            onTap = {
                                visible = !visible
                                interaction++
                            },
                            onDoubleTap = { offset ->
                                val third = size.width / 3f
                                when {
                                    offset.x < third -> seek(forward = false)
                                    offset.x > size.width - third -> seek(forward = true)
                                    else -> togglePlay()
                                }
                            }
                        )
                    }
            )
            AnimatedVisibility(
                visible = visible,
                enter = fadeIn(tween(180)),
                exit = fadeOut(tween(220))
            ) {
                ControlsLayer(
                    state = current,
                    scrub = scrub,
                    onScrub = {
                        scrub = it
                        interaction++
                    },
                    onScrubFinished = {
                        val target = (scrub ?: 0f) * current.durationSeconds.toFloat()
                        scrub = null
                        scope.launch { controller.seekTo(target.toDouble()) }
                    },
                    onTogglePlay = ::togglePlay,
                    onSeekBack = {
                        interaction++
                        seek(forward = false)
                    },
                    onSeekForward = {
                        interaction++
                        seek(forward = true)
                    }
                )
            }
            SeekFlashLabel(flash = flash)
        }
        AnimatedVisibility(
            visible = !hidden && (current == null || visible),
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
                    .background(Color.Black.copy(alpha = 0.55f))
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

@Composable
private fun ControlsLayer(
    state: PlayerState,
    scrub: Float?,
    onScrub: (Float) -> Unit,
    onScrubFinished: () -> Unit,
    onTogglePlay: () -> Unit,
    onSeekBack: () -> Unit,
    onSeekForward: () -> Unit
) {
    val duration = state.durationSeconds
    val fraction = scrub ?: (state.positionSeconds / duration).toFloat().coerceIn(0f, 1f)
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(Color.Black.copy(alpha = 0.55f), Color.Black.copy(alpha = 0.25f), Color.Black.copy(alpha = 0.7f))
                )
            )
    ) {
        Row(
            modifier = Modifier.align(Alignment.Center),
            horizontalArrangement = Arrangement.spacedBy(44.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SeekButton(forward = false, onClick = onSeekBack)
            Box(
                modifier = Modifier
                    .size(72.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(onClick = onTogglePlay),
                contentAlignment = Alignment.Center
            ) {
                if (state.buffering) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(44.dp),
                        color = Color.White,
                        strokeWidth = 3.dp
                    )
                } else {
                    Icon(
                        painter = painterResource(id = if (state.playing) R.drawable.ic_pause else R.drawable.ic_play),
                        contentDescription = stringResource(
                            id = if (state.playing) R.string.player_pause else R.string.player_play
                        ),
                        tint = Color.White,
                        modifier = Modifier.size(44.dp)
                    )
                }
            }
            SeekButton(forward = true, onClick = onSeekForward)
        }
        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .safeDrawingPadding()
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 6.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = formatPlaybackTime(fraction * duration),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 8.dp),
                    value = fraction,
                    onValueChange = onScrub,
                    onValueChangeFinished = onScrubFinished,
                    colors = SliderDefaults.colors(
                        thumbColor = zedMoviesTheme.colors.accent,
                        activeTrackColor = zedMoviesTheme.colors.accent,
                        inactiveTrackColor = Color.White.copy(alpha = 0.3f)
                    )
                )
                Text(
                    text = formatPlaybackTime(duration),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
private fun SeekButton(forward: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(52.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = if (forward) R.drawable.ic_forward else R.drawable.ic_replay),
            contentDescription = stringResource(
                id = if (forward) R.string.player_forward_10 else R.string.player_back_10
            ),
            tint = Color.White,
            modifier = Modifier.size(40.dp)
        )
        Text(
            text = SeekSeconds.toString(),
            color = Color.White,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}

@Composable
private fun SeekFlashLabel(flash: SeekFlash?) {
    Box(modifier = Modifier.fillMaxSize()) {
        AnimatedVisibility(
            visible = flash != null,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.8f),
            exit = fadeOut(tween(200)) + scaleOut(targetScale = 0.9f),
            modifier = Modifier.align(if (flash?.forward == false) Alignment.CenterStart else Alignment.CenterEnd)
        ) {
            val shown = flash
            Box(
                modifier = Modifier
                    .padding(horizontal = 56.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.55f))
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                contentAlignment = Alignment.Center
            ) {
                if (shown != null) {
                    Text(
                        text = stringResource(
                            id = if (shown.forward) R.string.player_seek_forward else R.string.player_seek_back,
                            shown.total
                        ),
                        color = Color.White,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}
