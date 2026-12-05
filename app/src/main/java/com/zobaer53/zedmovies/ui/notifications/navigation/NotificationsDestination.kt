package com.zobaer53.zedmovies.ui.notifications.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.zobaer53.zedmovies.navigation.zedMoviesNavigationDestination
import com.zobaer53.zedmovies.ui.notifications.NotificationsRoute

object NotificationsDestination : zedMoviesNavigationDestination {
    override val route = "notifications_route"
    override val destination = "notifications_destination"
}

fun NavGraphBuilder.notificationsGraph(
    onBackButtonClick: () -> Unit,
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit
) = composable(route = NotificationsDestination.route) {
    NotificationsRoute(
        onBackClick = onBackButtonClick,
        onMovieClick = onMovieClick,
        onTvShowClick = onTvShowClick
    )
}
