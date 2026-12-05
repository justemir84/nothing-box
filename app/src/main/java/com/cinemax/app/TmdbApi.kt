package com.cinemax.app

import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import java.util.Locale

data class TmdbGenre(val id: Int, val name: String)

data class TmdbSeason(
    val id: Int? = null,
    val name: String? = null,
    val season_number: Int = 0,
    val episode_count: Int? = null,
    val poster_path: String? = null,
    val air_date: String? = null
)

data class TmdbEpisode(
    val id: Int = 0,
    val name: String? = null,
    val overview: String? = null,
    val episode_number: Int = 0,
    val season_number: Int? = null,
    val still_path: String? = null,
    val runtime: Int? = null,
    val air_date: String? = null,
    val vote_average: Double? = null
)

data class TmdbSeasonDetail(val episodes: List<TmdbEpisode> = emptyList())

data class TmdbCreator(
    val id: Int = 0,
    val name: String? = null
)

data class TmdbAggregateRole(
    val character: String? = null,
    val episode_count: Int? = null
)

data class TmdbAggregateCast(
    val id: Int = 0,
    val name: String? = null,
    val order: Int? = null,
    val roles: List<TmdbAggregateRole>? = null
)

data class TmdbAggregateJob(
    val job: String? = null,
    val episode_count: Int? = null
)

data class TmdbAggregateCrew(
    val id: Int = 0,
    val name: String? = null,
    val department: String? = null,
    val jobs: List<TmdbAggregateJob>? = null
)

data class TmdbAggregateCredits(
    val cast: List<TmdbAggregateCast> = emptyList(),
    val crew: List<TmdbAggregateCrew> = emptyList()
)

data class TmdbVideo(
    val id: String? = null,
    val key: String? = null,
    val name: String? = null,
    val site: String? = null,
    val type: String? = null,
    val official: Boolean? = null
)

data class TmdbVideos(val results: List<TmdbVideo> = emptyList())

data class TmdbCertificationItem(val certification: String? = null)

data class TmdbReleaseDateCountry(
    val iso_3166_1: String? = null,
    val release_dates: List<TmdbCertificationItem>? = null
)

data class TmdbReleaseDates(val results: List<TmdbReleaseDateCountry>? = null)

data class TmdbContentRatingItem(
    val iso_3166_1: String? = null,
    val rating: String? = null
)

data class TmdbContentRatings(val results: List<TmdbContentRatingItem>? = null)

data class TmdbMovie(
    val id: Int,
    val title: String? = null,
    val name: String? = null,
    val overview: String? = null,
    val poster_path: String? = null,
    val backdrop_path: String? = null,
    val vote_average: Double? = null,
    val release_date: String? = null,
    val first_air_date: String? = null,
    val genre_ids: List<Int>? = null,
    val genres: List<TmdbGenre>? = null,
    val media_type: String? = null,
    val number_of_seasons: Int? = null,
    val runtime: Int? = null,
    val episode_run_time: List<Int>? = null,
    val seasons: List<TmdbSeason>? = null,
    val videos: TmdbVideos? = null,
    val similar: TmdbResponse? = null,
    val status: String? = null,
    val original_language: String? = null,
    val release_dates: TmdbReleaseDates? = null,
    val content_ratings: TmdbContentRatings? = null,
    val created_by: List<TmdbCreator>? = null,
    val aggregate_credits: TmdbAggregateCredits? = null
) {
    val displayTitle: String get() = title ?: name ?: "Bilinmeyen"
    val year: String get() = (release_date ?: first_air_date ?: "").take(4)
    val mediaType: String get() = media_type ?: if (title != null) "movie" else "tv"

    val genre: String
        get() = genres?.firstOrNull()?.name
            ?: genre_ids?.firstOrNull()?.let { TmdbGenres.names[it] }
            ?: ""

    val rating: String
        get() = vote_average?.takeIf { it > 0.0 }?.let { String.format(Locale.US, "%.1f", it) } ?: ""

    /** Yaş sınıflandırması (TR varsa TR, yoksa ilk dolu değer). */
    val certification: String
        get() {
            if (mediaType == "tv") {
                val results = content_ratings?.results.orEmpty()
                return results.firstOrNull { it.iso_3166_1 == "TR" && !it.rating.isNullOrBlank() }?.rating
                    ?: results.firstOrNull { !it.rating.isNullOrBlank() }?.rating
                    ?: ""
            }
            val results = release_dates?.results.orEmpty()
            val preferred = results.firstOrNull { it.iso_3166_1 == "TR" }
                ?: results.firstOrNull { it.iso_3166_1 == "US" }
            return preferred?.release_dates
                ?.firstOrNull { !it.certification.isNullOrBlank() }
                ?.certification
                ?: ""
        }

    val metaLine: String
        get() {
            val parts = mutableListOf<String>()
            if (year.isNotEmpty()) parts.add(year)
            if (mediaType == "tv" && number_of_seasons != null && number_of_seasons > 0) {
                parts.add("$number_of_seasons Sezon")
            }
            if (mediaType == "movie" && runtime != null && runtime > 0) {
                parts.add("$runtime dk")
            }
            if (genre.isNotEmpty()) parts.add(genre)
            return parts.joinToString(" • ")
        }
}

data class TmdbResponse(
    val results: List<TmdbMovie> = emptyList(),
    val page: Int = 1,
    val total_pages: Int = 1
)

interface TmdbApi {
    @GET("trending/movie/week")
    suspend fun trendingMovies(
        @Query("api_key") apiKey: String,
        @Query("language") lang: String = "tr-TR"
    ): TmdbResponse

