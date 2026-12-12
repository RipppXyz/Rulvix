package com.zobaer53.zedmovies.ui.details.components

import android.content.Intent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.zobaer53.zedmovies.R
import com.zobaer53.zedmovies.data.model.Credits
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.data.model.ReleaseDate
import com.zobaer53.zedmovies.notification.Reminders
import com.zobaer53.zedmovies.ui.component.AgeRatings
import com.zobaer53.zedmovies.ui.component.LocalMediaClick
import com.zobaer53.zedmovies.ui.component.pressScale
import com.zobaer53.zedmovies.ui.component.shimmer
import com.zobaer53.zedmovies.ui.details.DetailsExtrasState
import com.zobaer53.zedmovies.ui.details.EpisodeItem
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesNetworkImage
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.ui.trailer.TrailerActivity
import com.zobaer53.zedmovies.ui.webview.WebViewActivity
import kotlin.math.roundToInt
import kotlinx.coroutines.launch

private enum class DetailsTab { Episodes, MoreLikeThis, Cast }

/**
 * Halaman detail ala Netflix: trailer nyatu di atas (otomatis jalan tanpa suara), judul besar, info singkat,
 * tombol Play putih lebar, sinopsis, Starring/Director, baris aksi (My List, Share, Trailer), lalu tab
 * Episodes (serial) / More Like This / Cast.
 */
