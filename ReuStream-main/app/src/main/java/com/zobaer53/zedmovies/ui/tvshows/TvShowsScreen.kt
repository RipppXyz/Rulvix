package com.zobaer53.zedmovies.ui.tvshows

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.ui.component.TvBrowseContent
import com.zobaer53.zedmovies.ui.component.TvRow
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
    TvBrowseContent(
        modifier = modifier,
        rows = listOf(
            TvRow(stringResource(id = R.string.tv_shows), uiState.main) { onSeeAllClick(MediaType.Common.TopRated) },
            TvRow(stringResource(id = R.string.popular_tv_shows), uiState.popular) { onSeeAllClick(MediaType.Common.Popular) },
            TvRow(stringResource(id = R.string.trending_now), uiState.trending) { onSeeAllClick(MediaType.Common.Trending) }
        ),
        chips = TvShowGenreChips,
        isLoading = uiState.isLoading,
        onRefresh = viewModel::refresh,
        onItemClick = onTvShowClick,
        onSearchClick = onSearchClick,
        onBellClick = onBellClick
    )
}
