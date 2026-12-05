package com.zobaer53.zedmovies.ui.tvshows

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.ui.component.BrowseScreenContent
import com.zobaer53.zedmovies.ui.component.GenreChip
import com.zobaer53.zedmovies.ui.component.GenreChipRow
import com.zobaer53.zedmovies.ui.component.RulvixHeader
import com.zobaer53.zedmovies.ui.component.TvShowGenreChips
import com.zobaer53.zedmovies.ui.component.redGlow
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.ui.live.LiveChannel
import com.zobaer53.zedmovies.ui.live.LiveChannelList
import com.zobaer53.zedmovies.ui.live.LiveViewModel
import com.zobaer53.zedmovies.ui.live.liveChannelsSection

private const val ModeAll = 0
private const val ModeChannels = 1
private const val ModeShows = 2

private val ModeChips = listOf(
    GenreChip(R.string.chip_all),
    GenreChip(R.string.chip_tv_channels),
    GenreChip(R.string.chip_tv_shows)
)

/**
 * Halaman TV: channel TV langsung digabung dengan serial. Chip di atas milih tampilan:
 * semua (baris channel + serial), cuma channel, atau cuma serial.
 */
@Composable
internal fun TvShowsRoute(
    onSeeAllClick: (MediaType.Common) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onChannelClick: (LiveChannel) -> Unit,
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: TvShowsViewModel = hiltViewModel(),
    liveViewModel: LiveViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val liveState by liveViewModel.uiState.collectAsStateWithLifecycle()
    var mode by rememberSaveable { mutableIntStateOf(ModeAll) }

    val modeChips: @Composable () -> Unit = {
        GenreChipRow(chips = ModeChips, selectedIndex = mode, onSelect = { mode = it })
        Spacer(modifier = Modifier.height(10.dp))
    }

    val header: (LazyGridScope.() -> Unit)? = if (mode == ModeAll) {
        { liveChannelsSection(liveState, onSeeAll = { mode = ModeChannels }, onChannelClick = onChannelClick) }
    } else {
        null
    }

    if (mode == ModeChannels) {
        Column(
            modifier = modifier
                .fillMaxSize()
                .redGlow(zedMoviesTheme.colors.accent)
                .windowInsetsPadding(
                    WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top)
                )
        ) {
            RulvixHeader(onSearchClick = onSearchClick, onBellClick = onBellClick)
            Spacer(modifier = Modifier.height(16.dp))
            modeChips()
            LiveChannelList(
                state = liveState,
                onQueryChange = liveViewModel::onQueryChange,
                onGroupChange = liveViewModel::onGroupChange,
                onRetry = { liveViewModel.load(forceRefresh = true) },
                onChannelClick = onChannelClick
            )
        }
    } else {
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
            isTv = true,
            modeContent = modeChips,
            gridHeader = header
        )
    }
}
