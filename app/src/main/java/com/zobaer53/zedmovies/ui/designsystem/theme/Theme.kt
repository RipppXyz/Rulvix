

package com.zobaer53.zedmovies.ui.designsystem.theme

import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.ui.graphics.Color

@Composable
fun zedMoviesTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    val amoled = darkTheme && ThemeSettings.amoled
    MaterialTheme(
        colorScheme = when {
            amoled -> AmoledColorScheme
            darkTheme -> DarkColorScheme
            else -> LightColorScheme
        },
        shapes = Shapes,
        typography = Typography
    ) { ProvidezedMoviesThemeDependencies(amoled = amoled, content = content) }
}

@Composable
private fun ProvidezedMoviesThemeDependencies(
    amoled: Boolean,
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    CompositionLocalProvider(
        LocalzedMoviesColors provides when {
            amoled -> AmoledzedMoviesColors
            darkTheme -> DarkzedMoviesColors
            else -> LightzedMoviesColors
        }.let { base ->
            // Liquid glass: permukaan (kartu, chip, kolom cari) jadi tint bening, bukan warna solid.
            if (ThemeSettings.liquidGlass) {
                base.copy(
                    primaryVariant = if (darkTheme) Color.White.copy(alpha = 0.06f) else Color.Black.copy(alpha = 0.05f)
                )
            } else {
                base
            }
        },
        LocalzedMoviesShapes provides zedMoviesShapes(),
        LocalzedMoviesTypography provides zedMoviesTypography(),
        LocalzedMoviesSpacing provides zedMoviesSpacing()
    ) { ProvideMaterialThemeDependencies(content = content) }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ProvideMaterialThemeDependencies(content: @Composable () -> Unit) {
    CompositionLocalProvider(
        LocalIndication provides rememberzedMoviesRipple(),
        LocalRippleConfiguration provides zedMoviesRippleConfiguration()
    ) {
        ProvideTextStyle(value = zedMoviesTheme.typography.regular.h4, content = content)
    }
}

object zedMoviesTheme {
    val colors: zedMoviesColors
        @Composable
        @ReadOnlyComposable
        get() = LocalzedMoviesColors.current

    val shapes: zedMoviesShapes
        @Composable
        @ReadOnlyComposable
        get() = LocalzedMoviesShapes.current

    val typography: zedMoviesTypography
        @Composable
        @ReadOnlyComposable
        get() = LocalzedMoviesTypography.current

    val spacing: zedMoviesSpacing
        @Composable
        @ReadOnlyComposable
        get() = LocalzedMoviesSpacing.current
}
