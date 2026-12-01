package com.zobaer53.zedmovies.ui.movies

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.ui.component.BrowseScreenContent
import com.zobaer53.zedmovies.ui.component.MovieGenreChips

@Composable
internal fun MoviesRoute(
    onSeeAllClick: (MediaType.Common) -> Unit,
    onMovieClick: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: MoviesViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    BrowseScreenContent(
        modifier = modifier,
        title = stringResource(id = R.string.movies),
        popularTitle = stringResource(id = R.string.popular_movies),
        mainItems = uiState.main,
        popularItems = uiState.popular,
        chips = MovieGenreChips,
        isLoading = uiState.isLoading,
        onRefresh = viewModel::refresh,
        onItemClick = onMovieClick,
        onSeeAllClick = { onSeeAllClick(MediaType.Common.TopRated) },
        onSeeAllPopularClick = { onSeeAllClick(MediaType.Common.Popular) },
        onSearchClick = onSearchClick,
        onBellClick = onBellClick
    )
}
