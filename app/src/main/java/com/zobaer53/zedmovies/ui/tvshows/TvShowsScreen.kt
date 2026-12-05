package com.zobaer53.zedmovies.ui.tvshows

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.ui.component.BrowseScreenContent
import com.zobaer53.zedmovies.ui.component.TvShowGenreChips

@Composable
internal fun TvShowsRoute(
    onSeeAllClick: (MediaType.Common) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TvShowsViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    BrowseScreenContent(
        modifier = modifier,
        title = stringResource(id = R.string.tv_shows),
        popularTitle = stringResource(id = R.string.popular_tv_shows),
        mainItems = uiState.main,
        popularItems = uiState.popular,
        chips = TvShowGenreChips,
        isLoading = uiState.isLoading,
        onRefresh = viewModel::refresh,
        onItemClick = onTvShowClick,
        onSeeAllClick = { onSeeAllClick(MediaType.Common.TopRated) },
        onSeeAllPopularClick = { onSeeAllClick(MediaType.Common.Popular) },
        onSearchClick = onSearchClick,
        onBellClick = onBellClick,
        isTv = true
    )
}