@Suppress("LongParameterList", "LongMethod")
@Composable
internal fun DetailsItem(
    id: Int,
    type: String,
    title: String,
    overview: String,
    posterPath: String?,
    releaseDate: ReleaseDate,
    runtime: String,
    genres: List<String>,
    voteAverage: Double,
    credits: Credits,
    trailerKey: String?,
    isWishlisted: Boolean,
    onBackButtonClick: () -> Unit,
    onWishlistButtonClick: () -> Unit,
    modifier: Modifier = Modifier,
    playLabel: String? = null,
    playCaption: String? = null,
    windowInsets: WindowInsets = WindowInsets.safeDrawing.only(
        WindowInsetsSides.Horizontal + WindowInsetsSides.Top
    ),
    isPlaceholder: Boolean = false,
    backdropPath: String? = null,
    numberOfSeasons: Int = 0,
    extras: DetailsExtrasState = DetailsExtrasState(),
    onSelectSeason: (Int) -> Unit = {},
    resumeSeason: Int? = null,
    resumeEpisode: Int? = null
) {
    val context = LocalContext.current
    val isTv = type.trim().lowercase() == "tv"
    val locked = !releaseDate.isReleased
    val tabs = remember(isTv) {
        if (isTv) listOf(DetailsTab.Episodes, DetailsTab.MoreLikeThis, DetailsTab.Cast)
        else listOf(DetailsTab.MoreLikeThis, DetailsTab.Cast)
    }
    var tabIndex by rememberSaveable(isTv) { mutableIntStateOf(0) }

    // Mulai dari season terakhir yang ditonton (sekali, begitu datanya ada).
    LaunchedEffect(resumeSeason) {
        if (isTv && resumeSeason != null && resumeSeason != extras.season) onSelectSeason(resumeSeason)
    }

    fun play(season: Int?, episode: Int?) {
        if (locked) return
        context.startActivity(
            Intent(context, WebViewActivity::class.java).apply {
                putExtra("movieName", title)
                putExtra("movieYear", releaseDate.year)
                putExtra("type", type)
                putExtra("tmdbId", id)
                if (isTv) {
                    putExtra("season", season ?: resumeSeason ?: 1)
                    putExtra("episode", episode ?: resumeEpisode ?: 1)
                }
            }
        )
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(zedMoviesTheme.colors.primary)
            .windowInsetsPadding(windowInsets)
    ) {
        // Baris atas hitam dengan panah back, tetap di tempat waktu halaman di-scroll.
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .padding(start = 6.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onBackButtonClick),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    painter = painterResource(id = R.drawable.ic_arrow_back),
                    contentDescription = stringResource(id = R.string.close_trailer),
                    tint = zedMoviesTheme.colors.textPrimary,
                    modifier = Modifier.size(26.dp)
                )
            }
        }

        if (isPlaceholder) {
            DetailsSkeleton()
            return@Column
        }

        LazyColumn(modifier = Modifier.fillMaxSize()) {
            item(key = "trailer") {
                InlineTrailer(
                    trailerKey = trailerKey,
                    imageUrl = backdropPath ?: posterPath,
                    title = title
                )
            }
            item(key = "info") {
                Column(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = title,
                        color = zedMoviesTheme.colors.textPrimary,
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Bold
                    )
                    MetaRow(
                        year = releaseDate.year,
                        ageLabel = AgeRatings.label(context, isTv, id),
                        lengthText = if (isTv && numberOfSeasons > 0) {
                            pluralStringResource(id = R.plurals.seasons_count, count = numberOfSeasons, numberOfSeasons)
                        } else {
                            runtime
                        }
                    )
                    NetflixPlayButton(
                        label = playLabel ?: stringResource(id = R.string.play),
                        locked = locked,
                        onClick = { play(null, null) }
                    )
                    val caption = if (releaseDate.isReleased) {
                        playCaption
                    } else if (releaseDate.isInUnlockWait) {
                        stringResource(id = R.string.play_unlocks_on, releaseDate.unlockDate)
                    } else if (releaseDate.fullDate.isNotEmpty()) {
                        stringResource(id = R.string.not_released_on, releaseDate.fullDate)
                    } else {
                        stringResource(id = R.string.not_released_yet)
                    }
                    if (caption != null) {
                        Text(
                            text = caption,
                            style = zedMoviesTheme.typography.medium.h6,
                            color = zedMoviesTheme.colors.textSecondary
                        )
                    }
                    val releaseDay = releaseDate.epochDay
                    if (!releaseDate.isReleased && releaseDay != null) {
                        ReminderChip(id = id, isTv = isTv, title = title, releaseDay = releaseDay)
                    }
                    Text(
                        text = overview.ifEmpty { stringResource(id = R.string.no_overview) },
                        color = zedMoviesTheme.colors.textPrimary,
                        fontSize = 16.sp,
                        lineHeight = 22.sp
                    )
                    val starring = credits.cast.take(3).joinToString(", ") { it.name }
                    val director = credits.crew.firstOrNull { it.job == "Director" }?.name
                    if (starring.isNotEmpty()) {
                        LabeledLine(label = stringResource(id = R.string.starring), value = starring)
                    }
                    if (!director.isNullOrEmpty()) {
                        LabeledLine(label = stringResource(id = R.string.director), value = director)
                    }
                    if (genres.isNotEmpty()) {
                        LabeledLine(label = stringResource(id = R.string.genres_label), value = genres.joinToString(", "))
                    }
                    Spacer(modifier = Modifier.height(2.dp))
                    ActionRow(
                        id = id,
                        isTv = isTv,
                        title = title,
                        trailerKey = trailerKey,
                        isWishlisted = isWishlisted,
                        onWishlist = onWishlistButtonClick
                    )
                }
            }
            item(key = "tabs") {
                TabRow(
                    tabs = tabs,
                    selected = tabIndex.coerceIn(0, tabs.lastIndex),
                    onSelect = { tabIndex = it },
                    modifier = Modifier.padding(top = 16.dp)
                )
            }
            when (tabs[tabIndex.coerceIn(0, tabs.lastIndex)]) {
                DetailsTab.Episodes -> {
                    item(key = "season_picker") {
                        SeasonPicker(
                            current = extras.season,
                            count = numberOfSeasons.coerceAtLeast(1),
                            onSelect = onSelectSeason,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp)
                        )
                    }
                    if (extras.episodesLoading) {
                        items(3) { EpisodeSkeleton() }
                    } else if (extras.episodes.isEmpty()) {
                        item(key = "no_episodes") {
                            Text(
                                text = stringResource(id = R.string.no_episodes),
                                color = zedMoviesTheme.colors.textSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    } else {
                        items(items = extras.episodes, key = { "ep${extras.season}_${it.number}" }) { ep ->
                            EpisodeRow(
                                episode = ep,
                                locked = locked,
                                onClick = { play(extras.season, ep.number) }
                            )
                        }
                    }
                }
                DetailsTab.MoreLikeThis -> {
                    val rows = extras.similar.chunked(SimilarColumns)
                    items(count = rows.size) { index ->
                        SimilarRow(row = rows[index], isTv = isTv)
                    }
                    if (rows.isEmpty()) {
                        item(key = "no_similar") {
                            Text(
                                text = stringResource(id = R.string.no_similar),
                                color = zedMoviesTheme.colors.textSecondary,
                                modifier = Modifier.padding(16.dp)
                            )
                        }
                    }
                }
                DetailsTab.Cast -> {
                    item(key = "cast") {
                        Box(modifier = Modifier.padding(top = 16.dp)) { CastAndCrew(credits = credits) }
                    }
                }
            }
            item(key = "bottom") {
                Spacer(modifier = Modifier.height(24.dp))
                Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
            }
        }
    }
}

