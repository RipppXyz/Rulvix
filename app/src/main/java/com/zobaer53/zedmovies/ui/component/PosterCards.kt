package com.zobaer53.zedmovies.ui.component

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.data.model.Genre
import com.zobaer53.zedmovies.data.model.Movie
import com.zobaer53.zedmovies.data.model.TvShow
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesNetworkImage
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.ui.smallcomponent.RatingItem

/** One poster in any of the browse rows or grids, whether it is a movie or a TV show. */
data class PosterItem(
    val id: Int,
    val title: String,
    val year: String,
    val genres: List<Genre>,
    val posterPath: String?,
    val voteAverage: Double = 0.0,
    /** Rilis dalam 45 hari terakhir: tampil label merah "Recently Added". */
    val isNew: Boolean = false
)

fun Movie.asPoster() = PosterItem(
    id = id,
    title = title,
    year = releaseDate.year,
    genres = genres,
    posterPath = posterPath,
    voteAverage = voteAverage,
    isNew = releaseDate.isRecent()
)

fun TvShow.asPoster() = PosterItem(
    id = id,
    title = name,
    year = firstAirDate.year,
    genres = genres,
    posterPath = posterPath,
    voteAverage = voteAverage,
    isNew = firstAirDate.isRecent()
)

fun com.zobaer53.zedmovies.data.model.ReleaseDate.isRecent(): Boolean {
    val day = epochDay ?: return false
    val today = java.time.LocalDate.now().toEpochDay()
    return day in (today - 45)..today
}

private val PosterShape = RoundedCornerShape(18.dp)

/** Same star chip as the lists use (same colors), pinned to a poster's top-left corner. */
@Composable
private fun PosterRating(rating: Double, modifier: Modifier = Modifier) {
    if (rating > 0.0) {
        RatingItem(
            type = "",
            title = "",
            releaseDate = "",
            rating = rating,
            modifier = modifier.padding(6.dp)
        )
    } else {
        // Belum ada yang nge-rate (judul baru/sepi): tampilkan "NR" kayak di TMDB.
        Box(modifier = modifier.padding(6.dp)) {
            Text(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(zedMoviesTheme.colors.mediaScrim)
                    .padding(horizontal = 7.dp, vertical = 3.dp),
                text = "NR",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = zedMoviesTheme.colors.textSecondary
            )
        }
    }
}

/** Big poster with a "Top N" pill, used by Trending Now. */
@Composable
fun RankedPosterCard(
    rank: Int,
    item: PosterItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .width(122.dp)
            .aspectRatio(0.68f)
            .pressScale(onClick)
            .clip(PosterShape)
            .background(zedMoviesTheme.colors.primaryVariant)
    ) {
        ZedMoviesNetworkImage(
            modifier = Modifier.fillMaxSize(),
            model = item.posterPath,
            contentDescription = item.title
        )
        Column(modifier = Modifier.align(Alignment.TopStart)) {
            Row(
                modifier = Modifier
                    .padding(8.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.62f))
                    .padding(horizontal = 9.dp, vertical = 5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(zedMoviesTheme.colors.accent)
                )
                Spacer(modifier = Modifier.width(5.dp))
                Text(
                    text = stringResource(id = R.string.rank_top, rank),
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            PosterRating(rating = item.voteAverage, modifier = Modifier.padding(start = 2.dp))
        }
    }
}

/** Poster-only card for the "Popular" rows. */
@Composable
fun SmallPosterCard(
    item: PosterItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    showTitle: Boolean = false
) {
    Box(
        modifier = modifier
            .width(94.dp)
            .aspectRatio(0.67f)
            .pressScale(onClick)
            .clip(RoundedCornerShape(14.dp))
            .background(zedMoviesTheme.colors.primaryVariant)
    ) {
        ZedMoviesNetworkImage(
            modifier = Modifier.fillMaxSize(),
            model = item.posterPath,
            contentDescription = item.title
        )
        if (showTitle) {
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth()
                    .background(
                        Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.85f)))
                    )
                    .padding(start = 8.dp, end = 8.dp, top = 22.dp, bottom = 8.dp)
            ) {
                Text(
                    text = item.title,
                    color = Color.White,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        PosterRating(rating = item.voteAverage, modifier = Modifier.align(Alignment.TopStart))
    }
}

/** Poster with title, "year • genre" and an HD badge, used by the Movies / TV Shows grids. */
@Composable
fun GridPosterCard(
    item: PosterItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.pressScale(onClick)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.74f)
                .clip(PosterShape)
                .background(zedMoviesTheme.colors.primaryVariant)
        ) {
            ZedMoviesNetworkImage(
                modifier = Modifier.fillMaxSize(),
                model = item.posterPath,
                contentDescription = item.title
            )
            PosterRating(rating = item.voteAverage, modifier = Modifier.align(Alignment.TopStart))
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = item.title,
                    style = zedMoviesTheme.typography.semiBold.h5,
                    color = zedMoviesTheme.colors.textPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val genre = item.genres.firstOrNull()?.let {
                    stringResource(id = it.nameResourceId).replaceFirstChar { c -> c.uppercase() }
                }
                Text(
                    text = listOfNotNull(item.year.ifBlank { null }, genre).joinToString(" • "),
                    style = zedMoviesTheme.typography.medium.h7,
                    color = zedMoviesTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(modifier = Modifier.width(6.dp))
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(4.dp))
                    .background(zedMoviesTheme.colors.textSecondary.copy(alpha = 0.28f))
                    .padding(horizontal = 5.dp, vertical = 2.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.badge_hd),
                    color = zedMoviesTheme.colors.textSecondary,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
fun PosterPlaceholder(width: Int, aspect: Float, modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .width(width.dp)
            .aspectRatio(aspect)
            .clip(PosterShape)
            .background(zedMoviesTheme.colors.primaryVariant)
            .shimmer()
    )
}
