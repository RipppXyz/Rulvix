
package com.zobaer53.zedmovies.ui.designsystem.theme

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color

// Rulvix palette, taken from the logo: near-black surfaces with a red tint and a vivid red accent.
// Light accent is darkened to #C4001A so it reads as text on the light background (6:1);
// dark accent is the logo's bright red, lightened a touch to #FF3B3B for the same reason on black.
private val LightPrimary = Color(0xFFFFF7F6)
private val LightPrimaryVariant = Color(0xFFF9E8E7)
private val LightAccent = Color(0xFFC4001A)
private val LightAccentContainer = Color(0xFFFFD9D6)
private val LightSecondary = Color(0xFF9E420D)
private val LightSecondaryVariant = Color(0xFFFFB020)
private val LightError = Color(0xFF8C1D18)
private val LightTextPrimary = Color(0xFF1F1213)
private val LightTextPrimaryVariant = Color(0xFF3A2628)
private val LightTextSecondary = Color(0xFF6B5658)

private val DarkPrimary = Color(0xFF000000)
private val DarkPrimaryVariant = Color(0xFF262626)
private val DarkAccent = Color(0xFFE50914)
private val DarkAccentContainer = Color(0xFF3A3A3A)
private val DarkSecondary = Color(0xFFFFB27A)
private val DarkSecondaryVariant = Color(0xFFFFB020)
private val DarkError = Color(0xFFFFB4A8)
private val DarkTextPrimary = Color(0xFFFFFFFF)
private val DarkTextPrimaryVariant = Color(0xFFE5E5E5)
private val DarkTextSecondary = Color(0xFFB3B3B3)

/** Behind chips drawn on posters and backdrops, whatever the theme. */
private val MediaScrim = Color(0x99000000)
private val TextOnMedia = Color(0xFFFFFBFF)
private val TextOnMediaVariant = Color(0xFFEBEBEF)

internal val LightColorScheme = lightColorScheme(
    primary = LightPrimary,
    secondary = LightPrimaryVariant,
    background = LightPrimary,
    surface = LightPrimary
)

internal val DarkColorScheme = darkColorScheme(
    primary = DarkPrimary,
    secondary = DarkPrimaryVariant,
    background = DarkPrimary,
    surface = DarkPrimary
)

@Immutable
data class zedMoviesColors(
    val default: Color = Color.Unspecified,
    val primary: Color,
    val primaryVariant: Color,
    val accent: Color,
    /** A tinted surface for selected states, such as the bottom bar's current tab. */
    val accentContainer: Color,
    val secondary: Color,
    /** Gold, for ratings; drawn on [mediaScrim]. */
    val secondaryVariant: Color,
    val error: Color,
    val textPrimary: Color,
    val textPrimaryVariant: Color,
    val textSecondary: Color,
    val textOnMedia: Color,
    val textOnMediaVariant: Color,
    val mediaScrim: Color = MediaScrim
)

internal val LightzedMoviesColors = zedMoviesColors(
    primary = LightPrimary,
    primaryVariant = LightPrimaryVariant,
    accent = LightAccent,
    accentContainer = LightAccentContainer,
    secondary = LightSecondary,
    secondaryVariant = LightSecondaryVariant,
    error = LightError,
    textPrimary = LightTextPrimary,
    textPrimaryVariant = LightTextPrimaryVariant,
    textSecondary = LightTextSecondary,
    textOnMedia = TextOnMedia,
    textOnMediaVariant = TextOnMediaVariant
)

internal val DarkzedMoviesColors = zedMoviesColors(
    primary = DarkPrimary,
    primaryVariant = DarkPrimaryVariant,
    accent = DarkAccent,
    accentContainer = DarkAccentContainer,
    secondary = DarkSecondary,
    secondaryVariant = DarkSecondaryVariant,
    error = DarkError,
    textPrimary = DarkTextPrimary,
    textPrimaryVariant = DarkTextPrimaryVariant,
    textSecondary = DarkTextSecondary,
    textOnMedia = TextOnMedia,
    textOnMediaVariant = TextOnMediaVariant
)

internal val LocalzedMoviesColors = staticCompositionLocalOf<zedMoviesColors> {
    error(LocalzedMoviesColorsErrorMessage)
}

private const val LocalzedMoviesColorsErrorMessage = "No zedMoviesColors provided."

/** Mode AMOLED: latar hitam pekat (piksel mati di layar AMOLED), kartu sedikit di atas hitam. */
internal val AmoledColorScheme = darkColorScheme(
    primary = Color.Black,
    secondary = Color(0xFF141414),
    background = Color.Black,
    surface = Color.Black
)

internal val AmoledzedMoviesColors get() = DarkzedMoviesColors.copy(
    primary = Color.Black,
    primaryVariant = Color(0xFF141414)
)