private const val SimilarColumns = 3

@Composable
private fun MetaRow(year: String, ageLabel: String?, lengthText: String) {
    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (year.isNotEmpty()) {
            Text(text = year, color = zedMoviesTheme.colors.textSecondary, fontSize = 15.sp)
        }
        if (!ageLabel.isNullOrEmpty()) {
            Text(
                text = ageLabel,
                color = zedMoviesTheme.colors.textPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Medium,
                modifier = Modifier
                    .clip(RoundedCornerShape(3.dp))
                    .background(zedMoviesTheme.colors.textSecondary.copy(alpha = 0.35f))
                    .padding(horizontal = 6.dp, vertical = 2.dp)
            )
        }
        if (lengthText.isNotEmpty()) {
            Text(text = lengthText, color = zedMoviesTheme.colors.textSecondary, fontSize = 15.sp)
        }
        Text(
            text = stringResource(id = R.string.badge_hd),
            color = zedMoviesTheme.colors.textSecondary,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            modifier = Modifier
                .border(BorderStroke(1.dp, zedMoviesTheme.colors.textSecondary), RoundedCornerShape(3.dp))
                .padding(horizontal = 4.dp, vertical = 1.dp)
        )
    }
}

@Composable
private fun LabeledLine(label: String, value: String) {
    Text(
        text = androidx.compose.ui.text.buildAnnotatedString {
            androidx.compose.ui.text.withStyle(
                androidx.compose.ui.text.SpanStyle(
                    color = zedMoviesTheme.colors.textSecondary,
                    fontWeight = FontWeight.Bold
                )
            ) { append("$label: ") }
            androidx.compose.ui.text.withStyle(
                androidx.compose.ui.text.SpanStyle(color = zedMoviesTheme.colors.textSecondary)
            ) { append(value) }
        },
        fontSize = 14.sp,
        lineHeight = 20.sp,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis
    )
}

