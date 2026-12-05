package com.zobaer53.zedmovies.ui.live

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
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
    val group: String? = null
) {
    val groups: List<String> get() = channels.map { it.group }.distinct().sorted()
    val visible: List<LiveChannel>
        get() = channels.filter { channel ->
            (group == null || channel.group == group) &&
                (query.isBlank() || channel.name.contains(query.trim(), ignoreCase = true))
        }
}

@HiltViewModel
class LiveViewModel @Inject constructor(
    private val repository: LiveRepository
) : ViewModel() {
    private val _uiState = MutableStateFlow(LiveUiState())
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
}
