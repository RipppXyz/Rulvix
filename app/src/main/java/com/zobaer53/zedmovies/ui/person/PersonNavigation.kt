package com.zobaer53.zedmovies.ui.person

import androidx.compose.runtime.compositionLocalOf
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.navigation.zedMoviesNavigationDestination

object PersonDestination : zedMoviesNavigationDestination {
    override val route = "person_route"
    override val destination = "person_destination"

    const val idArgument = "personId"
    val routeWithArguments = "$route/{$idArgument}"

    fun createNavigationRoute(personId: Int) = "$route/$personId"
}

/** Dipasang di NavHost; dipakai daftar pemeran buat buka halaman aktor tanpa oper callback berlapis. */
val LocalPersonClick = compositionLocalOf<(Int) -> Unit> { {} }

fun NavGraphBuilder.personGraph(
    onBackButtonClick: () -> Unit,
    onMediaClick: (MediaType.Details) -> Unit
) = composable(
    route = PersonDestination.routeWithArguments,
    arguments = listOf(navArgument(PersonDestination.idArgument) { type = NavType.IntType })
) {
    PersonRoute(onBackButtonClick = onBackButtonClick, onMediaClick = onMediaClick)
}
