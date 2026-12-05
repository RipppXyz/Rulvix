package com.zobaer53.zedmovies.data.network.api.service

import com.zobaer53.zedmovies.data.common.result.ZedMoviesResult
import com.zobaer53.zedmovies.data.network.model.person.NetworkPerson
import com.zobaer53.zedmovies.data.network.model.person.NetworkPersonCredits
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

interface PersonService {
    @GET("person/{id}")
    suspend fun getDetails(
        @Path("id") id: Int,
        @Query("language") language: String
    ): ZedMoviesResult<NetworkPerson>

    @GET("person/{id}/combined_credits")
    suspend fun getCredits(
        @Path("id") id: Int,
        @Query("language") language: String
    ): ZedMoviesResult<NetworkPersonCredits>
}
