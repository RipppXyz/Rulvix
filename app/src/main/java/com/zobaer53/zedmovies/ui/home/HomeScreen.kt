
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
import com.zobaer53.zedmovies.ui.component.LocalOpenWishlist
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesSwipeRefresh
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.ui.home.component.HomeBanner
import com.zobaer53.zedmovies.ui.home.component.NetflixChip
import com.zobaer53.zedmovies.ui.home.component.NetflixPosterRow
import com.zobaer53.zedmovies.ui.home.component.NetflixRowTitle
import com.zobaer53.zedmovies.ui.component.MovieGenreChips
import com.zobaer53.zedmovies.ui.component.TvShowGenreChips
import com.zobaer53.zedmovies.ui.component.GenreChip
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.remember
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
    fun movies(type: MediaType.Movie) = uiState.movies[type].orEmpty().map { it.asPoster() }
    fun shows(type: MediaType.TvShow) = uiState.tvShows[type].orEmpty().map { it.asPoster() }
    val trendingMovies = movies(MediaType.Movie.Trending)
    val popularMovies = movies(MediaType.Movie.Popular)
    val topMovies = movies(MediaType.Movie.TopRated)
    val nowMovies = movies(MediaType.Movie.NowPlaying)
    val trendingShows = shows(MediaType.TvShow.Trending)
    val popularShows = shows(MediaType.TvShow.Popular)
    val topShows = shows(MediaType.TvShow.TopRated)
    val allMovies = (popularMovies + topMovies + nowMovies + trendingMovies).distinctBy { it.id }
    val allShows = (popularShows + topShows + trendingShows).distinctBy { it.id }

    val bannerViewModel: HomeBannerViewModel = hiltViewModel()
    val context = LocalContext.current
    val continueItems = recent.filter { it.title.isNotBlank() }
    val loading = uiState.isLoading
    // 0 = semua, 1 = cuma Shows, 2 = cuma Movies (kayak chip "Shows" / "Movies" di Netflix).
    var filter by rememberSaveable { mutableIntStateOf(0) }
    val showMovies = filter != 1
    val showShows = filter != 2
    val openWishlist = LocalOpenWishlist.current
    val tTrendingNow = stringResource(id = R.string.trending_now)
    val tTrendingShows = stringResource(id = R.string.trending_shows)
    val tPopMovies = stringResource(id = R.string.popular_movies)
    val tPopShows = stringResource(id = R.string.popular_tv_shows)
    val tTopMovies = stringResource(id = R.string.top_rated_movies)
    val tTopShows = stringResource(id = R.string.top_rated_shows)
    val tChipShows = stringResource(id = R.string.chip_shows)
    val tMovies = stringResource(id = R.string.movies)
    val tMyList = stringResource(id = R.string.my_list)

    Column(
        modifier = modifier
            .fillMaxSize()
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
    ) {
        RulvixHeader(title = stringResource(id = R.string.home), onSearchClick = onSearchClick, onBellClick = onBellClick)
        ZedMoviesSwipeRefresh(
            isRefreshing = loading,
            onRefresh = {
                onRefresh()
                bannerViewModel.load()
            }
        ) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 4.dp, bottom = 24.dp + LocalBottomBarPadding.current)
            ) {
                item(key = "chips") {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NetflixChip(
                            label = tChipShows,
                            selected = filter == 1,
                            onClick = { filter = if (filter == 1) 0 else 1 }
                        )
                        NetflixChip(
                            label = tMovies,
                            selected = filter == 2,
                            onClick = { filter = if (filter == 2) 0 else 2 }
                        )
                        NetflixChip(
                            label = tMyList,
                            selected = false,
                            onClick = openWishlist
                        )
                    }
                }
                item(key = "banner") {
                    HomeBanner(
                        viewModel = bannerViewModel,
                        onOpen = { if (it.isTv) onTvShowClick(it.id) else onMovieClick(it.id) }
                    )
                }
                if (continueItems.isNotEmpty()) {
                    item(key = "continue_watching") {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            val profileName = remember { com.zobaer53.zedmovies.ui.ProfileName.get(context) }
                            NetflixRowTitle(
                                title = if (profileName.isBlank()) {
                                    stringResource(id = R.string.continue_watching)
                                } else {
                                    stringResource(id = R.string.continue_watching_for, profileName)
                                }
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
                                onInfo = { if (it.isTv) onTvShowClick(it.id) else onMovieClick(it.id) },
                                onRemove = onRemoveRecent
                            )
                        }
                    }
                }
                if (showMovies) {
                    mediaRow("trend_m", tTrendingNow, trendingMovies, loading, true,
                        { onSeeAllClick(MediaType.Common.Trending, KindMovie) }, onMovieClick)
                }
                if (showShows) {
                    mediaRow("trend_t", tTrendingShows, trendingShows, loading, true,
                        null, onTvShowClick)
                }
                if (showMovies) {
                    mediaRow("pop_m", tPopMovies, popularMovies, loading, false,
                        { onSeeAllClick(MediaType.Common.Popular, KindMovie) }, onMovieClick)
                }
                if (showShows) {
                    mediaRow("pop_t", tPopShows, popularShows, loading, false,
                        { onSeeAllClick(MediaType.Common.Popular, KindTv) }, onTvShowClick)
                }
                if (showMovies) {
                    mediaRow("top_m", tTopMovies, topMovies, loading, false,
                        { onSeeAllClick(MediaType.Common.TopRated, KindMovie) }, onMovieClick)
                }
                if (showShows) {
                    mediaRow("top_t", tTopShows, topShows, loading, false,
                        { onSeeAllClick(MediaType.Common.TopRated, KindTv) }, onTvShowClick)
                }
                if (showMovies) {
                    genreRows("gm", MovieGenreChips, allMovies, R.string.row_genre_movies, onMovieClick)
                }
                if (showShows) {
                    genreRows("gt", TvShowGenreChips, allShows, R.string.row_genre_shows, onTvShowClick)
                }
            }
        }
    }
}

/** Satu baris Netflix: judul + poster. Baris kosong (dan nggak lagi loading) dilewati. */
private fun LazyListScope.mediaRow(
    key: String,
    title: String,
    items: List<PosterItem>,
    loading: Boolean,
    topTen: Boolean,
    onSeeAll: (() -> Unit)?,
    onClick: (Int) -> Unit
) {
    if (items.isEmpty() && !loading) return
    item(key = key) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            NetflixRowTitle(title = title, onSeeAll = onSeeAll)
            NetflixPosterRow(items = items.take(20), isLoading = loading, topTen = topTen, onClick = onClick)
        }
    }
}

/** Baris per genre ("Action Movies", "Drama Shows", ...) dari judul yang sudah ke-load. */
private fun LazyListScope.genreRows(
    keyPrefix: String,
    chips: List<GenreChip>,
    pool: List<PosterItem>,
    @androidx.annotation.StringRes titleFormat: Int,
    onClick: (Int) -> Unit
) {
    chips.drop(1).forEachIndexed { index, chip ->
        val matches = pool.filter { p -> p.genres.any { it.nameResourceId in chip.genreIds } }
        if (matches.size >= 5) {
            item(key = "$keyPrefix$index") {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    NetflixRowTitle(title = stringResource(id = titleFormat, stringResource(id = chip.label)))
                    NetflixPosterRow(items = matches.take(20), isLoading = false, topTen = false, onClick = onClick)
                }
            }
        }
    }
}
