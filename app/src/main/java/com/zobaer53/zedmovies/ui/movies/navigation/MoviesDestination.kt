package com.zobaer53.zedmovies.ui.movies.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.navigation.zedMoviesNavigationDestination
import com.zobaer53.zedmovies.ui.movies.MoviesRoute

object MoviesDestination : zedMoviesNavigationDestination {
    override val route = "movies_route"
    override val destination = "movies_destination"
}

fun NavGraphBuilder.moviesGraph(
    onSeeAllClick: (MediaType.Common) -> Unit,
    onMovieClick: (Int) -> Unit,
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit
) = composable(route = MoviesDestination.route) {
    MoviesRoute(
        onSeeAllClick = onSeeAllClick,
        onMovieClick = onMovieClick,
        onSearchClick = onSearchClick,
        onBellClick = onBellClick
    )
}
