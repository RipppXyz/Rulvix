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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.zobaer53.zedmovies.R
import kotlin.math.roundToInt
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

private const val SeekSeconds = 10
private const val FlashMillis = 700L
private const val SeekDebounceMillis = 250L
private const val ZoneWidthFraction = 0.3f
private const val ZoneHeightFraction = 0.5f
private const val PollFoundMillis = 4000L
private const val PollMissingMillis = 3000L

private data class SeekFlash(val forward: Boolean, val total: Int, val id: Int)

/**
 * Extras drawn over the site's own player; the site's controls (play/pause, progress bar,
 * subtitles, quality, full screen) keep working because this layer does NOT cover the video:
 * - the back button (top left) is always there;
 * - once a <video> is found in the page (same-origin frame), the left and right side strips in the
 *   middle of the screen turn double-tap into -10 s / +10 s. A single tap there is passed on to
 *   the page so it still shows its controls. The centre, the top and the bottom edge (where the
 *   site's control bar sits) are never touched by this layer.
 * - when no <video> can be reached (e.g. a cross-origin frame) only the back button is drawn and
 *   the site handles every touch itself.
 *
 * Battery: the page is asked for its state only every few seconds, only while the screen is
 * resumed and the player is not the mini window. Rapid double-taps are merged into one seek.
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
    var videoFound by remember { mutableStateOf(false) }
    var flash by remember { mutableStateOf<SeekFlash?>(null) }
    var rootSize by remember { mutableStateOf(IntSize.Zero) }
    var pendingDelta by remember { mutableIntStateOf(0) }
    var seekJob by remember { mutableStateOf<Job?>(null) }
    val scope = rememberCoroutineScope()
    val currentOnPlayingChanged by rememberUpdatedState(onPlayingChanged)

    LaunchedEffect(hidden, lifecycleOwner) {
        if (hidden) return@LaunchedEffect
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (true) {
                val latest = controller.state()
                videoFound = latest != null
                if (latest != null) currentOnPlayingChanged(latest.playing)
                delay(if (latest == null) PollMissingMillis else PollFoundMillis)
            }
        }
    }

    LaunchedEffect(flash?.id) {
        if (flash != null) {
            delay(FlashMillis)
            flash = null
        }
    }

    fun seek(forward: Boolean) {
        val previous = flash
        flash = SeekFlash(
            forward = forward,
            total = if (previous != null && previous.forward == forward) previous.total + SeekSeconds else SeekSeconds,
            id = (previous?.id ?: 0) + 1
        )
        pendingDelta += if (forward) SeekSeconds else -SeekSeconds
        // Taps in quick succession become one seek, so the video isn't asked to reload per tap.
        seekJob?.cancel()
        seekJob = scope.launch {
            delay(SeekDebounceMillis)
            val amount = pendingDelta
            pendingDelta = 0
            if (amount != 0) controller.seekBy(amount)
        }
    }

    // A single tap: keep seeking while the "+10" label is still on screen (like YouTube),
    // otherwise hand the tap to the page so its own controls appear.
    fun tap(forward: Boolean, x: Float, y: Float) {
        if (flash?.forward == forward) seek(forward) else controller.tap(x, y)
    }

    val zoneWidth = (rootSize.width * ZoneWidthFraction).roundToInt()
    val zoneOriginY = (rootSize.height - (rootSize.height * ZoneHeightFraction).roundToInt()) / 2f

    Box(modifier = modifier.fillMaxSize().onSizeChanged { rootSize = it }) {
        if (videoFound && !hidden && rootSize.width > 0) {
            SeekZone(
                alignment = Alignment.CenterStart,
                originX = 0f,
                originY = zoneOriginY,
                onDoubleTap = { seek(forward = false) },
                onTap = { x, y -> tap(forward = false, x = x, y = y) }
            )
            SeekZone(
                alignment = Alignment.CenterEnd,
                originX = (rootSize.width - zoneWidth).toFloat(),
                originY = zoneOriginY,
                onDoubleTap = { seek(forward = true) },
                onTap = { x, y -> tap(forward = true, x = x, y = y) }
            )
            SeekFlashLabel(flash = flash)
        }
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

/** An invisible touch strip; [originX]/[originY] is its top-left corner in screen pixels. */
@Composable
private fun BoxScope.SeekZone(
    alignment: Alignment,
    originX: Float,
    originY: Float,
    onDoubleTap: () -> Unit,
    onTap: (Float, Float) -> Unit
) {
    val currentDoubleTap by rememberUpdatedState(onDoubleTap)
    val currentTap by rememberUpdatedState(onTap)
    Box(
        modifier = Modifier
            .align(alignment)
            .fillMaxWidth(ZoneWidthFraction)
            .fillMaxHeight(ZoneHeightFraction)
            .pointerInput(originX, originY) {
                detectTapGestures(
                    onTap = { offset -> currentTap(offset.x + originX, offset.y + originY) },
                    onDoubleTap = { currentDoubleTap() }
                )
            }
    )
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
