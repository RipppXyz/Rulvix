

package com.zobaer53.zedmovies.ui.search

import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import android.content.Intent
import android.speech.RecognizerIntent
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.delay
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.material3.Icon
import androidx.compose.runtime.remember
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.paging.LoadState
import com.zobaer53.zedmovies.ui.component.PosterItem
import com.zobaer53.zedmovies.ui.component.isRecent
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesNetworkImage
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesCircularProgressIndicator
import com.zobaer53.zedmovies.ui.home.component.NetflixPoster
import com.zobaer53.zedmovies.ui.home.component.NetflixRowTitle
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.paging.compose.LazyPagingItems
import androidx.paging.compose.collectAsLazyPagingItems
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesIconButton
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesSwipeRefresh
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesTextField
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.data.model.ActiveFilter
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.data.model.Movie
import com.zobaer53.zedmovies.data.model.SearchFilters
import com.zobaer53.zedmovies.data.model.TvShow
import com.zobaer53.zedmovies.ui.smallcomponent.MediaTabPager
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.smallcomponent.MoviesAndTvShowsContainer
import com.zobaer53.zedmovies.ui.smallcomponent.MoviesContainer
import com.zobaer53.zedmovies.ui.smallcomponent.SearchResultsContainer
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesMessage
import com.zobaer53.zedmovies.ui.smallcomponent.TvShowsContainer
import com.zobaer53.zedmovies.ui.smallcomponent.mapper.asUserMessage
import com.zobaer53.zedmovies.ui.smallcomponent.zedMoviesCenteredError

@Composable
internal fun SearchRoute(
    onBackClick: () -> Unit,
    onSeeAllClick: (MediaType.Common) -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val searchMovies = uiState.searchMovies.collectAsLazyPagingItems()
    val searchTvShows = uiState.searchTvShows.collectAsLazyPagingItems()
    SearchScreen(
        modifier = modifier,
        onBackClick = onBackClick,
        uiState = uiState,
        searchMovies = searchMovies,
        searchTvShows = searchTvShows,
        onRefresh = { viewModel.onEvent(SearchEvent.Refresh) },
        onQueryChange = { viewModel.onEvent(SearchEvent.ChangeQuery(it)) },
        onApplyFilters = { viewModel.onEvent(SearchEvent.ApplyFilters(it)) },
        onRemoveFilter = { viewModel.onEvent(SearchEvent.RemoveFilter(it)) },
        onResetFilters = { viewModel.onEvent(SearchEvent.ResetFilters) },
        onLoadFilterOptions = { viewModel.onEvent(SearchEvent.LoadFilterOptions) },
        onSeeAllClick = onSeeAllClick,
        onMovieClick = onMovieClick,
        onTvShowClick = onTvShowClick,
        onRetry = { viewModel.onEvent(SearchEvent.Retry) },
        onOfflineModeClick = { viewModel.onEvent(SearchEvent.ClearError) },
        onNoResults = { viewModel.onEvent(SearchEvent.NoResults) }
    )
}

