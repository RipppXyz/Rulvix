package com.zobaer53.zedmovies.ui.component

import com.kyant.backdrop.Backdrop
import com.kyant.backdrop.drawBackdrop
import com.kyant.backdrop.effects.blur
import com.kyant.backdrop.effects.lens
import com.kyant.backdrop.effects.vibrancy
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.navigation.TopLevelDestination
import com.zobaer53.zedmovies.ui.designsystem.theme.ThemeSettings
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import kotlin.math.abs
import kotlin.math.roundToInt

private val BarHeight = 66.dp
private val BarPad = 6.dp
private val LensHeight = 54.dp
private val LensPad = 20.dp

/** Nama tab yang pendek supaya nggak mepet di 5 tab (nama panjang tetap dipakai di tempat lain). */
private fun navLabel(d: TopLevelDestination): Int = when (d) {
    TopLevelDestination.Home -> R.string.nav_home
    TopLevelDestination.Klip -> R.string.nav_klip
    TopLevelDestination.Live -> R.string.nav_live
    TopLevelDestination.Search -> R.string.nav_search
    TopLevelDestination.Settings -> R.string.nav_settings
}

/**
 * Tab bawah MELAYANG ala Telegram: pil bulat, ngambang di atas konten (konten lewat di belakangnya),
 * jarak ke tepi layar, ikon + nama dengan ruang lega.
 *
 * Mode biasa: pil solid lebih terang dari latar, tab aktif dapat kapsul highlight.
 *
 * Mode liquid glass ([ThemeSettings.liquidGlass], butuh [backdrop] = rekaman konten di belakang bar):
 * - pil = kaca: konten di belakangnya diburamkan (blur asli di Android 12+; di bawahnya cuma tint),
 *   isian putih tipis, garis tepi memantul, tanpa glow;
 * - tekan atau geser: kapsul "lensa" membesar dan membesarkan isi di bawahnya, ngikutin jari
 *   (mantul/jelly), lepas = pindah ke tab terdekat, kayak iPhone.
 */
