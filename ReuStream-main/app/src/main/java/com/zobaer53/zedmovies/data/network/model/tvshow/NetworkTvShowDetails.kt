

package com.zobaer53.zedmovies.data.network.model.tvshow

import com.zobaer53.zedmovies.data.network.model.common.NetworkCredits
import com.zobaer53.zedmovies.data.network.model.common.NetworkVideos
import com.zobaer53.zedmovies.data.network.model.common.NetworkGenre
import com.zobaer53.zedmovies.data.network.model.common.NetworkProductionCompany
import com.zobaer53.zedmovies.data.network.model.common.NetworkProductionCountry
import com.zobaer53.zedmovies.data.network.model.common.NetworkSpokenLanguage
import com.zobaer53.zedmovies.data.network.serializer.LocalDateSerializer
import com.zobaer53.zedmovies.data.network.util.Constants
import kotlinx.datetime.LocalDate
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
data class NetworkTvShowDetails(
    @SerialName(Constants.Fields.ID)
    val id: Int = 0,

    @SerialName(Constants.Fields.NAME)
    val name: String = "",

    @SerialName(Constants.Fields.ADULT)
    val adult: Boolean = false,

    @SerialName(Constants.Fields.BACKDROP_PATH)
    val backdropPath: String? = null,

    @SerialName(Constants.Fields.CREATED_BY)
    val createdBy: List<NetworkCreatedBy> = emptyList(),

    @SerialName(Constants.Fields.CREDITS)
    val credits: NetworkCredits = NetworkCredits(emptyList(), emptyList()),

    @SerialName(Constants.Fields.VIDEOS)
    val videos: NetworkVideos? = null,

    @SerialName(Constants.Fields.EPISODE_RUN_TIME)
    val episodeRunTime: List<Int> = emptyList(),

    @Serializable(LocalDateSerializer::class)
    @SerialName(Constants.Fields.FIRST_AIR_DATE)
    val firstAirDate: LocalDate? = null,

    @SerialName(Constants.Fields.GENRES)
    val genres: List<NetworkGenre> = emptyList(),

    @SerialName(Constants.Fields.HOMEPAGE)
    val homepage: String = "",

    @SerialName(Constants.Fields.IN_PRODUCTION)
    val inProduction: Boolean = false,

    @SerialName(Constants.Fields.LANGUAGES)
    val languages: List<String> = emptyList(),

    @Serializable(LocalDateSerializer::class)
    @SerialName(Constants.Fields.LAST_AIR_DATE)
    val lastAirDate: LocalDate? = null,

    @SerialName(Constants.Fields.LAST_EPISODE_TO_AIR)
    val lastEpisodeToAir: NetworkEpisode? = null,

    @SerialName(Constants.Fields.NETWORKS)
    val organizations: List<NetworkOrganization> = emptyList(),

    @SerialName(Constants.Fields.NEXT_EPISODE_TO_AIR)
    val nextEpisodeToAir: NetworkEpisode? = null,

    @SerialName(Constants.Fields.NUMBER_OF_EPISODES)
    val numberOfEpisodes: Int = 0,

    @SerialName(Constants.Fields.NUMBER_OF_SEASONS)
    val numberOfSeasons: Int = 0,

    @SerialName(Constants.Fields.ORIGIN_COUNTRY)
    val originCountry: List<String> = emptyList(),

    @SerialName(Constants.Fields.ORIGINAL_LANGUAGE)
    val originalLanguage: String = "",

    @SerialName(Constants.Fields.ORIGINAL_NAME)
    val originalName: String = "",

    @SerialName(Constants.Fields.OVERVIEW)
    val overview: String = "",

    @SerialName(Constants.Fields.POPULARITY)
    val popularity: Double = 0.0,

    @SerialName(Constants.Fields.POSTER_PATH)
    val posterPath: String? = null,

    @SerialName(Constants.Fields.PRODUCTION_COMPANIES)
    val productionCompanies: List<NetworkProductionCompany> = emptyList(),

    @SerialName(Constants.Fields.PRODUCTION_COUNTRIES)
    val productionCountries: List<NetworkProductionCountry> = emptyList(),

    @SerialName(Constants.Fields.SEASONS)
    val seasons: List<NetworkSeason> = emptyList(),

    @SerialName(Constants.Fields.SPOKEN_LANGUAGES)
    val spokenLanguages: List<NetworkSpokenLanguage> = emptyList(),

    @SerialName(Constants.Fields.STATUS)
    val status: String = "",

    @SerialName(Constants.Fields.TAGLINE)
    val tagline: String = "",

    @SerialName(Constants.Fields.TYPE)
    val type: String = "",

    @SerialName(Constants.Fields.VOTE_AVERAGE)
    val voteAverage: Double = 0.0,

    @SerialName(Constants.Fields.VOTE_COUNT)
    val voteCount: Int = 0
)
