package com.zobaer53.zedmovies.ui.home.component

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.component.PosterItem
import com.zobaer53.zedmovies.ui.component.PosterPlaceholder
import com.zobaer53.zedmovies.ui.component.pressScale
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesNetworkImage
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme

private val NetflixPosterShape = RoundedCornerShape(8.dp)
private val NetflixPosterWidth = 110.dp
private val NetflixRed = Color(0xFFE50914)

/** Judul baris ala Netflix: tebal, polos; kalau [onSeeAll] ada, ada panah kecil di kanan. */
@Composable
fun NetflixRowTitle(title: String, modifier: Modifier = Modifier, onSeeAll: (() -> Unit)? = null) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .then(if (onSeeAll != null) Modifier.clickable(onClick = onSeeAll) else Modifier)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f),
            style = zedMoviesTheme.typography.semiBold.h2,
            color = zedMoviesTheme.colors.textPrimary,
            maxLines = 1
        )
        if (onSeeAll != null) {
            Icon(
                painter = painterResource(id = R.drawable.ic_chevron_right),
                contentDescription = stringResource(id = R.string.see_all),
                tint = zedMoviesTheme.colors.textSecondary,
                modifier = Modifier.size(24.dp)
            )
        }
    }
}

/** Poster polos sudut 8dp; [topTen] nambah label merah kecil "TOP 10" di pojok kiri atas. */
@Composable
fun NetflixPoster(
    item: PosterItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    topTen: Boolean = false
) {
    Box(
        modifier = modifier
            .width(NetflixPosterWidth)
            .aspectRatio(0.714f)
            .pressScale(onClick)
            .clip(NetflixPosterShape)
            .background(zedMoviesTheme.colors.primaryVariant)
    ) {
        ZedMoviesNetworkImage(
            modifier = Modifier.fillMaxSize(),
            model = item.posterPath,
            contentDescription = item.title
        )
        if (item.isNew) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 6.dp)
                    .clip(RoundedCornerShape(2.dp))
                    .background(NetflixRed)
                    .padding(horizontal = 6.dp, vertical = 3.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.badge_recent),
                    color = Color.White,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1
                )
            }
        }
        if (topTen) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopStart)
                    .padding(start = 0.dp)
                    .clip(RoundedCornerShape(bottomEnd = 4.dp))
                    .background(NetflixRed)
                    .padding(horizontal = 4.dp, vertical = 2.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.badge_top10),
                    color = Color.White,
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    fontWeight = FontWeight.ExtraBold
                )
            }
        }
    }
}

/** Satu baris poster yang bisa digeser ke samping. */
@Composable
fun NetflixPosterRow(
    items: List<PosterItem>,
    isLoading: Boolean,
    topTen: Boolean,
    onClick: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    LazyRow(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(horizontal = 12.dp)
    ) {
        if (items.isEmpty() && isLoading) {
            items(count = 4) { PosterPlaceholder(width = 110, aspect = 0.714f) }
        } else {
            itemsIndexed(items = items, key = { _, poster -> poster.id }) { index, item ->
                NetflixPoster(item = item, onClick = { onClick(item.id) }, topTen = topTen && index < 10)
            }
        }
    }
}

/** Chip filter ala Netflix (Shows / Movies): pil dengan garis tipis; terpilih = putih, teks hitam. */
@Composable
fun NetflixChip(label: String, selected: Boolean, onClick: () -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(50)
    Box(
        modifier = modifier
            .pressScale(onClick)
            .clip(shape)
            .background(if (selected) Color.White else zedMoviesTheme.colors.primaryVariant)
            .border(
                BorderStroke(1.dp, if (selected) Color.White else zedMoviesTheme.colors.textSecondary.copy(alpha = 0.55f)),
                shape
            )
            .padding(horizontal = 18.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = zedMoviesTheme.typography.medium.h5,
            color = if (selected) Color.Black else zedMoviesTheme.colors.textPrimary,
            maxLines = 1
        )
    }
}
