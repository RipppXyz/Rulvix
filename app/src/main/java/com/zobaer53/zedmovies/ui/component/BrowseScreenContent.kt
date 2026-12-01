package com.zobaer53.zedmovies.ui.component

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesSwipeRefresh
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme

/**
 * Shared layout of the Movies and TV Shows tabs: header, genre chips, a 3-column grid with the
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
    modifier: Modifier = Modifier
) {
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
        GenreChipRow(chips = chips, selectedIndex = selectedChip, onSelect = { selectedChip = it })
        ZedMoviesSwipeRefresh(isRefreshing = isLoading, onRefresh = onRefresh) {
            LazyVerticalGrid(
                modifier = Modifier.fillMaxSize(),
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp)
            ) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    SectionHeader(title = title, onSeeAllClick = onSeeAllClick, horizontalPadding = 0)
                }
                if (gridItems.isEmpty() && isLoading) {
                    items(PlaceholderCount) { PosterPlaceholder(width = 112, aspect = 0.74f) }
                }
                itemsIndexed(items = gridItems, key = { _, item -> item.id }) { index, item ->
                    GridPosterCard(
                        item = item,
                        onClick = { onItemClick(item.id) },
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
