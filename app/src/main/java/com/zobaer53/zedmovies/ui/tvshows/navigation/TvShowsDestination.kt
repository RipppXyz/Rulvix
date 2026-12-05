package com.zobaer53.zedmovies.ui.tvshows.navigation

import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.navigation.zedMoviesNavigationDestination
import com.zobaer53.zedmovies.ui.live.launchLivePlayer
import com.zobaer53.zedmovies.ui.tvshows.TvShowsRoute

object TvShowsDestination : zedMoviesNavigationDestination {
    override val route = "tv_shows_route"
    override val destination = "tv_shows_destination"
}

fun NavGraphBuilder.tvShowsGraph(
    onSeeAllClick: (MediaType.Common) -> Unit,
    onSeeAllChannelsClick: () -> Unit,
    onTvShowClick: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit
) = composable(route = TvShowsDestination.route) {
    val context = LocalContext.current
    TvShowsRoute(
        onChannelClick = { launchLivePlayer(context, it) },
        onSeeAllClick = onSeeAllClick,
        onSeeAllChannelsClick = onSeeAllChannelsClick,
        onTvShowClick = onTvShowClick,
        onSearchClick = onSearchClick,
        onBellClick = onBellClick
    )
}
