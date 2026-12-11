package com.zobaer53.zedmovies.ui.notifications

import com.zobaer53.zedmovies.ui.component.liquidGlass
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.notification.ReleaseItem
import com.zobaer53.zedmovies.ui.component.appear
import com.zobaer53.zedmovies.ui.component.pressScale
import com.zobaer53.zedmovies.ui.component.redGlow
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesNetworkImage
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.ui.smallcomponent.zedMoviesBackButton

@Composable
internal fun NotificationsRoute(
    onBackClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: NotificationsViewModel = hiltViewModel()
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    // Everything listed here counts as seen once the user leaves, so the bell's dot goes away.
    DisposableEffect(Unit) {
        onDispose { viewModel.markAllSeen() }
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .redGlow(zedMoviesTheme.colors.accent)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            zedMoviesBackButton(onClick = onBackClick)
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                text = stringResource(id = R.string.notifications),
                style = zedMoviesTheme.typography.semiBold.h2,
                color = zedMoviesTheme.colors.textPrimary
            )
        }
        if (state.items.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = stringResource(id = R.string.notifications_empty),
                    style = zedMoviesTheme.typography.medium.h4,
                    color = zedMoviesTheme.colors.textSecondary,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                itemsIndexed(items = state.items, key = { _, item -> "${item.isTv}-${item.id}" }) { index, item ->
                    NotificationRow(
                        item = item,
                        onClick = { if (item.isTv) onTvShowClick(item.id) else onMovieClick(item.id) },
                        modifier = Modifier.appear(index)
                    )
                }
            }
        }
    }
}

@Composable
private fun NotificationRow(
    item: ReleaseItem,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val pulse by rememberInfiniteTransition(label = "newDot").animateFloat(
        initialValue = 0.55f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "newDotAlpha"
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .pressScale(onClick)
            .clip(RoundedCornerShape(18.dp))
            .background(zedMoviesTheme.colors.primaryVariant)
            .liquidGlass(RoundedCornerShape(18.dp))
            .padding(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ZedMoviesNetworkImage(
            modifier = Modifier
                .size(width = 56.dp, height = 84.dp)
                .clip(RoundedCornerShape(10.dp)),
            model = item.posterPath,
            contentDescription = item.title
        )
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.title,
                style = zedMoviesTheme.typography.semiBold.h4,
                color = zedMoviesTheme.colors.textPrimary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.size(4.dp))
            Text(
                text = listOf(
                    stringResource(id = if (item.isTv) R.string.new_series else R.string.new_release),
                    item.dateText
                )
                    .filter { it.isNotBlank() }
                    .joinToString(" • "),
                style = zedMoviesTheme.typography.medium.h6,
                color = zedMoviesTheme.colors.textSecondary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
        if (item.isNew) {
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .size(10.dp)
                    .graphicsLayer { alpha = pulse }
                    .clip(CircleShape)
                    .background(zedMoviesTheme.colors.accent)
            )
        }
    }
}
