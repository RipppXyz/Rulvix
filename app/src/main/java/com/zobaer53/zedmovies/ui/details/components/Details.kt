

package com.zobaer53.zedmovies.ui.details.components

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsBottomHeight
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesCardNetworkImage
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesImagePlaceholder
import com.zobaer53.zedmovies.ui.designsystem.component.ZedMoviesNetworkImage
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesOverlay
import com.zobaer53.zedmovies.ui.designsystem.component.zedMoviesPlaceholder
import com.zobaer53.zedmovies.ui.designsystem.theme.zedMoviesTheme
import com.zobaer53.zedmovies.data.model.Credits
import com.zobaer53.zedmovies.data.model.ReleaseDate
import com.zobaer53.zedmovies.notification.Reminders
import androidx.compose.foundation.clickable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import com.zobaer53.zedmovies.ui.smallcomponent.RatingItem
import com.zobaer53.zedmovies.R

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Suppress("LongParameterList")
@Composable
internal fun DetailsItem(
    id: Int,
    type:String,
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
    isPlaceholder: Boolean = false
) {
    Box(modifier = modifier) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(BackdropHeight)
        ) {
            if (isPlaceholder) {
                Box(
                    modifier = Modifier
                        .background(color = zedMoviesTheme.colors.primaryVariant)
                        .fillMaxSize()
                )
            } else {
                ZedMoviesNetworkImage(
                    modifier = Modifier.fillMaxSize(),
                    model = posterPath,
                    contentDescription = title
                )
            }
            // Gradien ala Netflix: atas agak terang biar backdrop kelihatan, bawah menyatu ke background.
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        androidx.compose.ui.graphics.Brush.verticalGradient(
                            0f to zedMoviesTheme.colors.primary.copy(alpha = 0.25f),
                            0.55f to zedMoviesTheme.colors.primary.copy(alpha = 0.72f),
                            1f to zedMoviesTheme.colors.primary
                        )
                    )
            )
        }

        Scaffold(
            topBar = {
                if (isPlaceholder) {
                    TopAppBarPlaceholder(
                        isWishlisted = isWishlisted,
                        onBackButtonClick = onBackButtonClick,
                        onWishlistButtonClick = onWishlistButtonClick
                    )
                } else {
                    TopAppBar(
                        title = title,
                        isWishlisted = isWishlisted,
                        onBackButtonClick = onBackButtonClick,
                        onWishlistButtonClick = onWishlistButtonClick,
                        windowInsets = windowInsets
                    )
                }
            },
            containerColor = Color.Transparent,
            contentWindowInsets = windowInsets
        ) { innerPadding ->
            LazyColumn(
                modifier = Modifier
                    .padding(innerPadding)
                    .consumeWindowInsets(innerPadding)
                    .fillMaxSize(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(zedMoviesTheme.spacing.extraMedium)
            ) {
                item {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(zedMoviesTheme.spacing.extraMedium)
                    ) {
                        if (isPlaceholder) {
                            zedMoviesImagePlaceholder(
                                modifier = Modifier
                                    .size(width = PosterWidth, height = PosterHeight)
                                    .clip(zedMoviesTheme.shapes.smallMedium)
                            )
                        } else {
                            ZedMoviesCardNetworkImage(
                                modifier = Modifier.size(
                                    width = PosterWidth,
                                    height = PosterHeight
                                ),
                                model = posterPath,
                                contentDescription = title,
                                shape = zedMoviesTheme.shapes.smallMedium
                            )
                        }
                        Column(
                            modifier = Modifier.padding(horizontal = zedMoviesTheme.spacing.largest),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            if (isPlaceholder) {
                                IconAndTextPlaceholder(iconResourceId = R.drawable.ic_calendar)
                                IconAndTextPlaceholder(iconResourceId = R.drawable.ic_clock)
                                IconAndTextPlaceholder(iconResourceId = R.drawable.ic_film)
                            } else {
                                IconAndText(
                                    iconResourceId = R.drawable.ic_calendar,
                                    text = releaseDate.year.ifEmpty { stringResource(id = R.string.no_release_date) }
                                )
                                IconAndText(iconResourceId = R.drawable.ic_clock, text = runtime)
                                IconAndText(
                                    iconResourceId = R.drawable.ic_film,
                                    text = genres.joinToString(separator = GenreSeparator)
                                        .ifEmpty { stringResource(id = R.string.no_genre) }
                                )
                            }
                        }
                        if (isPlaceholder) {
                            RatingItem("",
                                title,
                                releaseDate.year,
                                modifier = Modifier.zedMoviesPlaceholder(
                                    color = zedMoviesTheme.colors.secondaryVariant
                                ),
                                rating = PlaceholderRating
                            )
                        } else {
                            if (voteAverage > 0.0) {
                                RatingItem("", "", "", rating = voteAverage)
                            }
                            // Tombol Play gede selebar layar, kayak Netflix.
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 20.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                RatingItem(
                                    type,
                                    title,
                                    releaseDate.year,
                                    rating = 0.0,
                                    tmdbId = id,
                                    playLabel = playLabel,
                                    locked = !releaseDate.isReleased,
                                    big = true
                                )
                                if (trailerKey != null) TrailerItem(trailerKey = trailerKey, modifier = Modifier.fillMaxWidth())
                            }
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
                                val context = androidx.compose.ui.platform.LocalContext.current
                                val isTvTitle = type.trim().lowercase() == "tv"
                                var remindOn by androidx.compose.runtime.remember(id, type) {
                                    androidx.compose.runtime.mutableStateOf(Reminders.has(context, id, isTvTitle))
                                }
                                val askNotif = androidx.activity.compose.rememberLauncherForActivityResult(
                                    androidx.activity.result.contract.ActivityResultContracts.RequestPermission()
                                ) { }
                                Text(
                                    text = stringResource(if (remindOn) R.string.remind_on else R.string.remind_me),
                                    style = zedMoviesTheme.typography.semiBold.h5,
                                    color = if (remindOn) zedMoviesTheme.colors.accent else zedMoviesTheme.colors.textPrimary,
                                    modifier = Modifier
                                        .clip(androidx.compose.foundation.shape.RoundedCornerShape(50))
                                        .background(
                                            if (remindOn) zedMoviesTheme.colors.accentContainer
                                            else zedMoviesTheme.colors.primaryVariant
                                        )
                                        .clickable {
                                            if (remindOn) {
                                                Reminders.remove(context, id, isTvTitle)
                                                remindOn = false
                                            } else {
                                                if (android.os.Build.VERSION.SDK_INT >= 33) {
                                                    askNotif.launch(android.Manifest.permission.POST_NOTIFICATIONS)
                                                }
                                                Reminders.add(context, id, isTvTitle, title, releaseDay)
                                                remindOn = true
                                            }
                                        }
                                        .padding(horizontal = 16.dp, vertical = 8.dp)
                                )
                            }
                        }
                    }
                }
                item {
                    if (isPlaceholder) OverviewPlaceholder() else Overview(overview = overview)
                }
                item {
                    if (isPlaceholder) CastAndCrewPlaceholder() else CastAndCrew(credits = credits)
                }
                item {
                    Spacer(modifier = Modifier.windowInsetsBottomHeight(WindowInsets.safeDrawing))
                }
            }
        }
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
        title = PlaceholderText,
        overview = PlaceholderText,
        posterPath = null,
        releaseDate = ReleaseDate(),
        runtime = PlaceholderText,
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

private val BackdropHeight = 600.dp
private val PosterWidth = 230.dp
private val PosterHeight = 322.dp
private const val BackdropAlpha = 0.2f
private const val GenreSeparator = ", "
private const val PlaceholderText = ""
private const val PlaceholderRating = 0.0
