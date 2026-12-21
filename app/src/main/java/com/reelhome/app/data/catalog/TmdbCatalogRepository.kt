package com.reelhome.app.data.catalog

import com.reelhome.app.core.model.CatalogFilters
import com.reelhome.app.core.model.Episode
import com.reelhome.app.core.model.FeedSection
import com.reelhome.app.core.model.Genre
import com.reelhome.app.core.model.Genres
import com.reelhome.app.core.model.MediaType
import com.reelhome.app.core.model.Person
import com.reelhome.app.core.model.Provider
import com.reelhome.app.core.model.ProviderAvailability
import com.reelhome.app.core.model.ProviderKind
import com.reelhome.app.core.model.Season
import com.reelhome.app.core.model.SortOrder
import com.reelhome.app.core.model.Title
import com.reelhome.app.core.model.TitleDetails
import com.reelhome.app.core.model.TitlePage
import com.reelhome.app.database.CacheDao
import com.reelhome.app.database.CacheEntity
import com.reelhome.app.network.CountryProvidersDto
import com.reelhome.app.network.DetailsDto
import com.reelhome.app.network.ProviderDto
import com.reelhome.app.network.TitleDto
import com.reelhome.app.network.TitlePageDto
import com.reelhome.app.network.TmdbApi
import java.io.IOException
import java.time.LocalDate
import javax.inject.Inject
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.json.Json

/**
 * TMDB-backed catalogue. Feed rows are cached in Room so the home screen still
 * shows the last results offline; anything not cached surfaces a real error.
 */
