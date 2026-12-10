package com.zobaer53.zedmovies.ui.live

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LiveUiState(
    val isLoading: Boolean = true,
    val isError: Boolean = false,
    val channels: List<LiveChannel> = emptyList(),
    val query: String = "",
    val group: String? = null,
    /** [channelKey] channel favorit. */
    val favorites: Set<String> = emptySet()
) {
    val groups: List<String> get() = channels.map { it.group }.distinct().sorted()
    val visible: List<LiveChannel>
        get() = channels.filter { channel ->
            (group == null || (if (group == FavoritesGroup) channel.key in favorites else channel.group == group)) &&
                (query.isBlank() || channel.name.contains(query.trim(), ignoreCase = true))
        }.sortedByDescending { it.key in favorites } // favorit di atas, urutan lain tetap
}

/** Nilai khusus filter kategori: cuma channel favorit. */
internal const val FavoritesGroup = "\u0000favorites"


@HiltViewModel
class LiveViewModel @Inject constructor(
    private val repository: LiveRepository,
    @ApplicationContext private val appContext: Context
) : ViewModel() {
    private val _uiState = MutableStateFlow(LiveUiState(favorites = LiveFavorites.load(appContext)))
    val uiState = _uiState.asStateFlow()

    init {
        load()
    }

    fun load(forceRefresh: Boolean = false) {
        _uiState.update { it.copy(isLoading = true, isError = false) }
        viewModelScope.launch {
            repository.channels(forceRefresh).fold(
                onSuccess = { list -> _uiState.update { it.copy(isLoading = false, channels = list) } },
                onFailure = { _uiState.update { it.copy(isLoading = false, isError = true) } }
            )
        }
    }

    fun onQueryChange(query: String) = _uiState.update { it.copy(query = query) }

    fun onGroupChange(group: String?) = _uiState.update { it.copy(group = group) }

    fun toggleFavorite(channel: LiveChannel) = _uiState.update { state ->
        val next = if (channel.key in state.favorites) state.favorites - channel.key else state.favorites + channel.key
        LiveFavorites.save(appContext, next)
        // Kalau lagi di filter Favorit dan favoritnya habis, balik ke Semua.
        state.copy(favorites = next, group = if (state.group == FavoritesGroup && next.isEmpty()) null else state.group)
    }
}
