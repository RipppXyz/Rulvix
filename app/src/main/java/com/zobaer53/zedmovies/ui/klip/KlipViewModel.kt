package com.zobaer53.zedmovies.ui.klip

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zobaer53.zedmovies.data.common.result.handle
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.domain.model.MovieModel
import com.zobaer53.zedmovies.domain.model.TvShowModel
import com.zobaer53.zedmovies.domain.usecase.GetMovieDetailsUseCase
import com.zobaer53.zedmovies.domain.usecase.GetMoviesUseCase
import com.zobaer53.zedmovies.domain.usecase.GetTvShowDetailsUseCase
import com.zobaer53.zedmovies.domain.usecase.GetTvShowsUseCase
import com.zobaer53.zedmovies.ui.smallcomponent.mapper.asMediaTypeModel
import com.zobaer53.zedmovies.ui.smallcomponent.mapper.asMovie
import com.zobaer53.zedmovies.ui.smallcomponent.mapper.asTvShow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Satu klip = trailer satu judul yang lagi tren. */
data class Clip(
    val id: Int,
    val isTv: Boolean,
    val title: String,
    val image: String?,
    val trailerKey: String? = null,
    val trailerLoaded: Boolean = false
) {
    val key: String get() = (if (isTv) "t" else "m") + id
}

@HiltViewModel
class KlipViewModel @Inject constructor(
    private val getMoviesUseCase: GetMoviesUseCase,
    private val getTvShowsUseCase: GetTvShowsUseCase,
    private val getMovieDetailsUseCase: GetMovieDetailsUseCase,
    private val getTvShowDetailsUseCase: GetTvShowDetailsUseCase
) : ViewModel() {
    private val _clips = MutableStateFlow<List<Clip>>(emptyList())
    val clips: StateFlow<List<Clip>> = _clips.asStateFlow()

    private val requested = HashSet<String>()

    init {
        viewModelScope.launch {
            getMoviesUseCase(MediaType.Movie.Trending.asMediaTypeModel()).handle {
                onLoading { list -> list?.let { addClips(it.map(MovieModel::asMovie).map { m -> Clip(m.id, false, m.title, m.backdropPath ?: m.posterPath) }) } }
                onSuccess { list -> addClips(list.map(MovieModel::asMovie).map { m -> Clip(m.id, false, m.title, m.backdropPath ?: m.posterPath) }) }
                onFailure { }
            }
        }
        viewModelScope.launch {
            getTvShowsUseCase(MediaType.TvShow.Trending.asMediaTypeModel()).handle {
                onLoading { list -> list?.let { addClips(it.map(TvShowModel::asTvShow).map { t -> Clip(t.id, true, t.name, t.backdropPath ?: t.posterPath) }) } }
                onSuccess { list -> addClips(list.map(TvShowModel::asTvShow).map { t -> Clip(t.id, true, t.name, t.backdropPath ?: t.posterPath) }) }
                onFailure { }
            }
        }
    }

    /** Gabung film + serial selang-seling, tanpa dobel. */
    private fun addClips(new: List<Clip>) {
        if (new.isEmpty()) return
        _clips.update { old ->
            val merged = (old + new).distinctBy { it.key }
            val movies = merged.filter { !it.isTv }
            val shows = merged.filter { it.isTv }
            val out = ArrayList<Clip>(merged.size)
            for (i in 0 until maxOf(movies.size, shows.size)) {
                if (i < movies.size) out += movies[i]
                if (i < shows.size) out += shows[i]
            }
            out
        }
    }

    /** Ambil kunci trailer untuk klip di [index] (sekali per judul). */
    fun ensureTrailer(index: Int) {
        val clip = _clips.value.getOrNull(index) ?: return
        if (!requested.add(clip.key)) return
        viewModelScope.launch {
            if (clip.isTv) {
                getTvShowDetailsUseCase(clip.id).handle {
                    onSuccess { d -> setTrailer(clip.key, d?.trailerKey) }
                    onFailure { setTrailer(clip.key, null) }
                }
            } else {
                getMovieDetailsUseCase(clip.id).handle {
                    onSuccess { d -> setTrailer(clip.key, d?.trailerKey) }
                    onFailure { setTrailer(clip.key, null) }
                }
            }
        }
    }

    private fun setTrailer(key: String, trailer: String?) {
        _clips.update { list ->
            list.map { if (it.key == key) it.copy(trailerKey = trailer, trailerLoaded = true) else it }
        }
    }
}