    @GET("trending/tv/week")
    suspend fun trendingTv(
        @Query("api_key") apiKey: String,
        @Query("language") lang: String = "tr-TR"
    ): TmdbResponse

    @GET("trending/all/week")
    suspend fun trendingAll(
        @Query("api_key") apiKey: String,
        @Query("language") lang: String = "tr-TR"
    ): TmdbResponse

    @GET("movie/popular")
    suspend fun popularMovies(
        @Query("api_key") apiKey: String,
        @Query("language") lang: String = "tr-TR"
    ): TmdbResponse

    @GET("tv/popular")
    suspend fun popularTv(
        @Query("api_key") apiKey: String,
        @Query("language") lang: String = "tr-TR"
    ): TmdbResponse

    @GET("discover/movie")
    suspend fun discoverMovies(
        @Query("api_key") apiKey: String,
        @Query("language") lang: String = "tr-TR",
        @Query("with_genres") genres: String? = null,
        @Query("with_keywords") keywords: String? = null,
        @Query("with_companies") companies: String? = null,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("vote_count.gte") minVotes: Int? = null,
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("page") page: Int = 1
    ): TmdbResponse

    @GET("discover/tv")
    suspend fun discoverTv(
        @Query("api_key") apiKey: String,
        @Query("language") lang: String = "tr-TR",
        @Query("with_genres") genres: String? = null,
        @Query("with_keywords") keywords: String? = null,
        @Query("with_companies") companies: String? = null,
        @Query("sort_by") sortBy: String = "popularity.desc",
        @Query("vote_count.gte") minVotes: Int? = null,
        @Query("include_adult") includeAdult: Boolean = false,
        @Query("page") page: Int = 1
    ): TmdbResponse

    @GET("movie/{id}")
    suspend fun movieDetail(
        @Path("id") id: Int,
        @Query("api_key") apiKey: String,
        @Query("language") lang: String = "tr-TR",
        @Query("append_to_response") append: String = "videos,similar,release_dates"
    ): TmdbMovie

    @GET("tv/{id}")
    suspend fun tvDetail(
        @Path("id") id: Int,
        @Query("api_key") apiKey: String,
        @Query("language") lang: String = "tr-TR",
        @Query("append_to_response") append: String = "videos,similar,content_ratings,aggregate_credits"
    ): TmdbMovie

    @GET("tv/{id}/season/{seasonNumber}")
    suspend fun tvSeason(
        @Path("id") id: Int,
        @Path("seasonNumber") seasonNumber: Int,
        @Query("api_key") apiKey: String,
        @Query("language") lang: String = "tr-TR"
    ): TmdbSeasonDetail

    @GET("search/multi")
    suspend fun searchMulti(
        @Query("query") query: String,
        @Query("api_key") apiKey: String,
        @Query("language") lang: String = "tr-TR"
    ): TmdbResponse

    @GET("search/movie")
    suspend fun searchMovie(
        @Query("query") query: String,
        @Query("api_key") apiKey: String,
        @Query("language") lang: String = "tr-TR"
    ): TmdbResponse

    @GET("search/tv")
    suspend fun searchTv(
        @Query("query") query: String,
        @Query("api_key") apiKey: String,
        @Query("language") lang: String = "tr-TR"
    ): TmdbResponse
}

object TmdbGenres {
    val names: Map<Int, String> = mapOf(
        28 to "Aksiyon",
        12 to "Macera",
        16 to "Animasyon",
        35 to "Komedi",
        80 to "Suç",
        99 to "Belgesel",
        18 to "Dram",
        10751 to "Aile",
        14 to "Fantastik",
        36 to "Tarih",
        27 to "Korku",
        10402 to "Müzik",
        9648 to "Gizem",
        10749 to "Romantik",
        878 to "Bilim Kurgu",
        10770 to "TV Filmi",
        53 to "Gerilim",
        10752 to "Savaş",
        37 to "Western",
        10759 to "Aksiyon & Macera",
        10762 to "Çocuk",
        10763 to "Haber",
        10764 to "Reality",
        10765 to "Bilim Kurgu & Fantastik",
        10766 to "Pembe Dizi",
        10767 to "Talk Show",
        10768 to "Savaş & Politika"
    )

    val categories: List<TmdbGenre> = listOf(
        TmdbGenre(18, "Dram"),
        TmdbGenre(878, "Fantastik & Bilim Kurgu"),
        TmdbGenre(35, "Komedi"),
        TmdbGenre(28, "Aksiyon"),
        TmdbGenre(27, "Korku"),
        TmdbGenre(10751, "Aile ve Çocuk"),
        TmdbGenre(16, "Yetişkin Animasyonu"),
        TmdbGenre(80, "Suç")
    )
}

object TmdbConfig {
    // Replace with your TMDB API key (https://www.themoviedb.org/settings/api)
    const val API_KEY = "71668ba32ee3af797a226c1db17bbf40"
    const val BASE_URL = "https://api.themoviedb.org/3/"
    const val IMAGE_BASE = "https://image.tmdb.org/t/p/"
}

fun TmdbMovie.hasGenre(genreId: Int): Boolean {
    val ids = genre_ids ?: return genres?.any { it.id == genreId } == true
    if (ids.contains(genreId)) return true
    return when (genreId) {
        878 -> ids.contains(10765) || ids.contains(14)
        18 -> ids.contains(10766)
        10751 -> ids.contains(10762)
        else -> false
    }
}
