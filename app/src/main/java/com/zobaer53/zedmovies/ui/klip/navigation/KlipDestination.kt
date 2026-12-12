package com.zobaer53.zedmovies.ui.klip.navigation

import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.navigation.zedMoviesNavigationDestination
import com.zobaer53.zedmovies.ui.klip.KlipRoute

object KlipDestination : zedMoviesNavigationDestination {
    override val route = "klip_route"
    override val destination = "klip_destination"
}

fun NavGraphBuilder.klipGraph(onNavigateToDetailsDestination: (MediaType.Details) -> Unit) =
    composable(route = KlipDestination.route) {
        KlipRoute(
            onMovieClick = { onNavigateToDetailsDestination(MediaType.Details.Movie(it)) },
            onTvShowClick = { onNavigateToDetailsDestination(MediaType.Details.TvShow(it)) }
        )
    }
