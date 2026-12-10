

package com.zobaer53.zedmovies.ui.wishlist

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.remember
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesTopAppBar
import com.zobaer53.zedmovies.ui.smallcomponent.zedMoviesBackButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesMessage
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesSwipeRefresh
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.data.model.MovieDetails
import com.zobaer53.zedmovies.data.model.TvShowDetails
import com.zobaer53.zedmovies.ui.smallcomponent.zedMoviesCenteredError
import com.zobaer53.zedmovies.ui.smallcomponent.MediaTabPager
import com.zobaer53.zedmovies.ui.smallcomponent.VerticalMovieItem
import com.zobaer53.zedmovies.ui.smallcomponent.VerticalMovieItemPlaceholder
import com.zobaer53.zedmovies.ui.smallcomponent.VerticalTvShowItem
import com.zobaer53.zedmovies.ui.smallcomponent.VerticalTvShowItemPlaceholder
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.smallcomponent.mapper.asUserMessage

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun WishlistRoute(
    onBackButtonClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: WishlistViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            zedMoviesTopAppBar(
                titleResourceId = R.string.wishlist,
                navigationIcon = { zedMoviesBackButton(onClick = onBackButtonClick) }
            )
        }
    ) { innerPadding ->
        WishlistScreen(
            uiState = uiState,
            onRefresh = {
                viewModel.onEvent(WishlistEvent.RefreshMovies)
                viewModel.onEvent(WishlistEvent.RefreshTvShows)
            },
            onMovieClick = onMovieClick,
            onTvShowClick = onTvShowClick,
            onRetry = { viewModel.onEvent(WishlistEvent.Retry) },
            onOfflineModeClick = { viewModel.onEvent(WishlistEvent.ClearError) },
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
        )
    }
}

/** Satu baris wishlist: film atau serial, diurutkan berdasarkan judul. */
private sealed interface WishItem {
    val sortTitle: String
    val key: String
    data class Film(val movie: MovieDetails) : WishItem {
        override val sortTitle get() = movie.title.lowercase()
        override val key get() = "m" + movie.id
    }
    data class Show(val tvShow: TvShowDetails) : WishItem {
        override val sortTitle get() = tvShow.name.lowercase()
        override val key get() = "t" + tvShow.id
    }
}

@Composable
private fun WishlistScreen(
    uiState: WishlistUiState,
    onRefresh: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onRetry: () -> Unit,
    onOfflineModeClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (uiState.error != null) {
        zedMoviesCenteredError(
            modifier = modifier,
            errorMessage = uiState.error.asUserMessage(),
            onRetry = onRetry,
            shouldShowOfflineMode = uiState.isOfflineModeAvailable,
            onOfflineModeClick = onOfflineModeClick
        )
        return
    }
    val isLoading = uiState.isMoviesLoading || uiState.isTvShowsLoading
    val wishItems = remember(uiState.movies, uiState.tvShows) {
        (uiState.movies.map<MovieDetails, WishItem> { WishItem.Film(it) } +
            uiState.tvShows.map<TvShowDetails, WishItem> { WishItem.Show(it) })
            .sortedBy { it.sortTitle }
    }
    ZedMoviesSwipeRefresh(modifier = modifier, isRefreshing = isLoading, onRefresh = onRefresh) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(zedMoviesTheme.spacing.medium),
            contentPadding = PaddingValues(zedMoviesTheme.spacing.extraMedium)
        ) {
            when {
                wishItems.isNotEmpty() -> {
                    items(wishItems, key = { it.key }) { item ->
                        when (item) {
                            is WishItem.Film -> VerticalMovieItem(
                                movie = item.movie,
                                onClick = onMovieClick,
                                modifier = Modifier.animateItem()
                            )
                            is WishItem.Show -> VerticalTvShowItem(
                                tvShow = item.tvShow,
                                onClick = onTvShowClick,
                                showLabel = true,
                                modifier = Modifier.animateItem()
                            )
                        }
                    }
                }
                isLoading -> items(PlaceholderCount) { VerticalMovieItemPlaceholder() }
                else -> item {
                    zedMoviesMessage(
                        modifier = Modifier.fillParentMaxSize(),
                        messageResourceId = R.string.wishlist_empty,
                        imageResourceId = R.drawable.no_wishlist_results
                    )
                }
            }
        }
    }
}

private const val PlaceholderCount = 20