@Suppress("LongParameterList")
@OptIn(ExperimentalAnimationApi::class)
@Composable
private fun SearchScreen(
    onBackClick: () -> Unit,
    uiState: SearchUiState,
    searchMovies: LazyPagingItems<Movie>,
    searchTvShows: LazyPagingItems<TvShow>,
    onRefresh: () -> Unit,
    onQueryChange: (String) -> Unit,
    onApplyFilters: (SearchFilters) -> Unit,
    onRemoveFilter: (ActiveFilter) -> Unit,
    onResetFilters: () -> Unit,
    onLoadFilterOptions: () -> Unit,
    onSeeAllClick: (MediaType.Common) -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    onRetry: () -> Unit,
    onOfflineModeClick: () -> Unit,
    onNoResults: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isFiltersSheetOpen by rememberSaveable { mutableStateOf(false) }
    // True setelah tombol cari di keyboard ditekan: hasil tampil sebagai baris poster (ala Netflix).
    var submitted by rememberSaveable { mutableStateOf(false) }
    var focused by remember { mutableStateOf(false) }
    val context = LocalContext.current
    val changeQuery: (String) -> Unit = {
        submitted = false
        onQueryChange(it)
    }
    val speech = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
        val text = result.data?.getStringArrayListExtra(RecognizerIntent.EXTRA_RESULTS)?.firstOrNull()
        if (!text.isNullOrBlank()) {
            changeQuery(text)
            submitted = true
        }
    }
    val startVoice = {
        try {
            speech.launch(
                Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH)
                    .putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            )
        } catch (e: Exception) {
            Toast.makeText(context, R.string.voice_unavailable, Toast.LENGTH_SHORT).show()
        }
    }
    val focusManager = androidx.compose.ui.platform.LocalFocusManager.current
    val activeFilters = uiState.filters.activeFilters
    if (isFiltersSheetOpen) {
        FiltersSheet(
            filters = uiState.filters,
            isSearchTextEntered = uiState.query.isNotBlank(),
            options = uiState.filterOptions,
            isOptionsLoading = uiState.isFilterOptionsLoading,
            optionsError = uiState.filterOptionsError,
            onLoadOptions = onLoadFilterOptions,
            onApply = onApplyFilters,
            onDismiss = { isFiltersSheetOpen = false }
        )
    }
    Column(
        modifier = modifier
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .fillMaxSize()
            // Keyboard muncul: navbar ketutup keyboard (ala Netflix), jadi jatah navbar dibuang.
            .padding(
                bottom = if (WindowInsets.ime.getBottom(androidx.compose.ui.platform.LocalDensity.current) > 0) {
                    0.dp
                } else {
                    com.zobaer53.zedmovies.ui.component.LocalBottomBarPadding.current
                }
            )
    ) {
        if (!focused && uiState.query.isEmpty()) {
            Text(
                text = stringResource(id = R.string.nav_search),
                modifier = Modifier.padding(start = 14.dp, top = 8.dp, bottom = 10.dp),
                style = zedMoviesTheme.typography.semiBold.h2,
                color = zedMoviesTheme.colors.textPrimary
            )
        }
        SearchTextField(
            modifier = Modifier.fillMaxWidth(),
            query = uiState.query,
            focused = focused,
            onFocusChange = { focused = it },
            onQueryChange = changeQuery,
            onSubmit = { submitted = true },
            onBack = {
                changeQuery("")
                focusManager.clearFocus()
            },
            onMic = { startVoice() }
        )
        AnimatedVisibility(visible = activeFilters.isNotEmpty()) {
            Column(modifier = Modifier.padding(bottom = zedMoviesTheme.spacing.small)) {
                ActiveFiltersRow(
                    filters = activeFilters,
                    onRemove = onRemoveFilter,
                    onClearAll = onResetFilters
                )
                if (uiState.query.isNotBlank() && uiState.filters.hasSearchIgnoredFilters) {
                    Text(
                        modifier = Modifier.padding(horizontal = zedMoviesTheme.spacing.extraMedium),
                        text = stringResource(id = R.string.filters_search_ignored_hint),
                        style = zedMoviesTheme.typography.regular.h6,
                        color = zedMoviesTheme.colors.textSecondary
                    )
                }
            }
        }
        AnimatedContent(targetState = uiState.isSearching, label = "") { isSearching ->
            if (isSearching) {
                val isFiltered = uiState.filters.isActive
                val noMovies = uiState.unmatchableMovieGenres.isNotEmpty()
                val noTv = uiState.unmatchableTvShowGenres.isNotEmpty()
                if (noMovies && noTv) {
                    NoFilterResults(
                        modifier = Modifier.fillMaxSize(),
                        onClearFilters = onResetFilters,
                        unmatchableGenres = uiState.unmatchableMovieGenres
                    )
                } else if (uiState.query.isBlank()) {
                    // Cuma filter (tanpa kata kunci): daftar hasil filter seperti biasa.
                    SearchResultsContainer(
                        movies = searchMovies,
                        tvShows = searchTvShows,
                        onMovieClick = onMovieClick,
                        onTvShowClick = onTvShowClick,
                        showMovies = !noMovies,
                        showTvShows = !noTv,
                        emptyContent = {
                            NoFilterResults(
                                modifier = Modifier.fillParentMaxSize(),
                                onClearFilters = onResetFilters
                            )
                        }
                    )
                } else {
                    NetflixSearchResults(
                        movies = searchMovies,
                        tvShows = searchTvShows,
                        showMovies = !noMovies,
                        showTvShows = !noTv,
                        submitted = submitted,
                        correctedQuery = uiState.correctedQuery,
                        canCorrect = !uiState.fuzzyExhausted && uiState.query.trim().length >= 5,
                        onNoResults = onNoResults,
                        onMovieClick = onMovieClick,
                        onTvShowClick = onTvShowClick,
                        emptyContent = {
                            if (isFiltered) {
                                NoFilterResults(
                                    modifier = Modifier.fillMaxSize(),
                                    onClearFilters = onResetFilters
                                )
                            } else {
                                zedMoviesMessage(
                                    modifier = Modifier.fillMaxSize(),
                                    messageResourceId = R.string.search_no_results,
                                    imageResourceId = R.drawable.no_search_results
                                )
                            }
                        }
                    )
                }
            } else {
                ZedMoviesSwipeRefresh(
                    isRefreshing = uiState.isLoading,
                    onRefresh = onRefresh
                ) {
                    val recommendations = remember(uiState.movies, uiState.tvShows) {
                        recommendationHits(uiState.movies, uiState.tvShows)
                    }
                    if (uiState.error != null && recommendations.isEmpty()) {
                        zedMoviesCenteredError(
                            errorMessage = uiState.error.asUserMessage(),
                            onRetry = onRetry,
                            shouldShowOfflineMode = uiState.isOfflineModeAvailable,
                            onOfflineModeClick = onOfflineModeClick
                        )
                    } else if (recommendations.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            zedMoviesCircularProgressIndicator()
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(bottom = zedMoviesTheme.spacing.extraMedium)
                        ) {
                            item(key = "recommendations_title") {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    NetflixRowTitle(
                                        title = stringResource(id = R.string.search_recommendations),
                                        modifier = Modifier.weight(1f)
                                    )
                                    FiltersButton(
                                        activeCount = activeFilters.size,
                                        onClick = { isFiltersSheetOpen = true }
                                    )
                                }
                            }
                            items(recommendations, key = { it.key }) { hit ->
                                HitListRow(hit = hit, onClick = { openHit(hit, onMovieClick, onTvShowClick) })
                            }
                        }
                    }
                }
            }
        }
    }
}

