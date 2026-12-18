package com.reelhome.app.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class MediaType(val path: String, val label: String) {
    MOVIE("movie", "Movie"),
    TV("tv", "Series");

    companion object {
        fun from(path: String): MediaType = entries.firstOrNull { it.path == path } ?: MOVIE
    }
}

/** A movie or series as shown in rows, grids and search results. */
@Serializable
data class Title(
    val id: Long,
    val type: MediaType,
    val name: String,
    val year: Int? = null,
    val overview: String = "",
    val posterUrl: String? = null,
    val backdropUrl: String? = null,
    val rating: Double = 0.0,
    val voteCount: Int = 0,
    val popularity: Double = 0.0,
    val genreIds: List<Int> = emptyList(),
    val language: String = "",
    val countries: List<String> = emptyList(),
    val runtimeMinutes: Int? = null,
    val castIds: List<Long> = emptyList(),
    val directorIds: List<Long> = emptyList(),
    val isShortDrama: Boolean = false,
    /** Demo titles have no artwork; this picks their generated poster colours. */
    val demoPalette: Int = -1
) {
    val key: String get() = "${type.path}:$id"
    val isDemo: Boolean get() = demoPalette >= 0
}

@Serializable
data class Person(
    val id: Long,
    val name: String,
    val role: String = "",
    val photoUrl: String? = null,
    val knownFor: String = ""
)

data class Genre(val id: Int, val name: String)

data class Provider(val id: Int, val name: String, val logoUrl: String?)

enum class ProviderKind(val label: String) {
    SUBSCRIPTION("Subscription"),
    FREE("Free"),
    ADS("Free with ads"),
    RENT("Rent"),
    BUY("Buy")
}

data class ProviderAvailability(
    /** Watch page for this title (TMDB / JustWatch). */
    val link: String?,
    val groups: Map<ProviderKind, List<Provider>>
) {
    val isEmpty: Boolean get() = groups.values.all { it.isEmpty() }
}

data class Season(val number: Int, val name: String, val episodeCount: Int)

data class Episode(
    val number: Int,
    val name: String,
    val overview: String,
    val stillUrl: String?,
    val runtimeMinutes: Int?,
    val airDate: String?
)

data class TitleDetails(
    val title: Title,
    val genres: List<Genre>,
    val runtimeMinutes: Int?,
    val cast: List<Person>,
    val directors: List<Person>,
    val trailerUrl: String?,
    val seasons: List<Season>,
    val providers: ProviderAvailability?,
    val similar: List<Title>,
    val recommended: List<Title>
)

enum class SortOrder(val label: String) {
    POPULARITY("Most popular"),
    RATING("Top rated"),
    NEWEST("Newest")
}

/** Filters shared by Explore and Search. Null means "any". */
data class CatalogFilters(
    val type: MediaType? = null,
    val genreId: Int? = null,
    val language: String? = null,
    val country: String? = null,
    val yearFrom: Int? = null,
    val yearTo: Int? = null,
    val minRating: Double? = null,
    val maxRuntime: Int? = null,
    val providerId: Int? = null,
    val sort: SortOrder = SortOrder.POPULARITY
) {
    val isEmpty: Boolean
        get() = genreId == null && language == null && country == null && yearFrom == null &&
            yearTo == null && minRating == null && maxRuntime == null && providerId == null
}

data class TitlePage(val results: List<Title>, val page: Int, val totalPages: Int)

/** Home feed rows. Some only exist in demo mode, where they can be verified. */
enum class FeedSection(val label: String) {
    TRENDING_TODAY("Trending today"),
    POPULAR_IN_INDIA("Popular in India"),
    LATEST_BOLLYWOOD("Latest Bollywood movies"),
    SOUTH_INDIAN("South Indian cinema"),
    HOLLYWOOD("Hollywood movies"),
    POPULAR_SERIES("Popular web series"),
    K_DRAMAS("K-Dramas"),
    ANIME("Anime"),
    TOP_RATED("Top-rated movies"),
    UPCOMING("Upcoming releases"),
    SHORT_DRAMAS("Short dramas")
}
