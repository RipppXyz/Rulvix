package com.zobaer53.zedmovies.ui.component

import com.zobaer53.zedmovies.ui.component.LocalBottomBarPadding
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesSwipeRefresh
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme

/** One horizontal row of a TV Shows tab: its title, a "See all" button and the shows. */
data class TvRow(
    val title: String,
    val items: List<PosterItem>,
    val onSeeAllClick: () -> Unit
)

/**
 * TV Shows tab as in the mockup: header, genre chips, then stacked rows
 * (TV Shows, Popular TV Shows, Trending Now), each poster with title, year • genre and HD badge.
 */
@Composable
fun TvBrowseContent(
    rows: List<TvRow>,
    chips: List<GenreChip>,
    isLoading: Boolean,
    onRefresh: () -> Unit,
    onItemClick: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    var selectedChip by rememberSaveable { mutableIntStateOf(0) }
    val genreIds = chips.getOrNull(selectedChip)?.genreIds.orEmpty()
    fun PosterItem.matches() = genreIds.isEmpty() || genres.any { it.nameResourceId in genreIds }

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
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
                contentPadding = PaddingValues(top = 18.dp, bottom = 24.dp + LocalBottomBarPadding.current)
            ) {
                rows.forEach { row ->
                    val shown = row.items.filter { it.matches() }.distinctBy { it.id }
                    item(key = row.title) {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            SectionHeader(title = row.title, onSeeAllClick = row.onSeeAllClick)
                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                contentPadding = PaddingValues(horizontal = 16.dp)
                            ) {
                                if (shown.isEmpty() && isLoading) {
                                    items(count = 4) { PosterPlaceholder(width = TvCardWidth, aspect = 0.74f) }
                                } else {
                                    itemsIndexed(items = shown, key = { _, item -> item.id }) { index, item ->
                                        GridPosterCard(
                                            item = item,
                                            onClick = { onItemClick(item.id) },
                                            modifier = Modifier
                                                .width(TvCardWidth.dp)
                                                .appear(index)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val TvCardWidth = 114
