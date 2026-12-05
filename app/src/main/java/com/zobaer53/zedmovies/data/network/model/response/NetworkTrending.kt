package com.zobaer53.zedmovies.data.network.model.response

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Hasil /trending/all/day: film dan serial TV yang lagi paling ramai ditonton hari ini. */
@Serializable
data class NetworkTrendingItem(
    val id: Int,
    @SerialName("media_type") val mediaType: String? = null,
    val title: String? = null,
    val name: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null
)

@Serializable
data class NetworkTrendingResponse(
    val results: List<NetworkTrendingItem> = emptyList()
)
