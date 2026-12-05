package com.zobaer53.zedmovies.ui.person

import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zobaer53.zedmovies.data.common.result.ZedMoviesResult
import com.zobaer53.zedmovies.data.datastore.PreferencesDataStoreDataSource
import com.zobaer53.zedmovies.data.network.api.zedMoviesApi
import com.zobaer53.zedmovies.data.network.model.person.NetworkPerson
import com.zobaer53.zedmovies.data.network.model.person.NetworkPersonCredit
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

sealed interface PersonUiState {
    data object Loading : PersonUiState
    data object Error : PersonUiState
    data class Success(
        val person: NetworkPerson,
        val knownFor: List<NetworkPersonCredit>,
        val filmography: List<Pair<String, List<NetworkPersonCredit>>>
    ) : PersonUiState
}

@HiltViewModel
class PersonViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val api: zedMoviesApi,
    private val preferences: PreferencesDataStoreDataSource
) : ViewModel() {

    private val personId: Int = checkNotNull(savedStateHandle[PersonDestination.idArgument])

    private val _state = MutableStateFlow<PersonUiState>(PersonUiState.Loading)
    val state: StateFlow<PersonUiState> = _state.asStateFlow()

    init {
        load()
    }

    fun load() {
        _state.value = PersonUiState.Loading
        viewModelScope.launch {
            try {
                val language = preferences.getContentLanguage().first()
                val detailsResult = api.personService.getDetails(personId, language)
                val creditsResult = api.personService.getCredits(personId, language)
                if (detailsResult !is ZedMoviesResult.Success) {
                    _state.value = PersonUiState.Error
                    return@launch
                }
                val credits = if (creditsResult is ZedMoviesResult.Success) {
                    creditsResult.value.cast
                        .filter { it.mediaType == "movie" || it.mediaType == "tv" }
                        .distinctBy { it.mediaType + it.id }
                } else {
                    emptyList()
                }
                val knownFor = credits.filter { it.posterPath != null }
                    .sortedByDescending { it.popularity }
                    .take(12)
                val filmography = credits
                    .groupBy { yearOf(it) }
                    .toList()
                    .sortedByDescending { if (it.first == NO_YEAR) "9999" else it.first }
                    .map { (year, list) -> year to list.sortedByDescending { it.popularity } }
                _state.value = PersonUiState.Success(detailsResult.value, knownFor, filmography)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = PersonUiState.Error
            }
        }
    }

    private fun yearOf(credit: NetworkPersonCredit): String {
        val date = if (credit.mediaType == "tv") credit.firstAirDate else credit.releaseDate
        return date?.take(4)?.takeIf { it.length == 4 && it.all(Char::isDigit) } ?: NO_YEAR
    }

    companion object {
        const val NO_YEAR = "—"
    }
}
