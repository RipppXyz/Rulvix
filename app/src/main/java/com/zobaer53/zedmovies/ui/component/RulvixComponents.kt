package com.zobaer53.zedmovies.ui.component

import androidx.annotation.StringRes
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.notification.ReleaseBadgeViewModel
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import kotlinx.coroutines.delay

/** Kilau yang bergeser pelan di atas kotak kosong (skeleton loading). */
fun Modifier.shimmer(): Modifier = composed {
    val transition = androidx.compose.animation.core.rememberInfiniteTransition(label = "shimmer")
    val x by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = androidx.compose.animation.core.infiniteRepeatable(
            androidx.compose.animation.core.tween(1300, easing = androidx.compose.animation.core.LinearEasing)
        ),
        label = "shimmerX"
    )
    drawBehind {
        val w = size.width
        val start = -w + 2f * w * x
        drawRect(
            Brush.linearGradient(
                colors = listOf(Color.Transparent, Color.White.copy(alpha = 0.09f), Color.Transparent),
                start = Offset(start, 0f),
                end = Offset(start + w, size.height)
            )
        )
    }
}

/** Soft red light bleeding in from the top-left corner, like in the mockups. */
fun Modifier.redGlow(color: Color): Modifier = drawBehind {
    drawRect(
        brush = Brush.radialGradient(
            colors = listOf(color.copy(alpha = 0.26f), Color.Transparent),
            center = Offset(-size.width * 0.05f, size.height * 0.10f),
            radius = size.width * 0.95f
        )
    )
}

/** Springy shrink while a finger is down; replaces the default ripple on posters and buttons. */
fun Modifier.pressScale(onClick: () -> Unit): Modifier = composed {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.95f else 1f,
        animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
        label = "pressScale"
    )
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .clickable(interactionSource = interactionSource, indication = null, onClick = onClick)
}

/** Fades, lifts and scales an item in when it first shows up, staggered by [index]. */
fun Modifier.appear(index: Int): Modifier = composed {
    if (index >= MaxStaggeredItems) return@composed this
    val progress = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        delay(index * StaggerMillis)
        progress.animateTo(1f, tween(durationMillis = 420, easing = FastOutSlowInEasing))
    }
    this.graphicsLayer {
        val p = progress.value
        alpha = p
        translationY = (1f - p) * 36f
        val s = 0.94f + 0.06f * p
        scaleX = s
        scaleY = s
    }
}

private const val MaxStaggeredItems = 9
private const val StaggerMillis = 45L

/** Dipasang NavHost: buka halaman Wish list. Dibaca header di semua tab (ikon love di samping lonceng). */
val LocalOpenWishlist = androidx.compose.runtime.staticCompositionLocalOf<() -> Unit> { {} }

/** Dipasang NavHost: buka halaman detail judul lain (dipakai tab "More Like This" di halaman detail). */
val LocalMediaClick =
    androidx.compose.runtime.staticCompositionLocalOf<(com.zobaer53.zedmovies.data.model.MediaType.Details) -> Unit> { {} }

/** Header ala Netflix: logo di kiri, judul halaman tebal, lalu ikon My List (love) dan lonceng. */
@Composable
fun RulvixHeader(
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit,
    modifier: Modifier = Modifier,
    title: String = "",
    badgeViewModel: ReleaseBadgeViewModel = hiltViewModel()
) {
    val hasUnread by badgeViewModel.hasUnread.collectAsStateWithLifecycle()
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 14.dp, end = 6.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Image(
            painter = painterResource(id = R.drawable.rulvix_logo),
            contentDescription = null,
            modifier = Modifier.size(34.dp)
        )
        if (title.isNotEmpty()) {
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = zedMoviesTheme.typography.semiBold.h1,
                color = zedMoviesTheme.colors.textPrimary,
                maxLines = 1
            )
        }
        Spacer(modifier = Modifier.weight(1f))
        HeartButton(onClick = LocalOpenWishlist.current)
        BellButton(hasUnread = hasUnread, onClick = onBellClick)
    }
}

@Composable
private fun HeartButton(onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(48.dp)
            .pressScale(onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_heart_outline),
            contentDescription = stringResource(id = R.string.wishlist),
            tint = zedMoviesTheme.colors.textPrimary,
            modifier = Modifier.size(26.dp)
        )
    }
}

@Composable
private fun BellButton(hasUnread: Boolean, onClick: () -> Unit) {
    val pulse by rememberInfiniteTransition(label = "bellDot").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "bellDotAlpha"
    )
    Box(
        modifier = Modifier
            .size(48.dp)
            .pressScale(onClick),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_bell),
            contentDescription = stringResource(id = R.string.notifications),
            tint = zedMoviesTheme.colors.textPrimary,
            modifier = Modifier.size(28.dp)
        )
        if (hasUnread) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 9.dp, end = 11.dp)
                    .size(10.dp)
                    .graphicsLayer { alpha = pulse }
                    .clip(CircleShape)
                    .background(zedMoviesTheme.colors.accent)
            )
        }
    }
}

