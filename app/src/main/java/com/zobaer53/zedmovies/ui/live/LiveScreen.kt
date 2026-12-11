package com.zobaer53.zedmovies.ui.live

import com.zobaer53.zedmovies.ui.component.liquidGlass
import com.zobaer53.zedmovies.ui.component.LocalBottomBarPadding
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyGridScope
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.ui.res.painterResource
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import com.zobaer53.zedmovies.ui.component.shimmer
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.component.SectionHeader
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesNetworkImage
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesTopAppBar
import com.zobaer53.zedmovies.ui.smallcomponent.zedMoviesBackButton
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme

/** Halaman daftar channel penuh, dengan top bar dan tombol back kayak halaman See all film. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun LiveChannelsRoute(
    onBackButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LiveViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    Scaffold(
        modifier = modifier.fillMaxSize(),
        topBar = {
            zedMoviesTopAppBar(
                titleResourceId = R.string.live_tv_channels,
                navigationIcon = { zedMoviesBackButton(onClick = onBackButtonClick) }
            )
        }
    ) { innerPadding ->
        LiveChannelList(
            state = state,
            onQueryChange = viewModel::onQueryChange,
            onGroupChange = viewModel::onGroupChange,
            onRetry = { viewModel.load(forceRefresh = true) },
            onChannelClick = { launchLivePlayer(context, it) },
            onToggleFavorite = viewModel::toggleFavorite,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding)
        )
    }
}

/** Daftar channel penuh: kolom cari, filter kategori, dan daftar channel. */
@Composable
internal fun LiveChannelList(
    state: LiveUiState,
    onQueryChange: (String) -> Unit,
    onGroupChange: (String?) -> Unit,
    onRetry: () -> Unit,
    onChannelClick: (LiveChannel) -> Unit,
    onToggleFavorite: (LiveChannel) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxSize()) {
        SearchBox(
            query = state.query,
            onQueryChange = onQueryChange,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
        )
        if (state.groups.size > 1) {
            GroupChips(
                groups = state.groups,
                selected = state.group,
                hasFavorites = state.favorites.isNotEmpty(),
                onSelect = onGroupChange
            )
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                state.isLoading && state.channels.isEmpty() ->
                    Column(
                        modifier = Modifier.fillMaxSize().padding(horizontal = 16.dp, vertical = 8.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        repeat(7) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(76.dp)
                                    .clip(RoundedCornerShape(16.dp))
                                    .background(zedMoviesTheme.colors.primaryVariant)
                                    .shimmer()
                            )
                        }
                    }
                state.isError && state.channels.isEmpty() ->
                    CenterMessage(
                        text = stringResource(R.string.live_error),
                        actionText = stringResource(R.string.retry),
                        onAction = onRetry
                    )
                state.visible.isEmpty() ->
                    CenterMessage(text = stringResource(R.string.live_empty))
                else -> LazyColumn(
                    contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp + LocalBottomBarPadding.current),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    items(state.visible, key = { it.key }) { channel ->
                        androidx.compose.foundation.layout.Box(modifier = Modifier.animateItem()) {
                        ChannelRow(
                            channel = channel,
                            isFavorite = channel.key in state.favorites,
                            onToggleFavorite = { onToggleFavorite(channel) },
                            onClick = { onChannelClick(channel) }
                        )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Baris "Live TV Channels" di atas halaman TV Show: kartu channel yang digeser ke samping.
 * Disembunyiin kalau daftar channel belum ada atau gagal dimuat, biar halaman TV Show gak jelek.
 */
internal fun LazyGridScope.liveChannelsSection(
    state: LiveUiState,
    onSeeAll: () -> Unit,
    onChannelClick: (LiveChannel) -> Unit
) {
    if (state.channels.isEmpty()) return
    item(span = { GridItemSpan(maxLineSpan) }) {
        Column {
            SectionHeader(
                title = stringResource(R.string.live_tv_channels),
                onSeeAllClick = onSeeAll,
                horizontalPadding = 0
            )
            LazyRow(
                modifier = Modifier.padding(top = 12.dp, bottom = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(
                    state.channels.sortedByDescending { it.key in state.favorites }.take(MaxRowChannels),
                    key = { it.key }
                ) { channel ->
                    ChannelCard(channel = channel, onClick = { onChannelClick(channel) })
                }
            }
        }
    }
}

private const val MaxRowChannels = 14

@Composable
private fun ChannelCard(channel: LiveChannel, onClick: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .width(130.dp)
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .fillMaxWidth()
                .height(76.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(zedMoviesTheme.colors.primaryVariant)
                .liquidGlass(RoundedCornerShape(14.dp))
        ) {
            if (channel.logo != null) {
                ZedMoviesNetworkImage(
                    model = channel.logo,
                    contentDescription = channel.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(12.dp)
                )
            } else {
                Text(
                    text = channel.name.take(2).uppercase(),
                    style = zedMoviesTheme.typography.semiBold.h3,
                    color = zedMoviesTheme.colors.textSecondary
                )
            }
            Text(
                text = stringResource(if (channel.isWeb) R.string.live_badge_web else R.string.live_badge),
                style = zedMoviesTheme.typography.semiBold.h7,
                color = zedMoviesTheme.colors.accent,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(6.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(zedMoviesTheme.colors.accentContainer)
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        Text(
            text = channel.name,
            style = zedMoviesTheme.typography.medium.h5,
            color = zedMoviesTheme.colors.textPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(top = 6.dp)
        )
    }
}

@Composable
private fun SearchBox(query: String, onQueryChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = query,
        onValueChange = onQueryChange,
        singleLine = true,
        textStyle = zedMoviesTheme.typography.regular.h4.copy(color = zedMoviesTheme.colors.textPrimary),
        cursorBrush = SolidColor(zedMoviesTheme.colors.accent),
        modifier = modifier.fillMaxWidth(),
        decorationBox = { inner ->
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(shape)
                    .background(zedMoviesTheme.colors.primaryVariant)
                    .liquidGlass(shape)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
            ) {
                if (query.isEmpty()) {
                    Text(
                        text = stringResource(R.string.live_search_hint),
                        style = zedMoviesTheme.typography.regular.h4,
                        color = zedMoviesTheme.colors.textSecondary
                    )
                }
                inner()
            }
        }
    )
}

@Composable
private fun GroupChips(
    groups: List<String>,
    selected: String?,
    hasFavorites: Boolean,
    onSelect: (String?) -> Unit
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        item { Chip(text = stringResource(R.string.live_all), selected = selected == null) { onSelect(null) } }
        if (hasFavorites) {
            item {
                Chip(
                    text = "\u2665 " + stringResource(R.string.live_favorites),
                    selected = selected == FavoritesGroup
                ) { onSelect(if (selected == FavoritesGroup) null else FavoritesGroup) }
            }
        }
        items(groups) { group ->
            Chip(text = group, selected = group == selected) { onSelect(if (group == selected) null else group) }
        }
    }
}

@Composable
private fun Chip(text: String, selected: Boolean, onClick: () -> Unit) {
    Text(
        text = text,
        style = zedMoviesTheme.typography.medium.h5,
        color = if (selected) zedMoviesTheme.colors.accent else zedMoviesTheme.colors.textSecondary,
        maxLines = 1,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(
                if (selected) zedMoviesTheme.colors.accentContainer else zedMoviesTheme.colors.primaryVariant
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    )
}

@Composable
private fun ChannelRow(
    channel: LiveChannel,
    isFavorite: Boolean,
    onToggleFavorite: () -> Unit,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .background(zedMoviesTheme.colors.primaryVariant)
            .liquidGlass(RoundedCornerShape(16.dp))
            .clickable(onClick = onClick)
            .padding(12.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier
                .size(width = 76.dp, height = 52.dp)
                .clip(RoundedCornerShape(10.dp))
                .background(zedMoviesTheme.colors.primary)
        ) {
            if (channel.logo != null) {
                ZedMoviesNetworkImage(
                    model = channel.logo,
                    contentDescription = channel.name,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.fillMaxSize().padding(6.dp)
                )
            } else {
                Text(
                    text = channel.name.take(2).uppercase(),
                    style = zedMoviesTheme.typography.semiBold.h3,
                    color = zedMoviesTheme.colors.textSecondary
                )
            }
        }
        Column(modifier = Modifier.weight(1f).padding(horizontal = 12.dp)) {
            Text(
                text = channel.name,
                style = zedMoviesTheme.typography.semiBold.h4,
                color = zedMoviesTheme.colors.textPrimary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(top = 2.dp)) {
                var status by remember(channel.key) { mutableStateOf(LiveStatus.cached(channel.key)) }
                LaunchedEffect(channel.key) {
                    if (status == ChannelStatus.Unknown) status = LiveStatus.check(channel)
                }
                Box(
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .size(8.dp)
                        .clip(RoundedCornerShape(50))
                        .background(
                            when (status) {
                                ChannelStatus.Up -> Color(0xFF3DDC84)
                                ChannelStatus.Down -> zedMoviesTheme.colors.accent
                                ChannelStatus.Unknown -> zedMoviesTheme.colors.textSecondary.copy(alpha = 0.5f)
                            }
                        )
                )
                Text(
                    text = channel.group,
                    style = zedMoviesTheme.typography.regular.h6,
                    color = zedMoviesTheme.colors.textSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
        Text(
            text = stringResource(if (channel.isWeb) R.string.live_badge_web else R.string.live_badge),
            style = zedMoviesTheme.typography.semiBold.h6,
            color = zedMoviesTheme.colors.accent,
            modifier = Modifier
                .clip(RoundedCornerShape(6.dp))
                .background(zedMoviesTheme.colors.accentContainer)
                .padding(horizontal = 8.dp, vertical = 4.dp)
        )
        Icon(
            painter = painterResource(if (isFavorite) R.drawable.ic_heart_filled else R.drawable.ic_heart_outline),
            contentDescription = stringResource(if (isFavorite) R.string.live_fav_remove else R.string.live_fav_add),
            tint = if (isFavorite) zedMoviesTheme.colors.accent else zedMoviesTheme.colors.textSecondary,
            modifier = Modifier
                .padding(start = 6.dp)
                .size(40.dp)
                .clip(RoundedCornerShape(50))
                .clickable(onClick = onToggleFavorite)
                .padding(9.dp)
        )
    }
}

@Composable
private fun CenterMessage(text: String, actionText: String? = null, onAction: () -> Unit = {}) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
        modifier = Modifier.fillMaxSize().padding(32.dp)
    ) {
        Text(
            text = text,
            style = zedMoviesTheme.typography.regular.h4,
            color = zedMoviesTheme.colors.textSecondary,
            textAlign = TextAlign.Center
        )
        if (actionText != null) {
            Text(
                text = actionText,
                style = zedMoviesTheme.typography.semiBold.h4,
                color = zedMoviesTheme.colors.accent,
                modifier = Modifier
                    .padding(top = 16.dp)
                    .clip(RoundedCornerShape(50))
                    .background(zedMoviesTheme.colors.accentContainer)
                    .clickable(onClick = onAction)
                    .padding(horizontal = 24.dp, vertical = 10.dp)
            )
        }
    }
}
