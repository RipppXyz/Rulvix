

package com.zobaer53.zedmovies.ui.home

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zobaer53.zedmovies.data.common.result.handle
import com.zobaer53.zedmovies.domain.model.MovieDetailsModel
import com.zobaer53.zedmovies.domain.model.MovieModel
import com.zobaer53.zedmovies.domain.model.TvShowDetailsModel
import com.zobaer53.zedmovies.domain.model.TvShowModel
import com.zobaer53.zedmovies.data.common.result.ZedMoviesResult
import com.zobaer53.zedmovies.data.recent.RecentEntry
import com.zobaer53.zedmovies.data.recent.RecentWatchStore
import com.zobaer53.zedmovies.domain.usecase.GetMovieDetailsUseCase
import com.zobaer53.zedmovies.domain.usecase.GetTvShowDetailsUseCase
import com.zobaer53.zedmovies.domain.usecase.GetMoviesUseCase
import com.zobaer53.zedmovies.domain.usecase.GetTvShowsUseCase
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.data.model.Movie
import com.zobaer53.zedmovies.data.model.TvShow
import com.zobaer53.zedmovies.ui.smallcomponent.common.EventHandler
import com.zobaer53.zedmovies.ui.smallcomponent.mapper.asMediaTypeModel
import com.zobaer53.zedmovies.ui.smallcomponent.mapper.asMovie
import com.zobaer53.zedmovies.ui.smallcomponent.mapper.asTvShow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class HomeViewModel @Inject constructor(
    private val getMoviesUseCase: GetMoviesUseCase,
    private val getTvShowsUseCase: GetTvShowsUseCase,
    private val getMovieDetailsUseCase: GetMovieDetailsUseCase,
    private val getTvShowDetailsUseCase: GetTvShowDetailsUseCase,
    private val recentWatchStore: RecentWatchStore
) : ViewModel(), EventHandler<HomeEvent> {
    private val _uiState = MutableStateFlow(HomeUiState())
    val uiState = _uiState.asStateFlow()

    /** Baris "Lanjut nonton": judul yang terakhir dibuka (belum nampil kalau judulnya belum ke-load). */
    val recent: StateFlow<List<RecentEntry>> = recentWatchStore.items

    // Judul yang metadatanya (judul + poster) sudah pernah diminta, biar gak diminta berulang.
    private val metaRequested = mutableSetOf<Pair<Int, Boolean>>()

    init {
        loadContent()
        viewModelScope.launch {
            recentWatchStore.items.collect { list ->
                list.filter { it.title.isBlank() && metaRequested.add(it.id to it.isTv) }
                    .forEach(::resolveMeta)
            }
        }
    }

    fun removeRecent(entry: RecentEntry) = recentWatchStore.remove(entry.id, entry.isTv)

    // Ambil judul + poster dari TMDB (lewat use case detail yang sama dengan halaman detail).
    @Suppress("UNCHECKED_CAST")
    private fun resolveMeta(entry: RecentEntry) {
        viewModelScope.launch {
            runCatching {
                if (entry.isTv) {
                    val r = getTvShowDetailsUseCase(entry.id).first { it is ZedMoviesResult.Success<*> }
                    (r as ZedMoviesResult.Success<TvShowDetailsModel?>).value?.let {
                        recentWatchStore.setMeta(entry.id, true, it.name, it.posterPath)
                    }
                } else {
                    val r = getMovieDetailsUseCase(entry.id).first { it is ZedMoviesResult.Success<*> }
                    (r as ZedMoviesResult.Success<MovieDetailsModel?>).value?.let {
                        recentWatchStore.setMeta(entry.id, false, it.title, it.posterPath)
                    }
                }
            }.onFailure { metaRequested.remove(entry.id to entry.isTv) }
        }
    }

    override fun onEvent(event: HomeEvent) = when (event) {
        HomeEvent.Refresh -> onRefresh()
        HomeEvent.Retry -> onRetry()
        HomeEvent.ClearError -> onClearError()
    }

    private fun loadContent() {
        val movieMediaTypes = listOf(
            MediaType.Movie.Trending,
            MediaType.Movie.Popular,
            MediaType.Movie.TopRated,
            MediaType.Movie.NowPlaying
        )
        movieMediaTypes.forEach(::loadMovies)

        val tvShowMediaTypes = listOf(
            MediaType.TvShow.Trending,
            MediaType.TvShow.Popular,
            MediaType.TvShow.TopRated
        )
        tvShowMediaTypes.forEach(::loadTvShows)
    }

    private fun onRefresh() {
        viewModelScope.coroutineContext.cancelChildren()
        loadContent()
    }

    private fun onRetry() {
        onClearError()
        onRefresh()
    }

    private fun onClearError() = _uiState.update { it.copy(error = null) }

    private fun loadMovies(mediaType: MediaType.Movie) = viewModelScope.launch {
        getMoviesUseCase(mediaType.asMediaTypeModel()).handle {
            onLoading { movies ->
                _uiState.update {
                    it.copy(
                        movies = it.movies + (
                            mediaType to movies?.map(MovieModel::asMovie).orEmpty()
                            ),
                        loadStates = it.loadStates + (mediaType to true)
                    )
                }
            }
            onSuccess { movies ->
                _uiState.update {
                    it.copy(
                        movies = it.movies + (mediaType to movies.map(MovieModel::asMovie)),
                        loadStates = it.loadStates + (mediaType to false)
                    )
                }
            }
            onFailure { error ->
                Log.i("error2","home view model ${error.message} mediaType = $mediaType")
                handleFailure(error = error, mediaType = mediaType) }
        }
    }

    private fun loadTvShows(mediaType: MediaType.TvShow) = viewModelScope.launch {
        getTvShowsUseCase(mediaType.asMediaTypeModel()).handle {
            onLoading { tvShows ->
                _uiState.update {
                    it.copy(
                        tvShows = it.tvShows + (
                            mediaType to tvShows?.map(TvShowModel::asTvShow).orEmpty()
                            ),
                        loadStates = it.loadStates + (mediaType to true)
                    )
                }
            }
            onSuccess { tvShows ->
                _uiState.update {
                    it.copy(
                        tvShows = it.tvShows + (mediaType to tvShows.map(TvShowModel::asTvShow)),
                        loadStates = it.loadStates + (mediaType to false)
                    )
                }
            }
            onFailure { error -> handleFailure(error = error, mediaType = mediaType) }
        }
    }

    private fun handleFailure(error: Throwable, mediaType: MediaType) =
        _uiState.update {
            it.copy(
                error = error,
                isOfflineModeAvailable = it.movies.values.all(List<Movie>::isNotEmpty) &&
                    it.tvShows.values.all(List<TvShow>::isNotEmpty),
                loadStates = it.loadStates + (mediaType to false)
            )
        }
}
