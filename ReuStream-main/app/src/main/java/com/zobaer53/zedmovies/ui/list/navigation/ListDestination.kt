

package com.zobaer53.zedmovies.ui.list.navigation

import androidx.lifecycle.SavedStateHandle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.navigation.zedMoviesNavigationDestination
import com.zobaer53.zedmovies.ui.list.ListRoute

object ListDestination : zedMoviesNavigationDestination {
    override val route = "list_route"
    override val destination = "list_destination"

    const val mediaTypeArgument = "mediaType"
    const val kindArgument = "kind"
    const val KindBoth = "both"
    const val KindMovie = "movie"
    const val KindTv = "tv"
    val routeWithArgument = "$route/{$mediaTypeArgument}?$kindArgument={$kindArgument}"

    /** [kind] limits the list to movies or TV shows; the default shows both tabs as before. */
    fun createNavigationRoute(mediaType: MediaType.Common, kind: String = KindBoth) =
        "$route/${mediaType.mediaType}?$kindArgument=$kind"

    fun fromSavedStateHandle(savedStateHandle: SavedStateHandle) = MediaType.Common[
        checkNotNull(savedStateHandle[mediaTypeArgument]) { MediaTypeNullMessage }
    ]
}

fun NavGraphBuilder.listGraph(
    onBackButtonClick: () -> Unit,
    onNavigateToDetailsDestination: (MediaType.Details) -> Unit
) = composable(
    route = ListDestination.routeWithArgument,
    arguments = listOf(
        navArgument(ListDestination.mediaTypeArgument) { type = NavType.StringType },
        navArgument(ListDestination.kindArgument) {
            type = NavType.StringType
            defaultValue = ListDestination.KindBoth
        }
    )
) { entry ->
    ListRoute(
        kind = entry.arguments?.getString(ListDestination.kindArgument) ?: ListDestination.KindBoth,
        onBackButtonClick = onBackButtonClick,
        onMovieClick = { onNavigateToDetailsDestination(MediaType.Details.Movie(it)) },
        onTvShowClick = { onNavigateToDetailsDestination(MediaType.Details.TvShow(it)) }
    )
}

private const val MediaTypeNullMessage = "Media type is null."
