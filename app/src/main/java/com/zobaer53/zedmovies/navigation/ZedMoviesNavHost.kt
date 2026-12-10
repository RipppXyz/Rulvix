package com.zobaer53.zedmovies.navigation

import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import com.zobaer53.zedmovies.ui.details.navigation.DetailsDestination
import com.zobaer53.zedmovies.ui.details.navigation.detailsGraph
import com.zobaer53.zedmovies.ui.home.navigation.homeGraph
import com.zobaer53.zedmovies.ui.list.navigation.ListDestination
import com.zobaer53.zedmovies.ui.live.navigation.LiveDestination
import com.zobaer53.zedmovies.ui.live.navigation.liveGraph
import com.zobaer53.zedmovies.ui.list.navigation.listGraph
import com.zobaer53.zedmovies.ui.movies.navigation.moviesGraph
import com.zobaer53.zedmovies.ui.notifications.navigation.NotificationsDestination
import com.zobaer53.zedmovies.ui.notifications.navigation.notificationsGraph
import com.zobaer53.zedmovies.ui.settings.navigation.settingsGraph
import com.zobaer53.zedmovies.ui.search.navigation.SearchDestination
import com.zobaer53.zedmovies.ui.search.navigation.searchGraph
import com.zobaer53.zedmovies.ui.tvshows.navigation.tvShowsGraph
import com.zobaer53.zedmovies.ui.person.LocalPersonClick
import com.zobaer53.zedmovies.ui.person.PersonDestination
import com.zobaer53.zedmovies.ui.person.personGraph
import com.zobaer53.zedmovies.ui.webview.WebViewActivity
import com.zobaer53.zedmovies.ui.wishlist.navigation.WishlistDestination
import com.zobaer53.zedmovies.ui.wishlist.navigation.wishlistGraph
import com.zobaer53.zedmovies.ui.football.footballGraph
import com.zobaer53.zedmovies.ui.component.LocalOpenWishlist