/** Tombol Play putih selebar layar (teks hitam). Kalau judul belum rilis: abu-abu + gembok, goyang saat disentuh. */
@Composable
private fun NetflixPlayButton(label: String, locked: Boolean, onClick: () -> Unit) {
    val scope = rememberCoroutineScope()
    val shake = remember { Animatable(0f) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .offset { IntOffset(shake.value.roundToInt(), 0) }
            .clip(RoundedCornerShape(6.dp))
            .background(if (locked) zedMoviesTheme.colors.primaryVariant else Color.White)
            .clickable {
                if (locked) {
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
                } else {
                    onClick()
                }
            },
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(id = if (locked) R.drawable.ic_lock else R.drawable.ic_play),
            contentDescription = null,
            tint = if (locked) zedMoviesTheme.colors.textSecondary else Color.Black,
            modifier = Modifier.size(26.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = if (locked) stringResource(id = R.string.play_locked) else label,
            color = if (locked) zedMoviesTheme.colors.textSecondary else Color.Black,
            fontSize = 17.sp,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun ReminderChip(id: Int, isTv: Boolean, title: String, releaseDay: Long) {
    val context = LocalContext.current
    var remindOn by remember(id, isTv) { mutableStateOf(Reminders.has(context, id, isTv)) }
    val askNotif = androidx.activity.compose.rememberLauncherForActivityResult(
        androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
    ) { }
    Text(
        text = stringResource(if (remindOn) R.string.remind_on else R.string.remind_me),
        style = zedMoviesTheme.typography.semiBold.h5,
        color = if (remindOn) zedMoviesTheme.colors.accent else zedMoviesTheme.colors.textPrimary,
        modifier = Modifier
            .clip(RoundedCornerShape(50))
            .background(if (remindOn) zedMoviesTheme.colors.accentContainer else zedMoviesTheme.colors.primaryVariant)
            .clickable {
                if (remindOn) {
                    Reminders.remove(context, id, isTv)
                    remindOn = false
                } else {
                    if (android.os.Build.VERSION.SDK_INT >= 33) {
                        askNotif.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                    }
                    Reminders.add(context, id, isTv, title, releaseDay)
                    remindOn = true
                }
            }
            .padding(horizontal = 16.dp, vertical = 8.dp)
    )
}

/** My List (wishlist), Share, dan Trailer layar penuh (dengan suara). */
@Composable
private fun ActionRow(
    id: Int,
    isTv: Boolean,
    title: String,
    trailerKey: String?,
    isWishlisted: Boolean,
    onWishlist: () -> Unit
) {
    val context = LocalContext.current
    val shareText = stringResource(id = R.string.share_text, title)
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(28.dp)
    ) {
        ActionItem(
            iconRes = if (isWishlisted) R.drawable.ic_check else R.drawable.ic_add,
            label = stringResource(id = R.string.my_list),
            onClick = onWishlist
        )
        ActionItem(
            iconRes = R.drawable.ic_share,
            label = stringResource(id = R.string.share),
            onClick = {
                val link = "https://www.themoviedb.org/${if (isTv) "tv" else "movie"}/$id"
                val send = Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, "$shareText\n$link")
                }
                context.startActivity(Intent.createChooser(send, null))
            }
        )
        if (trailerKey != null) {
            ActionItem(
                iconRes = R.drawable.ic_film,
                label = stringResource(id = R.string.trailer),
                onClick = { context.startActivity(TrailerActivity.intent(context, trailerKey)) }
            )
        }
    }
}

@Composable
private fun ActionItem(iconRes: Int, label: String, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .pressScale(onClick)
            .padding(vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            painter = painterResource(id = iconRes),
            contentDescription = label,
            tint = zedMoviesTheme.colors.textPrimary,
            modifier = Modifier.size(28.dp)
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(text = label, color = zedMoviesTheme.colors.textSecondary, fontSize = 12.sp)
    }
}

