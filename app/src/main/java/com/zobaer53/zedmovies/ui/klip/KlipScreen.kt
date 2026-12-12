package com.zobaer53.zedmovies.ui.klip

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.ui.component.LocalBottomBarPadding
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesCircularProgressIndicator
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.ui.details.components.InlineTrailer

/** Tab Klip: feed vertikal trailer judul yang lagi tren, geser ke atas buat klip berikutnya. */
@Composable
internal fun KlipRoute(
    onMovieClick: (Int) -> Unit,
    onTvShowClick: (Int) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: KlipViewModel = hiltViewModel()
) {
    val clips by viewModel.clips.collectAsStateWithLifecycle()
    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black)
            .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
    ) {
        if (clips.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                zedMoviesCircularProgressIndicator()
            }
        } else {
            val pagerState = rememberPagerState(pageCount = { clips.size })
            LaunchedEffect(pagerState.currentPage, clips.size) {
                viewModel.ensureTrailer(pagerState.currentPage)
                viewModel.ensureTrailer(pagerState.currentPage + 1)
            }
            VerticalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                key = { clips.getOrNull(it)?.key ?: it }
            ) { page ->
                val clip = clips[page]
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = LocalBottomBarPadding.current),
                    verticalArrangement = Arrangement.Center
                ) {
                    // Cuma klip yang lagi tampil yang diputar; yang lain gambar backdrop.
                    InlineTrailer(
                        trailerKey = if (page == pagerState.currentPage) clip.trailerKey else null,
                        imageUrl = clip.image,
                        title = clip.title,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        text = clip.title,
                        modifier = Modifier.padding(start = 16.dp, end = 16.dp, top = 14.dp),
                        style = zedMoviesTheme.typography.semiBold.h2,
                        color = Color.White,
                        maxLines = 2
                    )
                    Text(
                        text = stringResource(
                            id = if (clip.isTv) R.string.klip_tv else R.string.klip_movie
                        ),
                        modifier = Modifier.padding(start = 16.dp, top = 2.dp),
                        color = zedMoviesTheme.colors.textSecondary,
                        fontSize = 13.sp
                    )
                    Text(
                        text = stringResource(id = R.string.klip_info),
                        modifier = Modifier
                            .padding(start = 16.dp, top = 14.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(Color.White)
                            .clickable { if (clip.isTv) onTvShowClick(clip.id) else onMovieClick(clip.id) }
                            .padding(horizontal = 22.dp, vertical = 9.dp),
                        color = Color.Black,
                        fontWeight = FontWeight.Bold,
                        fontSize = 15.sp
                    )
                }
            }
        }
    }
}
