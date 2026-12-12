package com.zobaer53.zedmovies.ui.details

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zobaer53.zedmovies.data.common.result.ZedMoviesResult
import com.zobaer53.zedmovies.data.datastore.PreferencesDataStoreDataSource
import com.zobaer53.zedmovies.data.model.MediaType
import com.zobaer53.zedmovies.data.network.api.service.MovieService
import com.zobaer53.zedmovies.data.network.api.service.TvShowService
import com.zobaer53.zedmovies.data.network.model.extras.NetworkMiniPage
import com.zobaer53.zedmovies.data.network.util.buildImageUrl
import com.zobaer53.zedmovies.ui.details.navigation.DetailsDestination
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class EpisodeItem(
    val number: Int,
    val name: String,
    val overview: String,
    val runtime: Int?,
    val stillUrl: String?
)

data class SimilarItem(val id: Int, val title: String, val posterUrl: String?)

data class DetailsExtrasState(
    val season: Int = 1,
    val episodes: List<EpisodeItem> = emptyList(),
    val episodesLoading: Boolean = false,
    val similar: List<SimilarItem> = emptyList()
)

/**
 * Data tambahan halaman detail ala Netflix: daftar episode per season (serial) dan "More Like This".
 * Dipisah dari [DetailsViewModel] biar yang lama nggak ikut berubah. Gagal = daftar kosong, nggak crash.
 */
@HiltViewModel
class DetailsExtrasViewModel @Inject constructor(
    private val tvShowService: TvShowService,
    private val movieService: MovieService,
    private val preferences: PreferencesDataStoreDataSource,
    savedStateHandle: SavedStateHandle
) : ViewModel() {
    private val mediaType = DetailsDestination.fromSavedStateHandle(savedStateHandle)
    private val _state = MutableStateFlow(DetailsExtrasState())
    val state: StateFlow<DetailsExtrasState> = _state.asStateFlow()

    private val seasonCache = mutableMapOf<Int, List<EpisodeItem>>()

    init {
        loadSimilar()
        if (mediaType is MediaType.Details.TvShow) selectSeason(1)
    }

    fun selectSeason(season: Int) {
        val id = mediaType.mediaId
        seasonCache[season]?.let { cached ->
            _state.update { it.copy(season = season, episodes = cached, episodesLoading = false) }
            return
        }
        _state.update { it.copy(season = season, episodes = emptyList(), episodesLoading = true) }
        viewModelScope.launch {
            val list = runCatching {
                val language = preferences.getContentLanguage().first()
                val result = tvShowService.getSeason(id, season, language)
                if (result is ZedMoviesResult.Success) {
                    result.value.episodes.map {
                        EpisodeItem(
                            number = it.episodeNumber,
                            name = it.name.orEmpty(),
                            overview = it.overview.orEmpty(),
                            runtime = it.runtime?.takeIf { r -> r > 0 },
                            stillUrl = it.stillPath?.let(::buildImageUrl)
                        )
                    }
                } else {
                    null
                }
            }.getOrNull()
            if (list != null) seasonCache[season] = list
            _state.update {
                if (it.season == season) it.copy(episodes = list.orEmpty(), episodesLoading = false) else it
            }
        }
    }

    private fun loadSimilar() {
        val id = mediaType.mediaId
        viewModelScope.launch {
            val items = runCatching {
                val language = preferences.getContentLanguage().first()
                val result: ZedMoviesResult<NetworkMiniPage> = if (mediaType is MediaType.Details.TvShow) {
                    tvShowService.getRecommendations(id, language)
                } else {
                    movieService.getRecommendations(id, language)
                }
                if (result is ZedMoviesResult.Success) {
                    result.value.results
                        .filter { it.id > 0 && !it.posterPath.isNullOrBlank() }
                        .map { SimilarItem(it.id, it.title ?: it.name.orEmpty(), it.posterPath?.let(::buildImageUrl)) }
                } else {
                    emptyList()
                }
            }.getOrDefault(emptyList())
            _state.update { it.copy(similar = items) }
        }
    }
}
