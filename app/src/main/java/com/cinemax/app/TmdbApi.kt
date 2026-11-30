package com.cinemax.app

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query

data class TmdbMovie(
    val id: Int,
    val title: String?,
    val name: String?,
    val overview: String?,
    val poster_path: String?,
    val backdrop_path: String?,
    val vote_average: Double?,
    val release_date: String?,
    val first_air_date: String?
) {
    val displayTitle: String get() = title ?: name ?: "Unknown"
    val year: String get() = (release_date ?: first_air_date ?: "").take(4)
}

data class TmdbResponse(val results: List<TmdbMovie>, val page: Int, val total_pages: Int)

interface TmdbApi {
    @GET("trending/movie/week")
    suspend fun trendingMovies(@Query("api_key") apiKey: String, @Query("language") lang: String = "en-US"): TmdbResponse

    @GET("trending/tv/week")
    suspend fun trendingTv(@Query("api_key") apiKey: String, @Query("language") lang: String = "en-US"): TmdbResponse

    @GET("movie/{id}")
    suspend fun movieDetail(@Path("id") id: Int, @Query("api_key") apiKey: String): TmdbMovie

    @GET("search/movie")
    suspend fun searchMovie(@Query("query") query: String, @Query("api_key") apiKey: String): TmdbResponse

    @GET("search/tv")
    suspend fun searchTv(@Query("query") query: String, @Query("api_key") apiKey: String): TmdbResponse
}

object TmdbConfig {
    // Replace with your TMDB API key (https://www.themoviedb.org/settings/api)
    const val API_KEY = "71668ba32ee3af797a226c1db17bbf40"
    const val BASE_URL = "https://api.themoviedb.org/3/"
    const val IMAGE_BASE = "https://image.tmdb.org/t/p/"
}