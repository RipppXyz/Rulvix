package com.zobaer53.zedmovies.ui.tvshows

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zobaer53.zedmovies.data.common.result.handle
import com.zobaer53.zedmovies.domain.model.MediaTypeModel
import com.zobaer53.zedmovies.domain.model.TvShowModel
import com.zobaer53.zedmovies.domain.usecase.GetTvShowsUseCase
import com.zobaer53.zedmovies.ui.component.BrowseUiState
import com.zobaer53.zedmovies.ui.component.asPoster
import com.zobaer53.zedmovies.ui.smallcomponent.mapper.asTvShow
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.cancelChildren
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

/** TV Shows tab: top rated, popular and trending rows. TV shows only. */
@HiltViewModel
class TvShowsViewModel @Inject constructor(
    private val getTvShowsUseCase: GetTvShowsUseCase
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
        collect(MediaTypeModel.TvShow.TopRated) { list, loading ->
            _uiState.update { it.copy(main = list ?: it.main, isLoadingMain = loading) }
        }
        collect(MediaTypeModel.TvShow.Trending) { list, loading ->
            _uiState.update { it.copy(trending = list ?: it.trending, isLoadingTrending = loading) }
        }
        collect(MediaTypeModel.TvShow.Popular) { list, loading ->
            _uiState.update { it.copy(popular = list ?: it.popular, isLoadingPopular = loading) }
        }
    }

    private fun collect(
        type: MediaTypeModel.TvShow,
        onUpdate: (list: List<com.zobaer53.zedmovies.ui.component.PosterItem>?, loading: Boolean) -> Unit
    ) {
        viewModelScope.launch {
            getTvShowsUseCase(type).handle {
                onLoading { tvShows -> onUpdate(tvShows?.toPosters(), true) }
                onSuccess { tvShows -> onUpdate(tvShows.toPosters(), false) }
                onFailure { onUpdate(null, false) }
            }
        }
    }

    private fun List<TvShowModel>.toPosters() = map { it.asTvShow().asPoster() }
}
