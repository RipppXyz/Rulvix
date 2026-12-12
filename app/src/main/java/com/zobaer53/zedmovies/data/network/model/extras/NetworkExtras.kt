package com.zobaer53.zedmovies.data.network.model.extras

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/** Satu episode dari `tv/{id}/season/{n}`. Semua field dibuat longgar biar data TMDB yang bolong nggak bikin gagal. */
@Serializable
data class NetworkEpisode(
    @SerialName("episode_number") val episodeNumber: Int = 0,
    @SerialName("name") val name: String? = null,
    @SerialName("overview") val overview: String? = null,
    @SerialName("runtime") val runtime: Int? = null,
    @SerialName("still_path") val stillPath: String? = null
)

@Serializable
data class NetworkSeasonDetails(
    @SerialName("episodes") val episodes: List<NetworkEpisode> = emptyList()
)

/** Judul ringkas dari `recommendations` (film pakai `title`, serial pakai `name`). */
@Serializable
data class NetworkMini(
    @SerialName("id") val id: Int = 0,
    @SerialName("title") val title: String? = null,
    @SerialName("name") val name: String? = null,
    @SerialName("poster_path") val posterPath: String? = null
)

@Serializable
data class NetworkMiniPage(
    @SerialName("results") val results: List<NetworkMini> = emptyList()
)
