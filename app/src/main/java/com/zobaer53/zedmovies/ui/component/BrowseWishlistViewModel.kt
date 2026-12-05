package com.zobaer53.zedmovies.ui.component

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.zobaer53.zedmovies.domain.repository.WishlistRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** Buat menu titik tiga di kartu Movies / TV Show: tambah atau hapus dari wishlist. */
@HiltViewModel
class BrowseWishlistViewModel @Inject constructor(
    private val repository: WishlistRepository
) : ViewModel() {

    val movieIds: StateFlow<Set<Int>> = repository.getMovies()
        .map { list -> list.map { it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    val tvShowIds: StateFlow<Set<Int>> = repository.getTvShows()
        .map { list -> list.map { it.id }.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptySet())

    fun toggle(isTv: Boolean, id: Int, saved: Boolean) {
        viewModelScope.launch {
            try {
                when {
                    isTv && saved -> repository.removeTvShowFromWishlist(id)
                    isTv -> repository.addTvShowToWishlist(id)
                    saved -> repository.removeMovieFromWishlist(id)
                    else -> repository.addMovieToWishlist(id)
                }
            } catch (e: Exception) {
                // gagal nyimpen: diem aja, user bisa coba lagi
            }
        }
    }
}