@Composable
private fun TabRow(
    tabs: List<DetailsTab>,
    selected: Int,
    onSelect: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(zedMoviesTheme.colors.textSecondary.copy(alpha = 0.35f))
        )
        Row(modifier = Modifier.padding(horizontal = 12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            tabs.forEachIndexed { index, tab ->
                val isSelected = index == selected
                Column(
                    modifier = Modifier
                        .clickable { onSelect(index) }
                        .padding(horizontal = 6.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(3.dp)
                            .background(if (isSelected) Color(0xFFE50914) else Color.Transparent)
                    )
                    Text(
                        text = stringResource(
                            id = when (tab) {
                                DetailsTab.Episodes -> R.string.tab_episodes
                                DetailsTab.MoreLikeThis -> R.string.tab_more_like_this
                                DetailsTab.Cast -> R.string.tab_cast
                            }
                        ),
                        color = if (isSelected) zedMoviesTheme.colors.textPrimary else zedMoviesTheme.colors.textSecondary,
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        modifier = Modifier.padding(vertical = 14.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SeasonPicker(current: Int, count: Int, onSelect: (Int) -> Unit, modifier: Modifier = Modifier) {
    var open by remember { mutableStateOf(false) }
    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .clip(RoundedCornerShape(4.dp))
                .background(zedMoviesTheme.colors.primaryVariant)
                .clickable { open = true }
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = stringResource(id = R.string.season_label, current),
                color = zedMoviesTheme.colors.textPrimary,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = "▾", color = zedMoviesTheme.colors.textPrimary, fontSize = 18.sp)
        }
        DropdownMenu(expanded = open, onDismissRequest = { open = false }) {
            for (season in 1..count) {
                DropdownMenuItem(
                    text = { Text(text = stringResource(id = R.string.season_label, season)) },
                    onClick = {
                        open = false
                        onSelect(season)
                    }
                )
            }
        }
    }
}

@Composable
private fun EpisodeRow(episode: EpisodeItem, locked: Boolean, onClick: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .width(140.dp)
                    .aspectRatio(16f / 9f)
                    .clip(RoundedCornerShape(4.dp))
                    .background(zedMoviesTheme.colors.primaryVariant),
                contentAlignment = Alignment.Center
            ) {
                ZedMoviesNetworkImage(
                    modifier = Modifier.fillMaxSize(),
                    model = episode.stillUrl,
                    contentDescription = episode.name
                )
                Box(
                    modifier = Modifier
                        .size(36.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.45f))
                        .border(BorderStroke(1.5.dp, Color.White), CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        painter = painterResource(id = if (locked) R.drawable.ic_lock else R.drawable.ic_play),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
            Column(modifier = Modifier.weight(1f).padding(start = 12.dp)) {
                Text(
                    text = "${episode.number}. ${episode.name}".trim(),
                    color = zedMoviesTheme.colors.textPrimary,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                if (episode.runtime != null) {
                    Text(
                        text = stringResource(id = R.string.episode_minutes, episode.runtime),
                        color = zedMoviesTheme.colors.textSecondary,
                        fontSize = 14.sp
                    )
                }
            }
        }
        if (episode.overview.isNotEmpty()) {
            Text(
                text = episode.overview,
                color = zedMoviesTheme.colors.textSecondary,
                fontSize = 14.sp,
                lineHeight = 20.sp,
                maxLines = 4,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(top = 10.dp)
            )
        }
    }
}

@Composable
private fun EpisodeSkeleton() {
    Row(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
        Box(
            modifier = Modifier
                .width(140.dp)
                .aspectRatio(16f / 9f)
                .clip(RoundedCornerShape(4.dp))
                .background(zedMoviesTheme.colors.primaryVariant)
                .shimmer()
        )
        Spacer(modifier = Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .weight(1f)
                .height(16.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(zedMoviesTheme.colors.primaryVariant)
                .shimmer()
        )
    }
}

@Composable
private fun SimilarRow(row: List<com.zobaer53.zedmovies.ui.details.SimilarItem>, isTv: Boolean) {
    val open = LocalMediaClick.current
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 3.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        for (i in 0 until SimilarColumns) {
            val item = row.getOrNull(i)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(0.714f)
                    .clip(RoundedCornerShape(6.dp))
                    .then(
                        if (item != null) {
                            Modifier
                                .background(zedMoviesTheme.colors.primaryVariant)
                                .pressScale {
                                    open(if (isTv) MediaType.Details.TvShow(item.id) else MediaType.Details.Movie(item.id))
                                }
                        } else {
                            Modifier
                        }
                    )
            ) {
                if (item != null) {
                    ZedMoviesNetworkImage(
                        modifier = Modifier.fillMaxSize(),
                        model = item.posterUrl,
                        contentDescription = item.title
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailsSkeleton() {
    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(16f / 9f)
                .background(zedMoviesTheme.colors.primaryVariant)
                .shimmer()
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .fillMaxWidth(0.6f)
                .height(30.dp)
                .clip(RoundedCornerShape(4.dp))
                .background(zedMoviesTheme.colors.primaryVariant)
                .shimmer()
        )
        Box(
            modifier = Modifier
                .padding(horizontal = 12.dp)
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(zedMoviesTheme.colors.primaryVariant)
                .shimmer()
        )
    }
}

@Composable
internal fun DetailsItemPlaceholder(
    onBackButtonClick: () -> Unit,
    onWishlistButtonClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    DetailsItem(
        modifier = modifier,
        id = 0,
        type = "",
        title = "",
        overview = "",
        posterPath = null,
        releaseDate = ReleaseDate(),
        runtime = "",
        genres = emptyList(),
        voteAverage = 0.0,
        credits = Credits(cast = emptyList(), crew = emptyList()),
        trailerKey = null,
        isWishlisted = false,
        onBackButtonClick = onBackButtonClick,
        onWishlistButtonClick = onWishlistButtonClick,
        isPlaceholder = true
    )
}
