package com.zobaer53.zedmovies.di

import com.zobaer53.zedmovies.data.repository.MovieRepositoryImpl
import com.zobaer53.zedmovies.data.repository.TvShowRepositoryImpl
import com.zobaer53.zedmovies.domain.repository.MovieRepository
import com.zobaer53.zedmovies.domain.repository.TvShowRepository
import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

/**
 * Movie and TV listings are also needed by the app-wide release notifier (a singleton), so these
 * two repositories are bound at app level instead of per ViewModel. Unscoped: the screens that
 * use them keep working exactly as before.
 */
@Module
@InstallIn(SingletonComponent::class)
interface ListingRepositoryModule {
    @Binds
    fun bindMovieRepository(movieRepositoryImpl: MovieRepositoryImpl): MovieRepository

    @Binds
    fun bindTvShowRepository(tvShowRepositoryImpl: TvShowRepositoryImpl): TvShowRepository
}
