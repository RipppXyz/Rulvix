
package com.zobaer53.zedmovies.ui.home

import com.zobaer53.zedmovies.ui.component.LocalBottomBarPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.LocalContext
import android.content.Intent
import com.zobaer53.zedmovies.data.recent.RecentEntry
import com.zobaer53.zedmovies.ui.home.component.ContinueWatchingRow
import com.zobaer53.zedmovies.ui.webview.WebViewActivity
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.ui.component.PosterItem
import com.zobaer53.zedmovies.ui.component.PosterPlaceholder
import com.zobaer53.zedmovies.ui.component.RankedPosterCard
import com.zobaer53.zedmovies.ui.component.RulvixHeader
import com.zobaer53.zedmovies.ui.component.SectionHeader
import com.zobaer53.zedmovies.ui.component.SmallPosterCard
import com.zobaer53.zedmovies.ui.component.appear
import com.zobaer53.zedmovies.ui.component.asPoster
import com.zobaer53.zedmovies.ui.component.redGlow
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesSwipeRefresh
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.ui.home.component.HomeBanner
import com.zobaer53.zedmovies.ui.home.component.HomeBannerViewModel

/** What the "See all" buttons open: the list type plus which kind of titles it shows. */
private const val KindMovie = "movie"
private const val KindTv = "tv"

@Composable
internal fun HomeRoute(
    onSeeAllClick: (MediaType.Common, String) -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val recent by viewModel.recent.collectAsStateWithLifecycle()
    HomeScreen(
        uiState = uiState,
        recent = recent,
        onRemoveRecent = viewModel::removeRecent,
        onSeeAllClick = onSeeAllClick,
        onMovieClick = onMovieClick,
        onTvShowClick = onTvShowClick,
        onSearchClick = onSearchClick,
        onBellClick = onBellClick,
        onRefresh = { viewModel.onEvent(HomeEvent.Refresh) },
        modifier = modifier
    )
}

@Composable
private fun HomeScreen(
    uiState: HomeUiState,
    recent: List<RecentEntry>,
    onRemoveRecent: (RecentEntry) -> Unit,
    onSeeAllClick: (MediaType.Common, String) -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier
) {
    val trending = uiState.movies[MediaType.Movie.Trending].orEmpty().map { it.asPoster() }
    val popularMovies = uiState.movies[MediaType.Movie.Popular].orEmpty().map { it.asPoster() }
    val popularTvShows = uiState.tvShows[MediaType.TvShow.Popular].orEmpty().map { it.asPoster() }

    val bannerViewModel: HomeBannerViewModel = hiltViewModel()
    val context = LocalContext.current
    // Baru nampil kalau judul + poster sudah ke-load (beberapa detik pertama kali).
    val continueItems = recent.filter { it.title.isNotBlank() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .redGlow(zedMoviesTheme.colors.accent)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
    ) {
        RulvixHeader(onSearchClick = onSearchClick, onBellClick = onBellClick)
        ZedMoviesSwipeRefresh(
            isRefreshing = uiState.isLoading,
            onRefresh = {
                onRefresh()
                bannerViewModel.load()
            }
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 24.dp, bottom = 24.dp + LocalBottomBarPadding.current)
            ) {
                item {
                    HomeBanner(
                        viewModel = bannerViewModel,
                        onOpen = { if (it.isTv) onTvShowClick(it.id) else onMovieClick(it.id) }
                    )
                }
                if (continueItems.isNotEmpty()) {
                    item(key = "continue_watching") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            androidx.compose.material3.Text(
                                text = stringResource(id = R.string.continue_watching),
                                style = zedMoviesTheme.typography.semiBold.h2,
                                color = zedMoviesTheme.colors.textPrimary,
                                modifier = Modifier.padding(horizontal = 16.dp)
                            )
                            ContinueWatchingRow(
                                items = continueItems,
                                onOpen = { entry ->
                                    context.startActivity(
                                        Intent(context, WebViewActivity::class.java).apply {
                                            putExtra("type", if (entry.isTv) "tv" else "movie")
                                            putExtra("tmdbId", entry.id)
                                        }
                                    )
                                },
                                onRemove = onRemoveRecent
                            )
                        }
                    }
                }
                item {
                    SectionHeader(
                        title = stringResource(id = R.string.trending_now),
                        onSeeAllClick = { onSeeAllClick(MediaType.Common.Trending, KindMovie) }
                    )
                }
                item {
                    PosterRow(isLoading = trending.isEmpty() && uiState.isLoading, itemWidth = 122, aspect = 0.68f) {
                        itemsIndexed(items = trending.take(10), key = { _, poster -> poster.id }) { index, item ->
                            RankedPosterCard(
                                rank = index + 1,
                                item = item,
                                onClick = { onMovieClick(item.id) },
                                modifier = Modifier.appear(index)
                            )
                        }
                    }
                }
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    SectionHeader(
                        title = stringResource(id = R.string.popular_movies),
                        onSeeAllClick = { onSeeAllClick(MediaType.Common.Popular, KindMovie) }
                    )
                }
                item {
                    SmallRow(
                        items = popularMovies,
                        isLoading = uiState.isLoading,
                        onClick = onMovieClick
                    )
                }
                item {
                    Spacer(modifier = Modifier.height(6.dp))
                    SectionHeader(
                        title = stringResource(id = R.string.popular_tv_shows),
                        onSeeAllClick = { onSeeAllClick(MediaType.Common.Popular, KindTv) }
                    )
                }
                item {
                    SmallRow(
                        items = popularTvShows,
                        isLoading = uiState.isLoading,
                        onClick = onTvShowClick
                    )
                }
            }
        }
    }
}

@Composable
private fun PosterRow(
    isLoading: Boolean,
    itemWidth: Int,
    aspect: Float,
    content: androidx.compose.foundation.lazy.LazyListScope.() -> Unit
) {
    LazyRow(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        contentPadding = PaddingValues(horizontal = 16.dp)
    ) {
        if (isLoading) {
            items(count = 4) { PosterPlaceholder(width = itemWidth, aspect = aspect) }
        } else {
            content()
        }
    }
}

@Composable
private fun SmallRow(
    items: List<PosterItem>,
    isLoading: Boolean,
    onClick: (Int) -> Unit
) {
    PosterRow(isLoading = items.isEmpty() && isLoading, itemWidth = 94, aspect = 0.67f) {
        itemsIndexed(items = items.take(12), key = { _, poster -> poster.id }) { index, item ->
            SmallPosterCard(
                item = item,
                onClick = { onClick(item.id) },
                modifier = Modifier.appear(index)
            )
        }
    }
}
