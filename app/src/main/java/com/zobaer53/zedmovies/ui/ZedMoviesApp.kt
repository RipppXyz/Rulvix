
package com.zobaer53.zedmovies.ui

import androidx.lifecycle.compose.currentStateAsState
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.Lifecycle
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.toIntSize
import com.zobaer53.zedmovies.ui.component.LocalBottomBarPadding
import com.zobaer53.zedmovies.ui.designsystem.theme.ThemeSettings
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesSnackbarHost
import com.zobaer53.zedmovies.ui.designsystem.component.LocalSnackbarHostState
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.navigation.ZedMoviesNavHost
import com.zobaer53.zedmovies.ui.component.zedMoviesBottomBar

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Suppress("ModifierMissing")
@Composable
fun zedMoviesApp(appState: zedMoviesAppState = rememberzedMoviesAppState()) {
    zedMoviesTheme {
        val systemBarsColor = zedMoviesTheme.colors.primary
        LaunchedEffect(systemBarsColor) { appState.setSystemBarsColor(systemBarsColor) }

        CompositionLocalProvider(
            LocalSnackbarHostState provides appState.snackbarHostState
        ) {
            var barHeightPx by remember { mutableIntStateOf(0) }
            var contentOrigin by remember { mutableStateOf(Offset.Zero) }
            val density = LocalDensity.current
            val barPadding = if (appState.shouldShowBottomBar) with(density) { barHeightPx.toDp() } else 0.dp
            val glassLayer = rememberGraphicsLayer()
            // Kaca (rekam konten + blur + shader) cuma jalan selama layar ini benar-benar tampil. Pemutar film/
            // Live adalah Activity terpisah, jadi layar ini berhenti (STOPPED) dan rekamannya mati otomatis
            // (hemat baterai). Begitu balik (termasuk dari mini player/PiP), RESUMED lagi dan kaca nyala lagi.
            val lifecycleState by LocalLifecycleOwner.current.lifecycle.currentStateAsState()
            val glass = ThemeSettings.liquidGlass && lifecycleState.isAtLeast(Lifecycle.State.RESUMED)
            Scaffold(
                snackbarHost = {
                    zedMoviesSnackbarHost(
                        modifier = Modifier
                            .padding(bottom = barPadding)
                            .windowInsetsPadding(
                                if (appState.shouldShowBottomBar) {
                                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)
                                } else {
                                    WindowInsets.safeDrawing
                                }
                            ),
                        snackbarHostState = appState.snackbarHostState
                    )
                },
                contentWindowInsets = WindowInsets(
                    left = 0.dp,
                    top = 0.dp,
                    right = 0.dp,
                    bottom = 0.dp
                )
            ) { innerPadding ->
                // Tab bawah MENUMPUK di atas konten (bukan lagi jatah layout Scaffold), supaya melayang
                // dan konten bisa lewat di belakang kaca. Layar tingkat atas nambah padding bawah sendiri
                // lewat LocalBottomBarPadding.
                Box(
                    modifier = Modifier
                        .padding(paddingValues = innerPadding)
                        .consumeWindowInsets(paddingValues = innerPadding)
                ) {
                    CompositionLocalProvider(LocalBottomBarPadding provides barPadding) {
                        ZedMoviesNavHost(
                            modifier = Modifier
                                .fillMaxSize()
                                .onGloballyPositioned { contentOrigin = it.positionInRoot() }
                                .then(
                                    if (glass) {
                                        // Rekam konten ke layer supaya tab bawah bisa meminjamnya buat kaca.
                                        Modifier.drawWithContent {
                                            glassLayer.record(this, layoutDirection, size.toIntSize()) {
                                                this@drawWithContent.drawContent()
                                            }
                                            drawLayer(glassLayer)
                                        }
                                    } else {
                                        Modifier
                                    }
                                ),
                            navController = appState.navController,
                            startDestination = appState.startDestination,
                            onNavigateToDestination = appState::navigate,
                            onBackClick = appState::onBackClick,
                            onShowMessage = { message -> appState.showMessage(message) },
                            onSetSystemBarsColorTransparent = { appState.setSystemBarsColor(Color.Transparent) },
                            onResetSystemBarsColor = { appState.setSystemBarsColor(systemBarsColor) }
                        )
                    }
                    AnimatedVisibility(
                        visible = appState.shouldShowBottomBar,
                        enter = BottomBarEnterTransition,
                        exit = BottomBarExitTransition,
                        modifier = Modifier.align(Alignment.BottomCenter)
                    ) {
                        zedMoviesBottomBar(
                            destinations = appState.topLevelDestinations,
                            currentDestination = appState.currentTopLevelDestination,
                            onNavigateToDestination = appState::navigate,
                            backdrop = if (glass) glassLayer else null,
                            contentOrigin = contentOrigin,
                            onHeightChanged = { barHeightPx = it }
                        )
                    }
                }
            }
        }
    }
}

private val BottomBarEnterTransition = fadeIn() + expandVertically(expandFrom = Alignment.Top)
private val BottomBarExitTransition = shrinkVertically(shrinkTowards = Alignment.Top) + fadeOut()
