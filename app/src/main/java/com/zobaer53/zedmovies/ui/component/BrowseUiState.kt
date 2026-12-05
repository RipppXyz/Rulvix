package com.zobaer53.zedmovies.ui.component

data class BrowseUiState(
    val main: List<PosterItem> = emptyList(),
    val popular: List<PosterItem> = emptyList(),
    val trending: List<PosterItem> = emptyList(),
    val isLoadingMain: Boolean = true,
    val isLoadingPopular: Boolean = true,
    val isLoadingTrending: Boolean = false
) {
    val isLoading: Boolean get() = isLoadingMain || isLoadingPopular || isLoadingTrending
}
