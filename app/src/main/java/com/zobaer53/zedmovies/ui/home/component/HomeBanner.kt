package com.zobaer53.zedmovies.ui.home.component

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.data.common.result.ZedMoviesResult
import com.zobaer53.zedmovies.data.datastore.PreferencesDataStoreDataSource
import com.zobaer53.zedmovies.data.mapper.asGenreModels
import com.zobaer53.zedmovies.data.model.Genre
import com.zobaer53.zedmovies.data.model.ReleaseUnlockDelayDays
import com.zobaer53.zedmovies.data.network.api.zedMoviesApi
import com.zobaer53.zedmovies.ui.smallcomponent.mapper.asGenres
import com.zobaer53.zedmovies.navigation.ReleaseGate
import com.zobaer53.zedmovies.ui.component.AgeRatings
import com.zobaer53.zedmovies.ui.component.BrowseWishlistViewModel
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesNetworkImage
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.ui.webview.WebViewActivity
import dagger.hilt.android.lifecycle.HiltViewModel
import java.time.LocalDate
import javax.inject.Inject
import kotlin.math.roundToInt
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

data class BannerItem(
    val id: Int,
    val isTv: Boolean,
    val title: String,
    val backdropPath: String,
    val genres: List<Genre>,
    /** Belum rilis (atau tanpa tanggal) = tombol Play terkunci, sama kayak di halaman detail. */
    val released: Boolean
)

