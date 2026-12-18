package com.reelhome.app.network

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import retrofit2.http.GET
import retrofit2.http.Path
import retrofit2.http.Query
import retrofit2.http.QueryMap

/** The TMDB v3 endpoints ReelHome uses. Region defaults to India. */
interface TmdbApi {

    @GET("trending/all/day")
    suspend fun trending(@Query("page") page: Int = 1): TitlePageDto

    @GET("movie/popular")
    suspend fun popularMovies(@Query("region") region: String, @Query("page") page: Int = 1): TitlePageDto

    @GET("movie/top_rated")
    suspend fun topRatedMovies(@Query("region") region: String, @Query("page") page: Int = 1): TitlePageDto

    @GET("movie/upcoming")
    suspend fun upcomingMovies(@Query("region") region: String, @Query("page") page: Int = 1): TitlePageDto

    @GET("tv/popular")
    suspend fun popularTv(@Query("page") page: Int = 1): TitlePageDto

    @GET("discover/movie")
    suspend fun discoverMovies(@QueryMap params: Map<String, String>): TitlePageDto

    @GET("discover/tv")
    suspend fun discoverTv(@QueryMap params: Map<String, String>): TitlePageDto

    @GET("movie/{id}")
    suspend fun movieDetails(
        @Path("id") id: Long,
        @Query("append_to_response") append: String = "credits,videos,similar,recommendations,watch/providers"
    ): DetailsDto

    @GET("tv/{id}")
    suspend fun tvDetails(
        @Path("id") id: Long,
        @Query("append_to_response") append: String = "credits,videos,similar,recommendations,watch/providers"
    ): DetailsDto

    @GET("tv/{id}/season/{season}")
    suspend fun season(@Path("id") id: Long, @Path("season") season: Int): SeasonDetailsDto

    @GET("search/multi")
    suspend fun searchMulti(@Query("query") query: String, @Query("page") page: Int): TitlePageDto

    @GET("search/person")
    suspend fun searchPeople(@Query("query") query: String): PersonPageDto

    @GET("person/popular")
    suspend fun popularPeople(@Query("page") page: Int = 1): PersonPageDto

    @GET("watch/providers/movie")
    suspend fun movieProviders(@Query("watch_region") region: String): ProviderListDto
}

@Serializable
data class TitlePageDto(
    val page: Int = 1,
    val results: List<TitleDto> = emptyList(),
    @SerialName("total_pages") val totalPages: Int = 1
)

@Serializable
data class TitleDto(
    val id: Long,
    val title: String? = null,
    val name: String? = null,
    @SerialName("media_type") val mediaType: String? = null,
    @SerialName("original_language") val originalLanguage: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val popularity: Double = 0.0,
    @SerialName("genre_ids") val genreIds: List<Int> = emptyList(),
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("origin_country") val originCountry: List<String> = emptyList()
)

@Serializable
data class GenreDto(val id: Int, val name: String)

@Serializable
data class CastDto(
    val id: Long,
    val name: String,
    val character: String? = null,
    @SerialName("profile_path") val profilePath: String? = null
)

@Serializable
data class CrewDto(
    val id: Long,
    val name: String,
    val job: String? = null,
    @SerialName("profile_path") val profilePath: String? = null
)

@Serializable
data class CreditsDto(
    val cast: List<CastDto> = emptyList(),
    val crew: List<CrewDto> = emptyList()
)

@Serializable
data class VideoDto(
    val key: String,
    val site: String = "",
    val type: String = "",
    val name: String = "",
    val official: Boolean = false
)

@Serializable
data class VideosDto(val results: List<VideoDto> = emptyList())

@Serializable
data class ProviderDto(
    @SerialName("provider_id") val providerId: Int,
    @SerialName("provider_name") val providerName: String,
    @SerialName("logo_path") val logoPath: String? = null,
    @SerialName("display_priority") val displayPriority: Int = 999
)

@Serializable
data class CountryProvidersDto(
    val link: String? = null,
    val flatrate: List<ProviderDto> = emptyList(),
    val free: List<ProviderDto> = emptyList(),
    val ads: List<ProviderDto> = emptyList(),
    val rent: List<ProviderDto> = emptyList(),
    val buy: List<ProviderDto> = emptyList()
)

@Serializable
data class WatchProvidersDto(val results: Map<String, CountryProvidersDto> = emptyMap())

@Serializable
data class ProviderListDto(val results: List<ProviderDto> = emptyList())

@Serializable
data class SeasonDto(
    @SerialName("season_number") val seasonNumber: Int,
    val name: String = "",
    @SerialName("episode_count") val episodeCount: Int = 0
)

@Serializable
data class EpisodeDto(
    @SerialName("episode_number") val episodeNumber: Int,
    val name: String = "",
    val overview: String = "",
    @SerialName("still_path") val stillPath: String? = null,
    val runtime: Int? = null,
    @SerialName("air_date") val airDate: String? = null
)

@Serializable
data class SeasonDetailsDto(val episodes: List<EpisodeDto> = emptyList())

@Serializable
data class DetailsDto(
    val id: Long,
    val title: String? = null,
    val name: String? = null,
    val overview: String? = null,
    @SerialName("poster_path") val posterPath: String? = null,
    @SerialName("backdrop_path") val backdropPath: String? = null,
    @SerialName("vote_average") val voteAverage: Double = 0.0,
    @SerialName("vote_count") val voteCount: Int = 0,
    val popularity: Double = 0.0,
    val genres: List<GenreDto> = emptyList(),
    val runtime: Int? = null,
    @SerialName("episode_run_time") val episodeRunTime: List<Int> = emptyList(),
    @SerialName("release_date") val releaseDate: String? = null,
    @SerialName("first_air_date") val firstAirDate: String? = null,
    @SerialName("original_language") val originalLanguage: String? = null,
    @SerialName("origin_country") val originCountry: List<String> = emptyList(),
    val seasons: List<SeasonDto> = emptyList(),
    val credits: CreditsDto? = null,
    val videos: VideosDto? = null,
    val similar: TitlePageDto? = null,
    val recommendations: TitlePageDto? = null,
    @SerialName("watch/providers") val watchProviders: WatchProvidersDto? = null,
    @SerialName("created_by") val createdBy: List<CrewDto> = emptyList()
)

@Serializable
data class PersonDto(
    val id: Long,
    val name: String,
    @SerialName("profile_path") val profilePath: String? = null,
    @SerialName("known_for_department") val department: String? = null,
    @SerialName("known_for") val knownFor: List<TitleDto> = emptyList()
)

@Serializable
data class PersonPageDto(val results: List<PersonDto> = emptyList())