@Composable
fun zedMoviesBottomBar(
    destinations: Array<TopLevelDestination>,
    currentDestination: TopLevelDestination,
    onNavigateToDestination: (TopLevelDestination) -> Unit,
    modifier: Modifier = Modifier,
    backdrop: Backdrop? = null,
    onHeightChanged: (Int) -> Unit = {}
) {
    val glass = ThemeSettings.liquidGlass && backdrop != null
    val shape = RoundedCornerShape(percent = 50)
    val density = LocalDensity.current
    val n = destinations.size
    val padPx = with(density) { BarPad.toPx() }

    val haptic = LocalHapticFeedback.current
    var barWidth by remember { mutableIntStateOf(0) }
    var pressed by remember { mutableStateOf(false) }
    var fingerX by remember { mutableFloatStateOf(0f) }

    val itemW = if (barWidth > 0) (barWidth - 2 * padPx) / n else 0f
    val selIndex = destinations.indexOf(currentDestination).coerceAtLeast(0)
    val minX = padPx + itemW / 2f
    val maxX = barWidth - padPx - itemW / 2f
    val targetX = if (pressed && itemW > 0f) {
        fingerX.coerceIn(minX, maxX)
    } else {
        padPx + itemW * (selIndex + 0.5f)
    }
    val lensX by animateFloatAsState(
        targetValue = targetX,
        animationSpec = spring(dampingRatio = if (pressed) 0.85f else 0.62f, stiffness = if (pressed) 1200f else 420f),
        label = "lensX"
    )
    val lensScaleX by animateFloatAsState(
        targetValue = if (pressed) (if (glass) 1.5f else 1.06f) else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 420f),
        label = "lensScaleX"
    )
    val lensScaleY by animateFloatAsState(
        targetValue = if (pressed) (if (glass) 1.4f else 1.04f) else 1f,
        animationSpec = spring(dampingRatio = 0.5f, stiffness = 420f),
        label = "lensScaleY"
    )
    val activeIndex = if (pressed && itemW > 0f) {
        ((lensX - padPx) / itemW).toInt().coerceIn(0, n - 1)
    } else {
        selIndex
    }

    val page = zedMoviesTheme.colors.primary
    val solidColor = if (page.luminance() < 0.5f) {
        lerp(zedMoviesTheme.colors.primaryVariant, Color.White, 0.10f)
    } else {
        lerp(zedMoviesTheme.colors.primaryVariant, Color.Black, 0.04f)
    }
    // Kaca di atas halaman hitam pekat tadinya ikut hitam (blur hitam + putih 6%). Kasih tint abu supaya
    // pil kelihatan abu tembus pandang seperti navbar Netflix, konten tetap kelihatan di belakangnya.
    val glassTint = if (page.luminance() < 0.5f) {
        Color(0xFF5A5A5A).copy(alpha = 0.50f)
    } else {
        Color.White.copy(alpha = 0.50f)
    }
    val barHeightPx = with(density) { BarHeight.toPx() }
    val lensHeightPx = with(density) { LensHeight.toPx() }
    val lensPadPx = with(density) { LensPad.toPx() }

    Box(
        modifier = modifier
            .onSizeChanged { onHeightChanged(it.height) }
            .windowInsetsPadding(
                WindowInsets.systemBars.union(WindowInsets.displayCutout)
                    .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom)
            )
            .padding(start = 18.dp, end = 18.dp, top = 8.dp, bottom = 14.dp)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BarHeight)
                .onSizeChanged { barWidth = it.width }
                .pointerInput(n, barWidth, glass) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        pressed = true
                        fingerX = down.position.x
                        var last = down.position.x
                        // Getar singkat begitu tombol ditekan (mode kaca), dan "tik" tiap lewat batas tab.
                        if (glass) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        var lastIndex = if (itemW > 0f) ((last - padPx) / itemW).toInt().coerceIn(0, n - 1) else -1
                        do {
                            val event = awaitPointerEvent()
                            val change = event.changes.firstOrNull() ?: break
                            last = change.position.x
                            fingerX = last
                            if (glass && itemW > 0f) {
                                val idx = ((last - padPx) / itemW).toInt().coerceIn(0, n - 1)
                                if (idx != lastIndex) {
                                    lastIndex = idx
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                            }
                            change.consume()
                        } while (change.pressed)
                        pressed = false
                        if (itemW > 0f) {
                            val index = ((last - padPx) / itemW).toInt().coerceIn(0, n - 1)
                            onNavigateToDestination(destinations[index])
                        }
                    }
                }
        ) {
            // Badan pil.
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .shadow(
                        elevation = if (glass) 0.dp else 14.dp,
                        shape = shape,
                        ambientColor = Color.Black.copy(alpha = if (glass) 0.22f else 0.35f),
                        spotColor = Color.Black.copy(alpha = if (glass) 0.22f else 0.35f)
                    )
                    .then(
                        if (glass && backdrop != null) {
                            Modifier.drawBackdrop(
                                backdrop = backdrop,
                                shape = { shape },
                                effects = {
                                    vibrancy()
                                    blur(2.dp.toPx())
                                    lens(24.dp.toPx(), 32.dp.toPx())
                                },
                                onDrawSurface = { drawRect(glassTint) }
                            )
                        } else {
                            Modifier.clip(shape).background(solidColor)
                        }
                    )
                    .border(
                        BorderStroke(
                            1.dp,
                            if (glass) GlassBorderBrush else Brush.linearGradient(
                                listOf(
                                    zedMoviesTheme.colors.textSecondary.copy(alpha = 0.25f),
                                    zedMoviesTheme.colors.textSecondary.copy(alpha = 0.10f)
                                )
                            )
                        ),
                        shape
                    )
            )
            // Kapsul pilihan / lensa.
            if (itemW > 0f) {
                val boxW = with(density) { (itemW + 2 * lensPadPx).toDp() }
                val boxH = LensHeight + LensPad * 2
                val lensShape = RoundedCornerShape(percent = 50)
                Box(
                    modifier = Modifier
                        // Kapsul lensa lebih tinggi dari bar (ada ruang pinggir buat shader); tanpa ini
                        // ukurannya dipotong induk (66dp) dan kapsul jadi setengah.
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .offset {
                            IntOffset(
                                (lensX - itemW / 2f - lensPadPx).roundToInt(),
                                ((barHeightPx - lensHeightPx) / 2f - lensPadPx).roundToInt()
                            )
                        }
                        .size(width = boxW, height = boxH)
                        .padding(LensPad)
                        .then(
                            if (glass && backdrop != null) {
                                Modifier.drawBackdrop(
                                    backdrop = backdrop,
                                    shape = { lensShape },
                                    effects = {
                                        lens(14.dp.toPx(), 20.dp.toPx(), chromaticAberration = true)
                                    },
                                    layerBlock = {
                                        scaleX = lensScaleX
                                        scaleY = lensScaleY
                                    },
                                    onDrawSurface = { drawRect(Color.White.copy(alpha = 0.16f)) }
                                )
                            } else {
                                Modifier
                                    .graphicsLayer {
                                        scaleX = lensScaleX
                                        scaleY = lensScaleY
                                    }
                                    .clip(lensShape)
                                    .background(zedMoviesTheme.colors.accentContainer.copy(alpha = 0.6f))
                            }
                        )
                )
            }
            // Ikon + nama tiap tab (di atas lensa).
            Row(
                modifier = Modifier
                    .matchParentSize()
                    .padding(horizontal = BarPad),
                verticalAlignment = Alignment.CenterVertically
            ) {
                destinations.forEachIndexed { index, destination ->
                    val near = if (pressed && itemW > 0f) {
                        (1f - (abs(lensX - (padPx + itemW * (index + 0.5f))) / itemW)).coerceIn(0f, 1f)
                    } else if (index == selIndex) 1f else 0f
                    BottomBarItem(
                        destination = destination,
                        selected = index == activeIndex,
                        glass = glass,
                        boost = if (glass && pressed) near else 0f,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }
    }
}

