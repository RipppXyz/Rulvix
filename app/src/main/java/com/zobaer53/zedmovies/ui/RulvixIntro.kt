package com.zobaer53.zedmovies.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import com.zobaer53.zedmovies.R
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.launch

private val IntroRed = Color(0xFFFF1A1A)

/**
 * Netflix-style opening: the logo fades in from black while a red glow swells behind it,
 * holds for a beat, then zooms toward the viewer and dissolves into the app.
 * Total length is about 2.6 s. Draw it on top of the app so the app can load underneath.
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

    val logoAlpha = remember { Animatable(0f) }
    val logoScale = remember { Animatable(0.72f) }
    val glow = remember { Animatable(0f) }
    val overlayAlpha = remember { Animatable(1f) }

    LaunchedEffect(Unit) {
        coroutineScope {
            // 0 - 0.9 s: fade in and settle
            launch { logoAlpha.animateTo(1f, tween(700, easing = LinearEasing)) }
            launch { logoScale.animateTo(1f, tween(1100, easing = FastOutSlowInEasing)) }
            launch { glow.animateTo(1f, tween(1300, easing = FastOutSlowInEasing)) }
        }
        // hold, then zoom through the logo while everything fades out
        kotlinx.coroutines.delay(350)
        coroutineScope {
            launch { logoScale.animateTo(7f, tween(750, easing = CubicBezierEasing(0.6f, 0f, 0.9f, 0.4f))) }
            launch { logoAlpha.animateTo(0f, tween(600, delayMillis = 150, easing = LinearEasing)) }
            launch { glow.animateTo(0f, tween(700, easing = LinearEasing)) }
            launch { overlayAlpha.animateTo(0f, tween(450, delayMillis = 300, easing = LinearEasing)) }
        }
        onFinished()
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .alpha(overlayAlpha.value)
            .background(Color.Black)
            // swallow touches so the app underneath can't be tapped during the intro
            .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } },
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val radius = size.minDimension * (0.35f + 0.35f * glow.value)
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        IntroRed.copy(alpha = 0.45f * glow.value),
                        IntroRed.copy(alpha = 0.12f * glow.value),
                        Color.Transparent
                    ),
                    center = Offset(size.width / 2f, size.height / 2f),
                    radius = radius
                ),
                radius = radius,
                center = Offset(size.width / 2f, size.height / 2f)
            )
        }
        Image(
            painter = painterResource(R.drawable.rulvix_logo),
            contentDescription = null,
            modifier = Modifier
                .size(190.dp)
                .scale(logoScale.value)
                .alpha(logoAlpha.value)
        )
    }
}

private tailrec fun android.content.Context.findWindow(): android.view.Window? = when (this) {
    is android.app.Activity -> window
    is android.content.ContextWrapper -> baseContext.findWindow()
    else -> null
}
