package com.zobaer53.zedmovies.data.network.api.service

import com.zobaer53.zedmovies.data.common.result.ZedMoviesResult
import com.zobaer53.zedmovies.data.network.model.response.NetworkTrendingResponse
import retrofit2.http.GET
import retrofit2.http.Query

interface TrendingService {
    @GET("trending/all/day")
    suspend fun getAllToday(
        @Query("language") language: String
    ): ZedMoviesResult<NetworkTrendingResponse>
}
