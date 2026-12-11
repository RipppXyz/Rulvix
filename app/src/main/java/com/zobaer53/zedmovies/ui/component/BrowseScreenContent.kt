package com.zobaer53.zedmovies.ui.component

import com.zobaer53.zedmovies.ui.component.LocalBottomBarPadding
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesSwipeRefresh
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme

/**
 * Shared layout of the Movies and TV Shows tabs: header, genre chips, a 2-column grid with the
 * main list, then a "Popular" row. Movies and TV shows never mix; each tab passes its own lists.
 */
@Composable
fun BrowseScreenContent(
    title: String,
    popularTitle: String,
    mainItems: List<PosterItem>,
    popularItems: List<PosterItem>,
    chips: List<GenreChip>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onItemClick: (Int) -> Unit,
    onSeeAllClick: () -> Unit,
    onSeeAllPopularClick: () -> Unit,
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit,
    modifier: Modifier = Modifier,
    isTv: Boolean = false,
    /** Slot di atas chip genre (dipakai halaman TV Show buat chip All / TV Channels / TV Shows). */
    modeContent: @Composable () -> Unit = {},
    /** Item tambahan di paling atas grid (dipakai TV Show buat baris Live TV Channels). */
    gridHeader: (LazyGridScope.() -> Unit)? = null,
    wishlistViewModel: BrowseWishlistViewModel = hiltViewModel()
) {
    val savedIds by (if (isTv) wishlistViewModel.tvShowIds else wishlistViewModel.movieIds).collectAsStateWithLifecycle()
    var selectedChip by rememberSaveable { mutableIntStateOf(0) }
    val genreIds = chips.getOrNull(selectedChip)?.genreIds.orEmpty()
    fun PosterItem.matches() = genreIds.isEmpty() || genres.any { it.nameResourceId in genreIds }
    val gridItems = mainItems.filter { it.matches() }.distinctBy { it.id }
    val popular = popularItems.filter { it.matches() }.distinctBy { it.id }

    Column(
        modifier = modifier
            .fillMaxSize()
            .redGlow(zedMoviesTheme.colors.accent)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
    ) {
        RulvixHeader(onSearchClick = onSearchClick, onBellClick = onBellClick)
        Spacer(modifier = Modifier.height(16.dp))
        modeContent()
        GenreChipRow(chips = chips, selectedIndex = selectedChip, onSelect = { selectedChip = it })
        ZedMoviesSwipeRefresh(isRefreshing = isLoading, onRefresh = onRefresh) {
            LazyVerticalGrid(
                modifier = Modifier.fillMaxSize(),
                columns = GridCells.Fixed(2),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp + LocalBottomBarPadding.current),
                horizontalArrangement = Arrangement.spacedBy(14.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                gridHeader?.invoke(this)
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildAnnotatedString {
                                withStyle(SpanStyle(color = zedMoviesTheme.colors.accent)) { append(title.take(1)) }
                                withStyle(SpanStyle(color = zedMoviesTheme.colors.textPrimary)) { append(title.drop(1)) }
                            },
                            fontSize = 36.sp,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            modifier = Modifier.clickable(onClick = onSeeAllClick).padding(8.dp),
                            text = stringResource(id = R.string.see_all),
                            style = zedMoviesTheme.typography.regular.h4,
                            color = zedMoviesTheme.colors.accent
                        )
                    }
                }
                if (gridItems.isEmpty() && isLoading) {
                    items(PlaceholderCount) { PosterPlaceholder(width = 170, aspect = 1.2f) }
                }
                itemsIndexed(items = gridItems, key = { _, item -> item.id }) { index, item ->
                    BrowseGridCard(
                        item = item,
                        isTv = isTv,
                        saved = item.id in savedIds,
                        onClick = { onItemClick(item.id) },
                        onToggleWishlist = { wishlistViewModel.toggle(isTv, item.id, item.id in savedIds) },
                        modifier = Modifier
                            .animateItem()
                            .appear(index)
                    )
                }
                if (gridItems.isEmpty() && !isLoading) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 24.dp),
                            text = stringResource(id = R.string.no_movie_results),
                            style = zedMoviesTheme.typography.medium.h4,
                            color = zedMoviesTheme.colors.textSecondary,
                            textAlign = TextAlign.Center
                        )
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Column {
                        Spacer(modifier = Modifier.height(8.dp))
                        SectionHeader(
                            title = popularTitle,
                            onSeeAllClick = onSeeAllPopularClick,
                            horizontalPadding = 0
                        )
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.Top
                    ) {
                        if (popular.isEmpty() && isLoading) {
                            items(PopularPlaceholderCount) { PosterPlaceholder(width = 94, aspect = 0.67f) }
                        } else {
                            items(items = popular, key = { it.id }) { item ->
                                SmallPosterCard(item = item, onClick = { onItemClick(item.id) }, showTitle = true)
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val PlaceholderCount = 6
private const val PopularPlaceholderCount = 4
