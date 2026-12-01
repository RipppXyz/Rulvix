package com.zobaer53.zedmovies.notification

import com.zobaer53.zedmovies.data.common.result.handle
import com.zobaer53.zedmovies.data.datastore.PreferencesDataStoreDataSource
import com.zobaer53.zedmovies.domain.model.MediaTypeModel
import com.zobaer53.zedmovies.domain.model.MovieModel
import com.zobaer53.zedmovies.domain.model.TvShowModel
import com.zobaer53.zedmovies.domain.usecase.GetMoviesUseCase
import com.zobaer53.zedmovies.domain.usecase.GetTvShowsUseCase
import com.zobaer53.zedmovies.ui.smallcomponent.mapper.asReleaseDate
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.datetime.toJavaLocalDate
import java.time.LocalDate
import javax.inject.Inject
import javax.inject.Singleton

data class ReleaseItem(
    val id: Int,
    val title: String,
    val posterPath: String?,
    val dateText: String,
    val isNew: Boolean,
    val isTv: Boolean = false
)

/** A release from either list, with the date used to sort and to decide whether it is recent. */
private data class Release(
    val id: Int,
    val title: String,
    val posterPath: String?,
    val date: kotlinx.datetime.LocalDate,
    val isTv: Boolean
) {
    /** Movie and TV ids can collide, so TV keys carry a prefix. */
    val key: String get() = if (isTv) "tv:$id" else id.toString()
}

data class ReleaseState(val items: List<ReleaseItem> = emptyList()) {
    val hasUnread: Boolean get() = items.any { it.isNew }
}

/**
 * Tracks movies that came out in the last [RecentDays] days (TMDB "now playing"), and which of
 * them the user has already seen in the notifications screen. The bell's red dot and the
 * notifications list both read from [state].
 */
@Singleton
class ReleaseNotifier @Inject constructor(
    private val getMoviesUseCase: GetMoviesUseCase,
    private val getTvShowsUseCase: GetTvShowsUseCase,
    private val preferences: PreferencesDataStoreDataSource
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val movieReleases = MutableStateFlow<List<Release>>(emptyList())
    private val tvReleases = MutableStateFlow<List<Release>>(emptyList())
    private val releases = combine(movieReleases, tvReleases) { movies, tv ->
        (movies + tv).sortedByDescending { it.date }.take(MaxItems)
    }

    val state: StateFlow<ReleaseState> = combine(
        releases,
        preferences.getSeenReleaseIds()
    ) { movies, seen ->
        ReleaseState(
            items = movies.map { release ->
                ReleaseItem(
                    id = release.id,
                    title = release.title,
                    posterPath = release.posterPath,
                    dateText = release.date.asReleaseDate().fullDate,
                    isNew = release.key !in seen,
                    isTv = release.isTv
                )
            }
        )
    }.stateIn(scope, SharingStarted.Eagerly, ReleaseState())

    init {
        refresh()
    }

    fun refresh() {
        scope.launch {
            getMoviesUseCase(MediaTypeModel.Movie.NowPlaying).handle {
                onLoading { movies -> if (!movies.isNullOrEmpty()) movieReleases.value = recentMovies(movies) }
                onSuccess { movies -> movieReleases.value = recentMovies(movies) }
                onFailure { /* keep whatever we had; the bell just stays as it was */ }
            }
        }
        scope.launch {
            getTvShowsUseCase(MediaTypeModel.TvShow.NowPlaying).handle {
                onLoading { shows -> if (!shows.isNullOrEmpty()) tvReleases.value = recentShows(shows) }
                onSuccess { shows -> tvReleases.value = recentShows(shows) }
                onFailure { /* same: keep the previous list */ }
            }
        }
    }

    fun markAllSeen() {
        scope.launch {
            val keys = (movieReleases.value + tvReleases.value).map { it.key }
            if (keys.isNotEmpty()) preferences.addSeenReleaseIds(keys)
        }
    }

    private fun recentMovies(movies: List<MovieModel>): List<Release> = movies.mapNotNull { movie ->
        movie.releaseDate?.let { Release(movie.id, movie.title, movie.posterPath, it, isTv = false) }
    }.filter { it.isRecent() }

    /** A show counts as a new release in the first [RecentDays] days after its first episode. */
    private fun recentShows(shows: List<TvShowModel>): List<Release> = shows.mapNotNull { show ->
        show.firstAirDate?.let { Release(show.id, show.name, show.posterPath, it, isTv = true) }
    }.filter { it.isRecent() }

    private fun Release.isRecent(): Boolean {
        val today = LocalDate.now()
        val released = this.date.toJavaLocalDate()
        return !released.isAfter(today) && !released.isBefore(today.minusDays(RecentDays))
    }

    private companion object {
        const val RecentDays = 30L
        const val MaxItems = 20
    }
}