/** Satu judul (film atau serial) di daftar pencarian. */
private data class Hit(
    val id: Int,
    val title: String,
    val image: String?,
    val poster: String?,
    val isTv: Boolean,
    val genres: List<Int> = emptyList(),
    val isNew: Boolean = false
) {
    val key: String get() = (if (isTv) "t" else "m") + id
}

private fun Movie.toHit() = Hit(
    id, title, backdropPath ?: posterPath, posterPath, false,
    genres.map { it.nameResourceId }, releaseDate.isRecent()
)

private fun TvShow.toHit() = Hit(
    id, name, backdropPath ?: posterPath, posterPath, true,
    genres.map { it.nameResourceId }, firstAirDate.isRecent()
)

private fun openHit(hit: Hit, onMovieClick: (Int) -> Unit, onTvShowClick: (Int) -> Unit) {
    if (hit.isTv) onTvShowClick(hit.id) else onMovieClick(hit.id)
}

/** Selang-seling film dan serial supaya daftar campur. */
private fun interleave(first: List<Hit>, second: List<Hit>): List<Hit> {
    val out = ArrayList<Hit>(first.size + second.size)
    for (i in 0 until maxOf(first.size, second.size)) {
        if (i < first.size) out += first[i]
        if (i < second.size) out += second[i]
    }
    return out.distinctBy { it.key }
}

