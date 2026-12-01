package com.zobaer53.zedmovies.ui.movies

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zobaer53.zedmovies.data.common.result.handle
import com.zobaer53.zedmovies.domain.model.MediaTypeModel
import com.zobaer53.zedmovies.domain.model.MovieModel
import com.zobaer53.zedmovies.domain.usecase.GetMoviesUseCase
import com.zobaer53.zedmovies.ui.component.BrowseUiState
import com.zobaer53.zedmovies.ui.component.asPoster
import com.zobaer53.zedmovies.ui.smallcomponent.mapper.asMovie
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** Movies tab: top rated movies in the grid, popular movies in the row below. Movies only. */
@HiltViewModel
class MoviesViewModel @Inject constructor(
    private val getMoviesUseCase: GetMoviesUseCase
) : ViewModel() {
    private val _uiState = MutableStateFlow(BrowseUiState())
    val uiState = _uiState.asStateFlow()

    init {
        load()
    }

    fun refresh() {
        viewModelScope.coroutineContext.cancelChildren()
        load()
    }

    private fun load() {
        collect(MediaTypeModel.Movie.TopRated) { list, loading ->
            _uiState.update { it.copy(main = list ?: it.main, isLoadingMain = loading) }
        }
        collect(MediaTypeModel.Movie.Popular) { list, loading ->
            _uiState.update { it.copy(popular = list ?: it.popular, isLoadingPopular = loading) }
        }
    }

    private fun collect(
        type: MediaTypeModel.Movie,
        onUpdate: (list: List<com.zobaer53.zedmovies.ui.component.PosterItem>?, loading: Boolean) -> Unit
    ) {
        viewModelScope.launch {
            getMoviesUseCase(type).handle {
                onLoading { movies -> onUpdate(movies?.toPosters(), true) }
                onSuccess { movies -> onUpdate(movies.toPosters(), false) }
                onFailure { onUpdate(null, false) }
            }
        }
    }

    private fun List<MovieModel>.toPosters() = map { it.asMovie().asPoster() }
}