/** Banner beranda: 5 judul (film atau serial) yang paling ramai ditonton HARI INI di TMDB. */
@HiltViewModel
class HomeBannerViewModel @Inject constructor(
    private val api: zedMoviesApi,
    private val preferences: PreferencesDataStoreDataSource
) : ViewModel() {

    private val _items = MutableStateFlow<List<BannerItem>>(emptyList())
    val items: StateFlow<List<BannerItem>> = _items.asStateFlow()

    private val _loading = MutableStateFlow(true)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    init {
        load()
    }

    fun load() {
        viewModelScope.launch {
            _loading.value = true
            try {
                val language = preferences.getContentLanguage().first()
                val result = api.trendingService.getAllToday(language)
                if (result is ZedMoviesResult.Success) {
                    val banners = result.value.results
                        .filter { (it.mediaType == "movie" || it.mediaType == "tv") && !it.backdropPath.isNullOrBlank() }
                        .take(5)
                        .map {
                            BannerItem(
                                id = it.id,
                                isTv = it.mediaType == "tv",
                                title = (if (it.mediaType == "tv") it.name else it.title) ?: it.title ?: it.name ?: "",
                                backdropPath = it.backdropPath.orEmpty(),
                                genres = it.genreIds.asGenreModels().asGenres(),
                                released = isReleased(if (it.mediaType == "tv") it.firstAirDate else it.releaseDate)
                            )
                        }
                    ReleaseGate.unreleasedTvIds = banners.filter { it.isTv && !it.released }.map { it.id }.toSet()
                    if (banners.isNotEmpty()) _items.value = banners
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // gagal: banner lama (kalau ada) tetap tampil
            } finally {
                _loading.value = false
            }
        }
    }
}

private fun isReleased(date: String?): Boolean = try {
    !date.isNullOrBlank() &&
        !LocalDate.parse(date).plusDays(ReleaseUnlockDelayDays).isAfter(LocalDate.now())
} catch (e: Exception) {
    false
}

private val BannerShape = RoundedCornerShape(24.dp)

@Composable
fun HomeBanner(
    onOpen: (BannerItem) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeBannerViewModel = hiltViewModel(),
    wishlistViewModel: BrowseWishlistViewModel = hiltViewModel()
) {
    val items by viewModel.items.collectAsStateWithLifecycle()
    val loading by viewModel.loading.collectAsStateWithLifecycle()
    val movieIds by wishlistViewModel.movieIds.collectAsStateWithLifecycle()
    val tvIds by wishlistViewModel.tvShowIds.collectAsStateWithLifecycle()
    val context = LocalContext.current

    if (items.isEmpty()) {
        if (loading) {
            Box(
                modifier = modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth()
                    .aspectRatio(1.6f)
                    .clip(BannerShape)
                    .background(zedMoviesTheme.colors.primaryVariant)
            )
        }
        return
    }

    val pagerState = rememberPagerState(pageCount = { items.size })
    LaunchedEffect(items.size) {
        while (items.size > 1) {
            delay(5_000)
            if (!pagerState.isScrollInProgress) {
                pagerState.animateScrollToPage((pagerState.currentPage + 1) % items.size)
            }
        }
    }

    Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
        HorizontalPager(
            state = pagerState,
            contentPadding = PaddingValues(horizontal = 16.dp),
            pageSpacing = 12.dp
        ) { page ->
            val item = items[page]
            val saved = if (item.isTv) item.id in tvIds else item.id in movieIds
            BannerCard(
                item = item,
                saved = saved,
                onOpen = { onOpen(item) },
                onPlay = {
                    context.startActivity(
                        Intent(context, WebViewActivity::class.java).apply {
                            putExtra("type", if (item.isTv) "tv" else "movie")
                            putExtra("tmdbId", item.id)
                        }
                    )
                },
                onToggleWishlist = { wishlistViewModel.toggle(item.isTv, item.id, saved) }
            )
        }
        Spacer(modifier = Modifier.height(10.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
            repeat(items.size) { index ->
                val selected = pagerState.currentPage == index
                val dotWidth by animateDpAsState(if (selected) 22.dp else 6.dp, label = "bannerDot")
                Box(
                    modifier = Modifier
                        .height(6.dp)
                        .width(dotWidth)
                        .clip(CircleShape)
                        .background(
                            if (selected) zedMoviesTheme.colors.accent
                            else zedMoviesTheme.colors.textSecondary.copy(alpha = 0.4f)
                        )
                )
            }
        }
    }
}

@Composable
private fun BannerCard(
    item: BannerItem,
    saved: Boolean,
    onOpen: () -> Unit,
    onPlay: () -> Unit,
    onToggleWishlist: () -> Unit
) {
    val context = LocalContext.current
    val age = remember(item.id, item.isTv) { AgeRatings.label(context, item.isTv, item.id) }
    val genres = item.genres.take(2).map { stringResource(id = it.nameResourceId) }
    val shake = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(1.6f)
            .clip(BannerShape)
            .border(1.dp, Color.White.copy(alpha = 0.08f), BannerShape)
            .background(zedMoviesTheme.colors.primaryVariant)
            .clickable(onClick = onOpen)
    ) {
        ZedMoviesNetworkImage(
            modifier = Modifier.fillMaxSize(),
            model = "https://image.tmdb.org/t/p/w780" + item.backdropPath,
            contentDescription = item.title
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.horizontalGradient(
                        listOf(Color.Black.copy(alpha = 0.88f), Color.Black.copy(alpha = 0.45f), Color.Transparent)
                    )
                )
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Brush.verticalGradient(listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))))
        )
        Column(
            modifier = Modifier.align(Alignment.BottomStart).padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                modifier = Modifier.fillMaxWidth(0.7f),
                text = item.title,
                fontSize = 24.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                if (age != null) {
                    Text(
                        modifier = Modifier
                            .clip(RoundedCornerShape(6.dp))
                            .border(1.dp, Color.White.copy(alpha = 0.6f), RoundedCornerShape(6.dp))
                            .padding(horizontal = 6.dp, vertical = 2.dp),
                        text = age,
                        fontSize = 11.sp,
                        color = Color.White
                    )
                }
                Text(
                    text = genres.joinToString(" • ") { it.replaceFirstChar { c -> c.uppercase() } },
                    fontSize = 12.sp,
                    color = Color.White.copy(alpha = 0.8f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier
                        .offset { IntOffset(shake.value.roundToInt(), 0) }
                        .height(42.dp)
                        .clip(RoundedCornerShape(50))
                        .background(if (item.released) zedMoviesTheme.colors.accent else zedMoviesTheme.colors.primaryVariant)
                        .clickable {
                            if (item.released) {
                                onPlay()
                            } else {
                                // Belum rilis: gak buka player, tombol cuma bergetar.
                                scope.launch {
                                    shake.snapTo(0f)
                                    shake.animateTo(
                                        targetValue = 0f,
                                        animationSpec = keyframes {
                                            durationMillis = 420
                                            -14f at 50
                                            14f at 130
                                            -10f at 210
                                            8f at 280
                                            -4f at 350
                                        }
                                    )
                                }
                            }
                        }
                        .padding(horizontal = 22.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (item.released) {
                        Text("▶", fontSize = 13.sp, color = Color.White)
                        Text(stringResource(R.string.play), fontSize = 15.sp, fontWeight = FontWeight.Bold, color = Color.White)
                    } else {
                        Icon(
                            painter = painterResource(id = R.drawable.ic_lock),
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                            tint = zedMoviesTheme.colors.textSecondary
                        )
                        Text(
                            text = stringResource(id = R.string.play_locked),
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = zedMoviesTheme.colors.textSecondary
                        )
                    }
                }
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .border(1.dp, Color.White.copy(alpha = 0.25f), CircleShape)
                        .clickable(onClick = onToggleWishlist),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (saved) "✓" else "+",
                        fontSize = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color.White
                    )
                }
            }
        }
    }
}