/** Rekomendasi sebelum mengetik: yang lagi tren dulu, lalu jelajahi. */
private fun recommendationHits(
    movies: Map<MediaType.Movie, List<Movie>>,
    tvShows: Map<MediaType.TvShow, List<TvShow>>
): List<Hit> {
    val trending = interleave(
        movies[MediaType.Movie.Trending].orEmpty().map { it.toHit() },
        tvShows[MediaType.TvShow.Trending].orEmpty().map { it.toHit() }
    )
    val discover = interleave(
        movies[MediaType.Movie.Discover].orEmpty().map { it.toHit() },
        tvShows[MediaType.TvShow.Discover].orEmpty().map { it.toHit() }
    )
    return (trending + discover).distinctBy { it.key }.take(30)
}

/**
 * Hasil pencarian ala Netflix. Selama mengetik: daftar judul (gambar landscape, judul, tombol play).
 * Setelah tombol cari ditekan ([submitted]): baris poster (Hasil Teratas, Film, Serial TV).
 */
@Composable
private fun NetflixSearchResults(
    movies: LazyPagingItems<Movie>,
    tvShows: LazyPagingItems<TvShow>,
    showMovies: Boolean,
    showTvShows: Boolean,
    submitted: Boolean,
    correctedQuery: String?,
    canCorrect: Boolean,
    onNoResults: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    emptyContent: @Composable () -> Unit
) {
    val movieHits = if (showMovies) {
        movies.itemSnapshotList.filterNotNull().map { it.toHit() }.distinctBy { it.key }
    } else {
        emptyList()
    }
    val tvHits = if (showTvShows) {
        tvShows.itemSnapshotList.filterNotNull().map { it.toHit() }.distinctBy { it.key }
    } else {
        emptyList()
    }
    val loading = (showMovies && movies.loadState.refresh is LoadState.Loading) ||
        (showTvShows && tvShows.loadState.refresh is LoadState.Loading)
    val all = interleave(movieHits, tvHits)
    val empty = all.isEmpty() && !loading
    // Nggak ada hasil: tunggu sebentar, lalu coba ejaan lain (typo kayak "sapiderman").
    LaunchedEffect(empty, correctedQuery, canCorrect) {
        if (empty && canCorrect) {
            delay(1000)
            onNoResults()
        }
    }
    val genreRows = remember(all) {
        all.flatMap { h -> h.genres.map { g -> g to h } }
            .groupBy({ it.first }, { it.second })
            .entries.filter { it.value.size >= 3 }
            .sortedByDescending { it.value.size }
            .take(3)
    }
    when {
        all.isEmpty() && loading -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            zedMoviesCircularProgressIndicator()
        }
        all.isEmpty() && canCorrect && correctedQuery != null -> Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            zedMoviesCircularProgressIndicator()
        }
        all.isEmpty() -> emptyContent()
        submitted -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(zedMoviesTheme.spacing.small),
            contentPadding = PaddingValues(bottom = zedMoviesTheme.spacing.extraMedium)
        ) {
            item(key = "top") {
                HitPosterRow(
                    title = stringResource(id = R.string.search_top_results),
                    hits = all.take(20),
                    onClick = { openHit(it, onMovieClick, onTvShowClick) }
                )
            }
            if (movieHits.isNotEmpty()) {
                item(key = "movies") {
                    HitPosterRow(
                        title = stringResource(id = R.string.movies),
                        hits = movieHits,
                        onClick = { openHit(it, onMovieClick, onTvShowClick) }
                    )
                }
            }
            items(genreRows, key = { "g" + it.key }) { row ->
                HitPosterRow(
                    title = stringResource(id = row.key),
                    hits = row.value,
                    onClick = { openHit(it, onMovieClick, onTvShowClick) }
                )
            }
            if (tvHits.isNotEmpty()) {
                item(key = "tv") {
                    HitPosterRow(
                        title = stringResource(id = R.string.tv_shows),
                        hits = tvHits,
                        onClick = { openHit(it, onMovieClick, onTvShowClick) }
                    )
                }
            }
        }
        else -> LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(bottom = zedMoviesTheme.spacing.extraMedium)
        ) {
            items(all.take(30), key = { it.key }) { hit ->
                HitListRow(hit = hit, onClick = { openHit(hit, onMovieClick, onTvShowClick) })
            }
        }
    }
}

