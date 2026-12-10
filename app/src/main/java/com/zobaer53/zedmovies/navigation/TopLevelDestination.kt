
package com.zobaer53.zedmovies.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.home.navigation.HomeDestination
import com.zobaer53.zedmovies.ui.movies.navigation.MoviesDestination
import com.zobaer53.zedmovies.ui.settings.navigation.SettingsDestination
import com.zobaer53.zedmovies.ui.tvshows.navigation.TvShowsDestination
import com.zobaer53.zedmovies.ui.football.FootballDestination

enum class TopLevelDestination(
    override val route: String,
    override val destination: String,
    @DrawableRes val iconResourceId: Int,
    @StringRes val textResourceId: Int
) : zedMoviesNavigationDestination {
    Home(
        route = HomeDestination.route,
        destination = HomeDestination.destination,
        iconResourceId = R.drawable.ic_home,
        textResourceId = R.string.home
    ),
    Movies(
        route = MoviesDestination.route,
        destination = MoviesDestination.destination,
        iconResourceId = R.drawable.ic_film,
        textResourceId = R.string.movies
    ),
    TvShows(
        route = TvShowsDestination.route,
        destination = TvShowsDestination.destination,
        iconResourceId = R.drawable.ic_tv,
        textResourceId = R.string.tv_shows
    ),
    Football(
        route = FootballDestination.route,
        destination = FootballDestination.destination,
        iconResourceId = R.drawable.ic_football,
        textResourceId = R.string.football
    ),
    Settings(
        route = SettingsDestination.route,
        destination = SettingsDestination.destination,
        iconResourceId = R.drawable.ic_settings,
        textResourceId = R.string.settings
    )
}