class TmdbCatalogRepository @Inject constructor(
    private val api: TmdbApi,
    private val cache: CacheDao,
    private val json: Json
) : CatalogRepository {

    override val isDemo: Boolean = false

    // Short dramas aren't a TMDB category, so that row is demo-only.
    override val supportedSections: List<FeedSection> = FeedSection.entries - FeedSection.SHORT_DRAMAS

    // Feed and onboarding requests share the same upstream rate limit.
    private val slots = Semaphore(3)

    private suspend fun <T> request(load: suspend () -> T): T = slots.withPermit {
        for (attempt in 1..2) {
            try {
                return@withPermit load()
            } catch (error: retrofit2.HttpException) {
                if (error.code() != 429) throw error
                val header = error.response()?.headers()?.get("Retry-After")
                val seconds = if (header == null) attempt.toLong() else header.toLongOrNull() ?: throw error
                // Leave long cooldowns to manual retry. Never retry earlier than requested.
                if (seconds !in 0L..5L) throw error
                delay(seconds * 1000 + kotlin.random.Random.nextLong(150, 450))
            }
        }
        load()
    }

    private val region = "IN"
    private val today: String get() = LocalDate.now().toString()

    override suspend fun section(section: FeedSection): List<Title> = cached("section:${section.name}") {
        when (section) {
            FeedSection.TRENDING_TODAY -> request { api.trending() }.titles(null)
            FeedSection.POPULAR_IN_INDIA -> request { api.popularMovies(region) }.titles(MediaType.MOVIE)
            FeedSection.LATEST_BOLLYWOOD -> request { api.discoverMovies(
                mapOf(
                    "with_original_language" to "hi",
                    "region" to region,
                    "sort_by" to "primary_release_date.desc",
                    "primary_release_date.lte" to today,
                    "vote_count.gte" to "10"
                )
            ) }.titles(MediaType.MOVIE)
            FeedSection.SOUTH_INDIAN -> request { api.discoverMovies(
                mapOf(
                    "with_original_language" to "ta|te|ml|kn",
                    "sort_by" to "popularity.desc",
                    "primary_release_date.lte" to today
                )
            ) }.titles(MediaType.MOVIE)
            FeedSection.HOLLYWOOD -> request { api.discoverMovies(
                mapOf(
                    "with_original_language" to "en",
                    "with_origin_country" to "US",
                    "sort_by" to "popularity.desc"
                )
            ) }.titles(MediaType.MOVIE)
            FeedSection.POPULAR_SERIES -> request { api.discoverTv(
                mapOf("watch_region" to region, "sort_by" to "popularity.desc", "with_watch_monetization_types" to "flatrate")
            ) }.titles(MediaType.TV)
            FeedSection.K_DRAMAS -> request { api.discoverTv(
                mapOf("with_original_language" to "ko", "with_genres" to "18", "sort_by" to "popularity.desc")
            ) }.titles(MediaType.TV)
            FeedSection.ANIME -> request { api.discoverTv(
                mapOf("with_original_language" to "ja", "with_genres" to "16", "sort_by" to "popularity.desc")
            ) }.titles(MediaType.TV)
            FeedSection.TOP_RATED -> request { api.topRatedMovies(region) }.titles(MediaType.MOVIE)
            FeedSection.UPCOMING -> request { api.upcomingMovies(region) }.titles(MediaType.MOVIE)
            FeedSection.SHORT_DRAMAS -> emptyList()
        }
    }

    override suspend fun details(type: MediaType, id: Long): TitleDetails {
        val dto = try {
            if (type == MediaType.MOVIE) request { api.movieDetails(id) } else request { api.tvDetails(id) }
        } catch (error: Exception) {
            // A large combined response can fail if any optional section is unavailable.
            // Keep the title, cast and trailers usable without retrying permanent HTTP errors.
            if (error !is IOException && error !is kotlinx.serialization.SerializationException &&
                !(error is retrofit2.HttpException && error.code() in 500..599)) throw error
            if (type == MediaType.MOVIE) request { api.movieDetails(id, "credits,videos") }
            else request { api.tvDetails(id, "credits,videos") }
        }
        return dto.toDetails(type)
    }

    override suspend fun episodes(tvId: Long, season: Int): List<Episode> =
        request { api.season(tvId, season) }.episodes.map {
            Episode(it.episodeNumber, it.name, it.overview, TmdbImages.still(it.stillPath), it.runtime, it.airDate)
        }

    override suspend fun search(query: String, filters: CatalogFilters, page: Int): TitlePage {
        if (query.isBlank()) return discover(filters, page)
        val dto = request { api.searchMulti(query.trim(), page) }
        val titles = dto.results
            .filter { it.mediaType == "movie" || it.mediaType == "tv" }
            .map { it.toTitle(null) }
            .filter { matchesClientSide(it, filters) }
        return TitlePage(titles, dto.page, dto.totalPages)
    }

    override suspend fun discover(filters: CatalogFilters, page: Int): TitlePage {
        val type = filters.type ?: MediaType.MOVIE
        val params = buildMap {
            put("page", page.toString())
            put("sort_by", sortKey(filters.sort, type))
            filters.genreId?.let { genre ->
                val ids = if (type == MediaType.TV) {
                    Genres.all.firstOrNull { it.movieId == genre }?.tvIds?.ifEmpty { listOf(genre) } ?: listOf(genre)
                } else listOf(genre)
                put("with_genres", ids.joinToString("|"))
            }
            filters.language?.let { put("with_original_language", it) }
            filters.country?.let { put("with_origin_country", it) }
            val dateKey = if (type == MediaType.TV) "first_air_date" else "primary_release_date"
            filters.yearFrom?.let { put("$dateKey.gte", "$it-01-01") }
            filters.yearTo?.let { put("$dateKey.lte", "$it-12-31") }
            filters.minRating?.let {
                put("vote_average.gte", it.toString())
                put("vote_count.gte", "50")
            }
            filters.maxRuntime?.let { put("with_runtime.lte", it.toString()) }
            filters.providerId?.let {
                put("with_watch_providers", it.toString())
                put("watch_region", region)
            }
            if (filters.sort == SortOrder.RATING) put("vote_count.gte", "200")
        }
        val dto = if (type == MediaType.TV) request { api.discoverTv(params) } else request { api.discoverMovies(params) }
        return TitlePage(dto.titles(type), dto.page, dto.totalPages)
    }

    override suspend fun searchPeople(query: String): List<Person> =
        if (query.isBlank()) emptyList() else request { api.searchPeople(query.trim()) }.results.map {
            Person(it.id, it.name, it.department.orEmpty(), TmdbImages.profile(it.profilePath),
                it.knownFor.take(2).mapNotNull { k -> k.title ?: k.name }.joinToString(", "))
        }

    override suspend fun popularActors(): List<Person> = cachedPeople("people:actors") {
        (request { api.popularPeople(1) }.results + request { api.popularPeople(2) }.results)
            .filter { it.department == "Acting" && it.profilePath != null }
            .map { Person(it.id, it.name, "Actor", TmdbImages.profile(it.profilePath)) }
    }

    override suspend fun popularDirectors(): List<Person> = cachedPeople("people:directors") {
        // Directors of currently popular titles, de-duplicated.
        val ids = request { api.popularMovies(region) }.results.take(12).map { it.id }
        ids.mapNotNull { id ->
            runCatching { request { api.movieDetails(id, append = "credits") }.credits?.crew }.getOrNull()
                ?.firstOrNull { it.job == "Director" }
                ?.let { Person(it.id, it.name, "Director", TmdbImages.profile(it.profilePath)) }
        }.distinctBy { it.id }
    }

    override suspend fun providers(): List<Provider> =
        request { api.movieProviders(region) }.results
            .sortedBy { it.displayPriority }
            .take(14)
            .map { Provider(it.providerId, it.providerName, TmdbImages.logo(it.logoPath)) }

    override suspend fun onboardingTitles(): List<Title> = cached("onboarding:mixed:v2") {
        val trending = request { api.trending() }.titles(null)
        val movies = request { api.popularMovies(region) }.titles(MediaType.MOVIE)
        val series = runCatching { section(FeedSection.POPULAR_SERIES) }.getOrDefault(emptyList())
        (trending + movies + series.take(10))
            .filter { it.posterUrl != null }
            .distinctBy { it.key }
            .take(50)
    }

    // ------------------------------------------------------------------ helpers

    private suspend fun cached(key: String, load: suspend () -> List<Title>): List<Title> {
        val serializer = ListSerializer(Title.serializer())
        return try {
            val fresh = load()
            cache.put(CacheEntity(key, json.encodeToString(serializer, fresh), System.currentTimeMillis()))
            fresh
        } catch (e: Exception) {
            if (e !is IOException && !(e is retrofit2.HttpException && (e.code() >= 500 || e.code() == 429))) throw e
            val stored = cache.get(key) ?: throw e
            json.decodeFromString(serializer, stored.json)
        }
    }

    private suspend fun cachedPeople(key: String, load: suspend () -> List<Person>): List<Person> {
        val serializer = ListSerializer(Person.serializer())
        return try {
            val fresh = load()
            cache.put(CacheEntity(key, json.encodeToString(serializer, fresh), System.currentTimeMillis()))
            fresh
        } catch (e: Exception) {
            if (e !is IOException && !(e is retrofit2.HttpException && (e.code() >= 500 || e.code() == 429))) throw e
            val stored = cache.get(key) ?: throw e
            json.decodeFromString(serializer, stored.json)
        }
    }

    private fun sortKey(sort: SortOrder, type: MediaType) = when (sort) {
        SortOrder.POPULARITY -> "popularity.desc"
        SortOrder.RATING -> "vote_average.desc"
        SortOrder.NEWEST -> if (type == MediaType.TV) "first_air_date.desc" else "primary_release_date.desc"
    }

    private fun matchesClientSide(t: Title, f: CatalogFilters): Boolean {
        val genreSet = f.genreId?.let { Genres.expand(listOf(it)) }
        return (f.type == null || t.type == f.type) &&
            (genreSet == null || t.genreIds.any { it in genreSet }) &&
            (f.language == null || t.language == f.language) &&
            (f.country == null || f.country in t.countries) &&
            (f.yearFrom == null || (t.year ?: 0) >= f.yearFrom) &&
            (f.yearTo == null || (t.year ?: 9999) <= f.yearTo) &&
            (f.minRating == null || t.rating >= f.minRating)
    }

    private fun TitlePageDto.titles(type: MediaType?): List<Title> =
        results.filter { type != null || it.mediaType == "movie" || it.mediaType == "tv" }
            .map { it.toTitle(type) }

    private fun TitleDto.toTitle(forced: MediaType?): Title {
        val type = forced ?: MediaType.from(mediaType ?: "movie")
        val date = releaseDate?.takeIf { it.isNotBlank() } ?: firstAirDate
        return Title(
            id = id,
            type = type,
            name = title ?: name ?: "Untitled",
            year = date?.take(4)?.toIntOrNull(),
            overview = overview.orEmpty(),
            posterUrl = TmdbImages.poster(posterPath),
            backdropUrl = TmdbImages.backdrop(backdropPath),
            rating = voteAverage,
            voteCount = voteCount,
            popularity = popularity,
            genreIds = genreIds,
            language = originalLanguage.orEmpty(),
            countries = originCountry
        )
    }

    private fun DetailsDto.toDetails(type: MediaType): TitleDetails {
        val date = releaseDate?.takeIf { it.isNotBlank() } ?: firstAirDate
        val directors = if (type == MediaType.TV) {
            createdBy.map { Person(it.id, it.name, "Creator", TmdbImages.profile(it.profilePath)) }
        } else {
            credits?.crew.orEmpty().filter { it.job == "Director" }
                .map { Person(it.id, it.name, "Director", TmdbImages.profile(it.profilePath)) }
        }
        val cast = credits?.cast.orEmpty().take(20)
            .map { Person(it.id, it.name, it.character.orEmpty(), TmdbImages.profile(it.profilePath)) }
        val runtime = runtime ?: episodeRunTime.firstOrNull()
        val trailer = videos?.results.orEmpty()
            .filter { it.site == "YouTube" && (it.type == "Trailer" || it.type == "Teaser") }
            .sortedByDescending { it.official }
            .firstOrNull()
        val title = Title(
            id = id,
            type = type,
            name = this.title ?: name ?: "Untitled",
            year = date?.take(4)?.toIntOrNull(),
            overview = overview.orEmpty(),
            posterUrl = TmdbImages.poster(posterPath),
            backdropUrl = TmdbImages.backdrop(backdropPath),
            rating = voteAverage,
            voteCount = voteCount,
            popularity = popularity,
            genreIds = genres.map { it.id },
            language = originalLanguage.orEmpty(),
            countries = originCountry,
            runtimeMinutes = runtime,
            castIds = cast.map { it.id },
            directorIds = directors.map { it.id }
        )
        return TitleDetails(
            title = title,
            genres = genres.map { Genre(it.id, it.name) },
            runtimeMinutes = runtime,
            cast = cast,
            directors = directors,
            trailerUrl = trailer?.let { "https://www.youtube.com/watch?v=${it.key}" },
            seasons = seasons.filter { it.seasonNumber > 0 }.map { Season(it.seasonNumber, it.name, it.episodeCount) },
            providers = watchProviders?.results?.get(region)?.toAvailability(),
            similar = similar?.titles(type).orEmpty(),
            recommended = recommendations?.titles(type).orEmpty()
        )
    }

    private fun CountryProvidersDto.toAvailability(): ProviderAvailability {
        fun List<ProviderDto>.mapped() = sortedBy { it.displayPriority }
            .map { Provider(it.providerId, it.providerName, TmdbImages.logo(it.logoPath)) }
        return ProviderAvailability(
            link = link,
            groups = mapOf(
                ProviderKind.SUBSCRIPTION to flatrate.mapped(),
                ProviderKind.FREE to free.mapped(),
                ProviderKind.ADS to ads.mapped(),
                ProviderKind.RENT to rent.mapped(),
                ProviderKind.BUY to buy.mapped()
            ).filterValues { it.isNotEmpty() }
        )
    }
}

object TmdbImages {
    private val BASE = com.reelhome.app.network.TmdbEndpoints.imageBase
    fun poster(path: String?) = path?.let { "${BASE}w342$it" }
    fun backdrop(path: String?) = path?.let { "${BASE}w780$it" }
    fun profile(path: String?) = path?.let { "${BASE}w185$it" }
    fun logo(path: String?) = path?.let { "${BASE}w92$it" }
    fun still(path: String?) = path?.let { "${BASE}w300$it" }
}