@Composable
private fun HitPosterRow(title: String, hits: List<Hit>, onClick: (Hit) -> Unit) {
    Column {
        NetflixRowTitle(title = title)
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(horizontal = 12.dp)
        ) {
            items(hits, key = { it.key }) { hit ->
                NetflixPoster(
                    item = PosterItem(
                        id = hit.id,
                        title = hit.title,
                        year = "",
                        genres = emptyList(),
                        posterPath = hit.poster,
                        isNew = hit.isNew
                    ),
                    onClick = { onClick(hit) }
                )
            }
        }
    }
}

/** Baris daftar: gambar landscape, judul, tombol play bulat di kanan. */
@Composable
private fun HitListRow(hit: Hit, onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        ZedMoviesNetworkImage(
            modifier = Modifier
                .width(140.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(4.dp)),
            model = hit.image,
            contentDescription = hit.title
        )
        Text(
            text = hit.title,
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 12.dp),
            style = zedMoviesTheme.typography.medium.h5.copy(fontSize = 16.sp, fontWeight = FontWeight.Bold),
            color = zedMoviesTheme.colors.textPrimary,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .border(1.5.dp, Color.White.copy(alpha = 0.85f), CircleShape)
        ) {
            Icon(
                painter = painterResource(id = R.drawable.ic_play),
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
private fun SearchTextField(
    query: String,
    focused: Boolean,
    onFocusChange: (Boolean) -> Unit,
    onQueryChange: (String) -> Unit,
    onSubmit: () -> Unit,
    onBack: () -> Unit,
    onMic: () -> Unit,
    modifier: Modifier = Modifier,
    focusManager: FocusManager = LocalFocusManager.current
) {
    // Bar polos ala Netflix. Panah kembali: pas belum fokus dan kosong, atau pas lagi ngetik; selain itu ikon cari.
    val showArrow = (!focused && query.isEmpty()) || (focused && query.isNotEmpty())
    androidx.compose.foundation.text.BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        modifier = modifier
            .fillMaxWidth()
            .onFocusChanged { onFocusChange(it.isFocused) },
        singleLine = true,
        textStyle = androidx.compose.ui.text.TextStyle(
            color = zedMoviesTheme.colors.textPrimary,
            fontSize = 16.sp
        ),
        cursorBrush = androidx.compose.ui.graphics.SolidColor(zedMoviesTheme.colors.accent),
        keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Sentences,
            imeAction = ImeAction.Search
        ),
        keyboardActions = KeyboardActions(onSearch = {
            onSubmit()
            focusManager.clearFocus()
        }),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp)
                    .background(zedMoviesTheme.colors.primaryVariant)
                    .padding(start = 14.dp, end = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    painter = painterResource(id = if (showArrow) R.drawable.ic_arrow_back else R.drawable.ic_search),
                    contentDescription = stringResource(id = R.string.nav_search),
                    tint = zedMoviesTheme.colors.textSecondary,
                    modifier = Modifier
                        .size(24.dp)
                        .clickable(enabled = showArrow, onClick = onBack)
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                    contentAlignment = Alignment.CenterStart
                ) {
                    if (query.isEmpty()) {
                        Text(
                            text = stringResource(id = R.string.search_placeholder),
                            color = zedMoviesTheme.colors.textSecondary,
                            fontSize = 16.sp,
                            maxLines = 1
                        )
                    }
                    inner()
                }
                if (query.isNotEmpty()) {
                    zedMoviesIconButton(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(id = R.string.clear),
                        onClick = { onQueryChange("") }
                    )
                } else {
                    zedMoviesIconButton(
                        iconResourceId = R.drawable.ic_mic,
                        contentDescription = stringResource(id = R.string.voice_search),
                        onClick = onMic
                    )
                }
            }
        }
    )
}
