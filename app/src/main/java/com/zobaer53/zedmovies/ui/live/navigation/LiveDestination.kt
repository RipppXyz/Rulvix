package com.zobaer53.zedmovies.ui.live.navigation

import android.content.Intent
import androidx.compose.ui.platform.LocalContext
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.zobaer53.zedmovies.navigation.zedMoviesNavigationDestination
import com.zobaer53.zedmovies.ui.live.LivePlayerActivity
import com.zobaer53.zedmovies.ui.live.LiveRoute

object LiveDestination : zedMoviesNavigationDestination {
    override val route = "live_route"
    override val destination = "live_destination"
}

fun NavGraphBuilder.liveGraph() = composable(route = LiveDestination.route) {
    val context = LocalContext.current
    LiveRoute(
        onChannelClick = { channel ->
            context.startActivity(
                Intent(context, LivePlayerActivity::class.java).apply {
                    putExtra(LivePlayerActivity.ExtraName, channel.name)
                    putExtra(LivePlayerActivity.ExtraUrl, channel.url)
                    putExtra(LivePlayerActivity.ExtraReferrer, channel.referrer)
                    putExtra(LivePlayerActivity.ExtraUserAgent, channel.userAgent)
                }
            )
        }
    )
}
