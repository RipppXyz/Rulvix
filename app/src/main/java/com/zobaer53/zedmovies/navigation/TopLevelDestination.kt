package com.zobaer53.zedmovies.navigation

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.home.navigation.HomeDestination
import com.zobaer53.zedmovies.ui.klip.navigation.KlipDestination
import com.zobaer53.zedmovies.ui.live.navigation.LiveDestination
import com.zobaer53.zedmovies.ui.search.navigation.SearchDestination
import com.zobaer53.zedmovies.ui.settings.navigation.SettingsDestination

/** Tab bawah ala Netflix: Home (film + serial jadi satu), Live TV, Search, Settings. */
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
    Klip(
        route = KlipDestination.route,
        destination = KlipDestination.destination,
        iconResourceId = R.drawable.ic_clips,
        textResourceId = R.string.nav_klip
    ),
    Live(
        route = LiveDestination.route,
        destination = LiveDestination.destination,
        iconResourceId = R.drawable.ic_tv,
        textResourceId = R.string.nav_live
    ),
    Search(
        route = SearchDestination.route,
        destination = SearchDestination.destination,
        iconResourceId = R.drawable.ic_search,
        textResourceId = R.string.nav_search
    ),
    Settings(
        route = SettingsDestination.route,
        destination = SettingsDestination.destination,
        iconResourceId = R.drawable.ic_settings,
        textResourceId = R.string.settings
    )
}