@Composable
private fun BottomBarItem(
    destination: TopLevelDestination,
    selected: Boolean,
    glass: Boolean,
    boost: Float,
    modifier: Modifier = Modifier
) {
    val idle = if (glass) zedMoviesTheme.colors.textPrimary.copy(alpha = 0.78f) else zedMoviesTheme.colors.textSecondary
    val accent = zedMoviesTheme.colors.accent
    val animatedTint by animateColorAsState(
        targetValue = if (selected) accent else idle,
        animationSpec = tween(200),
        label = "tabTint"
    )
    // Mode kaca + lagi digeser: warna ikon ngikutin lensa, makin dekat makin merah.
    val tint = if (glass && boost > 0f) lerp(idle, accent, boost) else animatedTint
    val label = stringResource(id = navLabel(destination))
    Column(
        modifier = modifier
            .height(LensHeight)
            .graphicsLayer {
                val s = 1f + 0.32f * boost
                scaleX = s
                scaleY = s
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center
    ) {
        Icon(
            painter = painterResource(id = destination.iconResourceId),
            contentDescription = label,
            tint = tint,
            modifier = Modifier.size(26.dp)
        )
        Text(
            text = label,
            color = tint,
            // Ukuran + tinggi baris dipatok sendiri: tinggi baris bawaan memotong huruf.
            style = zedMoviesTheme.typography.medium.h6.copy(fontSize = 10.sp, lineHeight = 13.sp),
            maxLines = 1,
            softWrap = false,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(top = 4.dp)
        )
    }
}