@Composable
private fun SearchPill(onClick: () -> Unit) {
    val shape = RoundedCornerShape(28.dp)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .clip(shape)
            .background(zedMoviesTheme.colors.primaryVariant)
            .liquidGlass(shape)
            .border(BorderStroke(1.dp, zedMoviesTheme.colors.textSecondary.copy(alpha = 0.18f)), shape)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = R.drawable.ic_search),
            contentDescription = null,
            tint = zedMoviesTheme.colors.textSecondary,
            modifier = Modifier.size(24.dp)
        )
        Spacer(modifier = Modifier.width(14.dp))
        Text(
            text = stringResource(id = R.string.search_hint),
            style = zedMoviesTheme.typography.regular.h4,
            color = zedMoviesTheme.colors.textSecondary,
            maxLines = 1
        )
    }
}

@Composable
fun SectionHeader(
    title: String,
    onSeeAllClick: () -> Unit,
    modifier: Modifier = Modifier,
    horizontalPadding: Int = 16
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = zedMoviesTheme.typography.semiBold.h2,
            color = zedMoviesTheme.colors.textPrimary
        )
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onSeeAllClick)
                .padding(start = 8.dp, top = 6.dp, bottom = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(id = R.string.see_all),
                style = zedMoviesTheme.typography.regular.h4,
                color = zedMoviesTheme.colors.textSecondary
            )
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = null,
                tint = zedMoviesTheme.colors.textSecondary,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

/** A genre filter chip. An empty [genreIds] means "All". Ids are the genre string resources. */
data class GenreChip(@StringRes val label: Int, val genreIds: Set<Int> = emptySet())

@Composable
fun GenreChipRow(
    chips: List<GenreChip>,
    selectedIndex: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier.fillMaxWidth(),
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        itemsIndexed(chips) { index, chip ->
            val selected = index == selectedIndex
            val container by animateColorAsState(
                targetValue = if (selected) {
                    zedMoviesTheme.colors.accentContainer.copy(alpha = 0.55f)
                } else {
                    zedMoviesTheme.colors.primaryVariant
                },
                animationSpec = tween(250),
                label = "chipContainer"
            )
            val border by animateColorAsState(
                targetValue = if (selected) zedMoviesTheme.colors.accent else Color.Transparent,
                animationSpec = tween(250),
                label = "chipBorder"
            )
            val shape = RoundedCornerShape(50)
            Box(
                modifier = Modifier
                    .pressScale { onSelect(index) }
                    .clip(shape)
                    .background(container)
                    .liquidGlass(shape)
                    .border(BorderStroke(1.5.dp, border), shape)
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = stringResource(id = chip.label),
                    style = zedMoviesTheme.typography.medium.h5,
                    color = zedMoviesTheme.colors.textPrimary,
                    maxLines = 1
                )
            }
        }
    }
}

val MovieGenreChips = listOf(
    GenreChip(R.string.chip_all),
    GenreChip(R.string.chip_action, setOf(R.string.action, R.string.action_adventure)),
    GenreChip(R.string.chip_drama, setOf(R.string.drama)),
    GenreChip(R.string.chip_comedy, setOf(R.string.comedy)),
    GenreChip(R.string.chip_scifi, setOf(R.string.science_fiction, R.string.science_fiction_fantasy)),
    GenreChip(R.string.chip_thriller, setOf(R.string.thriller)),
    GenreChip(R.string.chip_fantasy, setOf(R.string.fantasy, R.string.science_fiction_fantasy)),
    GenreChip(R.string.chip_horror, setOf(R.string.horror)),
    GenreChip(R.string.chip_animation, setOf(R.string.animation)),
    GenreChip(R.string.chip_romance, setOf(R.string.romance))
)

val TvShowGenreChips = listOf(
    GenreChip(R.string.chip_all),
    GenreChip(R.string.chip_drama, setOf(R.string.drama)),
    GenreChip(R.string.chip_action, setOf(R.string.action_adventure, R.string.action)),
    GenreChip(R.string.chip_comedy, setOf(R.string.comedy)),
    GenreChip(R.string.chip_scifi, setOf(R.string.science_fiction_fantasy, R.string.science_fiction)),
    GenreChip(R.string.chip_fantasy, setOf(R.string.fantasy, R.string.science_fiction_fantasy)),
    GenreChip(R.string.chip_crime, setOf(R.string.crime)),
    GenreChip(R.string.chip_mystery, setOf(R.string.mystery)),
    GenreChip(R.string.chip_animation, setOf(R.string.animation))
)