@Composable
fun ZedMoviesNavHost(
    navController: NavHostController,
    startDestination: zedMoviesNavigationDestination,
    onNavigateToDestination: (zedMoviesNavigationDestination, String) -> Unit,
    onBackClick: () -> Unit,
    onShowMessage: (String) -> Unit,
    onSetSystemBarsColorTransparent: () -> Unit,
    onResetSystemBarsColor: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val openDetails: (com.zobaer53.zedmovies.data.model.MediaType.Details) -> Unit = {
        if (it is com.zobaer53.zedmovies.data.model.MediaType.Details.TvShow && it.id !in ReleaseGate.unreleasedTvIds) {
            // TV show: lewatin halaman detail, langsung ke halaman series (daftar episode).
            context.startActivity(
                Intent(context, WebViewActivity::class.java).apply {
                    putExtra("type", "tv")
                    putExtra("tmdbId", it.id)
                }
            )
        } else {
            onNavigateToDestination(DetailsDestination, DetailsDestination.createNavigationRoute(it))
        }
    }
    val openPerson: (Int) -> Unit = {
        onNavigateToDestination(PersonDestination, PersonDestination.createNavigationRoute(it))
    }
    val openSearch = { onNavigateToDestination(SearchDestination, SearchDestination.route) }
    val openNotifications =
        { onNavigateToDestination(NotificationsDestination, NotificationsDestination.route) }

    val openWishlist = { onNavigateToDestination(WishlistDestination, WishlistDestination.route) }
    CompositionLocalProvider(LocalPersonClick provides openPerson, LocalOpenWishlist provides openWishlist) {
    NavHost(
        modifier = modifier,
        navController = navController,
        startDestination = startDestination.route,
        enterTransition = {
            if (isTabSwitch()) {
                // Tabs cross-fade with a tiny zoom, the incoming screen waiting for the outgoing one.
                fadeIn(tween(280, delayMillis = 90, easing = LinearOutSlowInEasing)) +
                    scaleIn(initialScale = 0.96f, animationSpec = tween(320, delayMillis = 90, easing = Emphasized))
            } else {
                slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(380, easing = Emphasized),
                    initialOffset = { it / 4 }
                ) + fadeIn(tween(300))
            }
        },
        exitTransition = {
            if (isTabSwitch()) {
                fadeOut(tween(90))
            } else {
                slideOutOfContainer(
                    AnimatedContentTransitionScope.SlideDirection.Left,
                    animationSpec = tween(380, easing = Emphasized),
                    targetOffset = { it / 6 }
                ) + fadeOut(tween(220))
            }
        },
        popEnterTransition = {
            slideIntoContainer(
                AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(380, easing = Emphasized),
                initialOffset = { it / 6 }
            ) + fadeIn(tween(300))
        },
        popExitTransition = {
            slideOutOfContainer(
                AnimatedContentTransitionScope.SlideDirection.Right,
                animationSpec = tween(380, easing = Emphasized),
                targetOffset = { it / 4 }
            ) + fadeOut(tween(220))
        }
    ) {
        homeGraph(
            onNavigateToListDestination = { type, kind ->
                onNavigateToDestination(ListDestination, ListDestination.createNavigationRoute(type, kind))
            },
            onNavigateToDetailsDestination = openDetails,
            onSearchClick = openSearch,
            onBellClick = openNotifications
        )
        moviesGraph(
            onSeeAllClick = {
                onNavigateToDestination(
                    ListDestination,
                    ListDestination.createNavigationRoute(it, ListDestination.KindMovie)
                )
            },
            onMovieClick = { openDetails(com.zobaer53.zedmovies.data.model.MediaType.Details.Movie(it)) },
            onSearchClick = openSearch,
            onBellClick = openNotifications
        )
        tvShowsGraph(
            onSeeAllClick = {
                onNavigateToDestination(
                    ListDestination,
                    ListDestination.createNavigationRoute(it, ListDestination.KindTv)
                )
            },
            onSeeAllChannelsClick = { onNavigateToDestination(LiveDestination, LiveDestination.route) },
            onTvShowClick = { openDetails(com.zobaer53.zedmovies.data.model.MediaType.Details.TvShow(it)) },
            onSearchClick = openSearch,
            onBellClick = openNotifications
        )
        liveGraph(onBackButtonClick = onBackClick)
        searchGraph(
            onBackButtonClick = onBackClick,
            onNavigateToListDestination = {
                onNavigateToDestination(ListDestination, ListDestination.createNavigationRoute(it))
            },
            onNavigateToDetailsDestination = openDetails
        )
        settingsGraph()
        wishlistGraph(
            onBackButtonClick = onBackClick,
            onNavigateToDetailsDestination = openDetails
        )
        footballGraph(onSearchClick = openSearch, onBellClick = openNotifications)
        notificationsGraph(
            onBackButtonClick = onBackClick,
            onMovieClick = { openDetails(com.zobaer53.zedmovies.data.model.MediaType.Details.Movie(it)) },
            onTvShowClick = { openDetails(com.zobaer53.zedmovies.data.model.MediaType.Details.TvShow(it)) }
        )
        listGraph(
            onBackButtonClick = onBackClick,
            onNavigateToDetailsDestination = openDetails
        )
        detailsGraph(
            onBackButtonClick = onBackClick,
            onShowMessage = onShowMessage,
            onSetSystemBarsColorTransparent = onSetSystemBarsColorTransparent,
            onResetSystemBarsColor = onResetSystemBarsColor
        )
        personGraph(
            onBackButtonClick = onBackClick,
            onMediaClick = openDetails
        )
    }
    }
}

private val Emphasized = CubicBezierEasing(0.2f, 0f, 0f, 1f)

private val TopLevelRoutes = TopLevelDestination.values().map { it.route }.toSet()

/** True when the user moved between two bottom-bar tabs, rather than going deeper or back. */
private fun AnimatedContentTransitionScope<NavBackStackEntry>.isTabSwitch() =
    initialState.destination.route in TopLevelRoutes && targetState.destination.route in TopLevelRoutes
