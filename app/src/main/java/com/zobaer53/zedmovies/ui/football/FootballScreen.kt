package com.zobaer53.zedmovies.ui.football

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import com.zobaer53.zedmovies.ui.live.ChannelStatus
import com.zobaer53.zedmovies.ui.live.LiveStatus
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraphBuilder
import androidx.navigation.compose.composable
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.navigation.zedMoviesNavigationDestination
import com.zobaer53.zedmovies.ui.component.RulvixHeader
import com.zobaer53.zedmovies.ui.component.redGlow
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.ui.live.LiveChannel
import com.zobaer53.zedmovies.ui.live.LiveChannelList
import com.zobaer53.zedmovies.ui.live.LiveViewModel
import com.zobaer53.zedmovies.ui.live.launchLivePlayer

object FootballDestination : zedMoviesNavigationDestination {
    override val route = "football_route"
    override val destination = "football_destination"
}

fun NavGraphBuilder.footballGraph(
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit
) = composable(route = FootballDestination.route) {
    FootballRoute(onSearchClick = onSearchClick, onBellClick = onBellClick)
}

/** Channel yang dianggap olahraga/bola: grupnya atau namanya nyebut sport/bola/soccer/football. */
private fun LiveChannel.isSport(): Boolean {
    val text = (group + " " + name).lowercase()
    return listOf("sport", "bola", "soccer", "football", "liga").any { it in text }
}

/**
 * Tab Football. Isinya channel olahraga gratis dari daftar Live TV (diputar pakai pemutar yang
 * sama). Jadwal, skor, dan klasemen belum ada: kartu di atas bilang terus terang.
 */
@Composable
internal fun FootballRoute(
    onSearchClick: () -> Unit,
    onBellClick: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: LiveViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    // Channel yang sudah dicek dan MATI disembunyiin otomatis dari tab ini (cek bertahap di latar belakang).
    val dead = remember { androidx.compose.runtime.mutableStateMapOf<String, Boolean>() }
    val sportAll = remember(state.channels) { state.channels.filter { it.isSport() } }
    LaunchedEffect(sportAll) {
        sportAll.chunked(8).forEach { batch ->
            batch.map { ch -> async { ch.key to LiveStatus.check(ch) } }.awaitAll().forEach { (key, status) ->
                if (status == ChannelStatus.Down) dead[key] = true
            }
        }
    }
    val sportState = remember(state, dead.size, sportAll) {
        state.copy(channels = sportAll.filter { dead[it.key] != true })
    }
    Column(
        modifier = modifier
            .fillMaxSize()
            .redGlow(zedMoviesTheme.colors.accent)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
    ) {
        RulvixHeader(onSearchClick = onSearchClick, onBellClick = onBellClick)
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier
                .padding(start = 16.dp, end = 16.dp, top = 16.dp)
                .fillMaxWidth()
                .clip(RoundedCornerShape(16.dp))
                .background(zedMoviesTheme.colors.accentContainer)
                .padding(14.dp)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_football),
                contentDescription = null,
                tint = zedMoviesTheme.colors.accent,
                modifier = Modifier.size(32.dp)
            )
            Column(modifier = Modifier.padding(start = 12.dp)) {
                Text(
                    text = stringResource(R.string.football_soon_title),
                    style = zedMoviesTheme.typography.semiBold.h4,
                    color = zedMoviesTheme.colors.textPrimary
                )
                Text(
                    text = stringResource(R.string.football_soon_body),
                    style = zedMoviesTheme.typography.regular.h5,
                    color = zedMoviesTheme.colors.textSecondary,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
        }
        LiveChannelList(
            state = sportState,
            onQueryChange = viewModel::onQueryChange,
            onGroupChange = viewModel::onGroupChange,
            onRetry = { viewModel.load(forceRefresh = true) },
            onChannelClick = { launchLivePlayer(context, it) },
            onToggleFavorite = viewModel::toggleFavorite,
            modifier = Modifier.weight(1f)
        )
    }
}
