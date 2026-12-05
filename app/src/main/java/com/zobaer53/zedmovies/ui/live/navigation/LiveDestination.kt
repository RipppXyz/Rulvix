package com.zobaer53.zedmovies.ui.live.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.zobaer53.zedmovies.navigation.zedMoviesNavigationDestination
import com.zobaer53.zedmovies.ui.live.LiveChannelsRoute

/** Halaman daftar channel penuh ("See all" dari baris Live TV Channels di TV Show). */
object LiveDestination : zedMoviesNavigationDestination {
    override val route = "live_channels_route"
    override val destination = "live_channels_destination"
}

fun NavGraphBuilder.liveGraph(onBackButtonClick: () -> Unit) = composable(route = LiveDestination.route) {
    LiveChannelsRoute(onBackButtonClick = onBackButtonClick)
}
