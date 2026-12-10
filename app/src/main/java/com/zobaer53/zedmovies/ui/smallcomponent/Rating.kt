package com.zobaer53.zedmovies.ui.smallcomponent

import android.content.Intent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.graphics.Color
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Text
import androidx.compose.ui.draw.clip
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.background
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesIcon
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.ui.webview.WebViewActivity
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

/** Chip "NR" buat judul yang belum punya rating (kayak di TMDB), bukan tombol Play. */
@Composable
fun NotRatedChip(modifier: Modifier = Modifier) {
    Text(
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .background(zedMoviesTheme.colors.mediaScrim)
            .padding(horizontal = 8.dp, vertical = 4.dp),
        text = "NR",
        style = zedMoviesTheme.typography.semiBold.h7,
        color = zedMoviesTheme.colors.textSecondary
    )
}

/**
 * Two looks in one: with a rating above 0 it is the star chip shown on posters and lists;
 * with rating 0 it is the details screen's Play button. A [locked] Play button (title not
 * released yet) never opens the player: it shows a lock, and shakes when tapped.
 */
@Composable
fun RatingItem(
    type:String,
    title: String,
    releaseDate: String,
    rating: Double,
    modifier: Modifier = Modifier,
    tmdbId: Int = 0,
    playLabel: String? = null,
    locked: Boolean = false,
    big: Boolean = false
) {
    if (rating < 0.0) {
        NotRatedChip(modifier)
        return
    }
    val context = LocalContext.current
    val isPlay = rating == 0.0
    val scope = rememberCoroutineScope()
    val shake = remember { Animatable(0f) }
    val container by animateColorAsState(
        targetValue = when {
            !isPlay -> zedMoviesTheme.colors.mediaScrim
            locked -> zedMoviesTheme.colors.primaryVariant
            else -> zedMoviesTheme.colors.accent
        },
        animationSpec = tween(300),
        label = "playContainer"
    )
    val content by animateColorAsState(
        targetValue = when {
            !isPlay -> zedMoviesTheme.colors.secondaryVariant
            locked -> zedMoviesTheme.colors.textSecondary
            else -> zedMoviesTheme.colors.primary
        },
        animationSpec = tween(300),
        label = "playContent"
    )
    val bigPlay = isPlay && big
    Card(
        modifier = modifier
            .then(if (bigPlay) Modifier.fillMaxWidth().height(BigPlayHeight) else Modifier)
            .offset { IntOffset(shake.value.roundToInt(), 0) }
            .then(
                if (isPlay) {
                    Modifier.clickable {
                        if (locked) {
                            scope.launch {
                                shake.snapTo(0f)
                                shake.animateTo(
                                    targetValue = 0f,
                                    animationSpec = keyframes {
                                        durationMillis = 420
                                        -14f at 50
                                        14f at 130
                                        -10f at 210
                                        8f at 280
                                        -4f at 350
                                    }
                                )
                            }
                        } else {
                            val intent = Intent(context, WebViewActivity::class.java).apply {
                                putExtra("movieName", title)
                                putExtra("movieYear", releaseDate)
                                putExtra("type", type)
                                putExtra("tmdbId", tmdbId)
                            }
                            context.startActivity(intent)
                        }
                    }
                } else {
                    Modifier
                }
            ),
        shape = if (bigPlay) RoundedCornerShape(14.dp) else zedMoviesTheme.shapes.small,
        colors = CardDefaults.cardColors(
            containerColor = container,
            contentColor = if (bigPlay && !locked) Color.White else content
        )
    ) {
        Row(
            modifier = (if (bigPlay) Modifier.fillMaxSize() else Modifier).padding(
                horizontal = zedMoviesTheme.spacing.small,
                vertical = zedMoviesTheme.spacing.extraSmall
            ),
            horizontalArrangement = if (bigPlay) Arrangement.Center else Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (isPlay) {
                zedMoviesIcon(
                    modifier = Modifier.size(if (bigPlay) 30.dp else RatingIconSize),
                    iconResourceId = if (locked) R.drawable.ic_lock else R.drawable.ic_play,
                    contentDescription = stringResource(id = R.string.play)
                )
                Spacer(modifier = Modifier.width(zedMoviesTheme.spacing.extraSmall))
                Text(
                    text = when {
                        locked -> stringResource(id = R.string.play_locked)
                        else -> playLabel ?: stringResource(id = R.string.play)
                    },
                    style = if (bigPlay) zedMoviesTheme.typography.semiBold.h4 else zedMoviesTheme.typography.semiBold.h6
                )
            } else {
                zedMoviesIcon(
                    modifier = Modifier.size(RatingIconSize),
                    iconResourceId = R.drawable.ic_star,
                    contentDescription = stringResource(id = R.string.rating)
                )
                Spacer(modifier = Modifier.width(zedMoviesTheme.spacing.extraSmall))
                Text(
                    text = rating.toString(),
                    style = zedMoviesTheme.typography.semiBold.h6
                )
            }
        }
    }
}

private val RatingIconSize = 16.dp
private val BigPlayHeight = 54.dp
