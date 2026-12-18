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
import javax.inject.Inject

/** Demo mode: works offline with invented content, clearly labelled in the UI. */
class DemoCatalogRepository @Inject constructor() : CatalogRepository {

    override val isDemo: Boolean = true
    override val supportedSections: List<FeedSection> = FeedSection.entries

    private val all = DemoData.titles
    private val released = all.filter { (it.year ?: 0) <= DemoData.CURRENT_YEAR }

    private val demoProviders = listOf(
        Provider(1, "StreamBox", null),
        Provider(2, "CinePass", null),
        Provider(3, "FreeFlix", null),
        Provider(4, "RentNow", null)
    )

    override suspend fun section(section: FeedSection): List<Title> = when (section) {
        FeedSection.TRENDING_TODAY -> released.sortedByDescending { it.popularity }.take(12)
        FeedSection.POPULAR_IN_INDIA -> released.filter { "IN" in it.countries }.sortedByDescending { it.popularity }
        FeedSection.LATEST_BOLLYWOOD -> released.filter { it.language == "hi" && it.type == MediaType.MOVIE }
            .sortedByDescending { it.year }
        FeedSection.SOUTH_INDIAN -> released.filter { it.language in setOf("ta", "te", "ml", "kn") }
        FeedSection.HOLLYWOOD -> released.filter { it.language == "en" && it.type == MediaType.MOVIE }
        FeedSection.POPULAR_SERIES -> released.filter { it.type == MediaType.TV && !it.isShortDrama }
        FeedSection.K_DRAMAS -> released.filter { it.language == "ko" }
        FeedSection.ANIME -> released.filter { it.language == "ja" && 16 in it.genreIds }
        FeedSection.TOP_RATED -> released.filter { it.type == MediaType.MOVIE }.sortedByDescending { it.rating }
        FeedSection.UPCOMING -> all.filter { (it.year ?: 0) > DemoData.CURRENT_YEAR }
        FeedSection.SHORT_DRAMAS -> all.filter { it.isShortDrama }
    }

    override suspend fun details(type: MediaType, id: Long): TitleDetails {
        val title = all.firstOrNull { it.id == id && it.type == type }
            ?: throw NoSuchElementException("Title not found")
        val sameGenre = released.filter { it.key != title.key && it.genreIds.any { g -> g in title.genreIds } }
        val sameLanguage = released.filter { it.key != title.key && it.language == title.language }
        val seasons = if (type == MediaType.TV) {
            val count = if (title.isShortDrama) 1 else 2
            (1..count).map { Season(it, "Season $it", if (title.isShortDrama) 60 else 8) }
        } else emptyList()
        val providers = ProviderAvailability(
            link = null,
            groups = mapOf(
                ProviderKind.SUBSCRIPTION to listOf(demoProviders[(title.id % 2).toInt()]),
                ProviderKind.ADS to if (title.rating > 7.5) listOf(demoProviders[2]) else emptyList(),
                ProviderKind.RENT to listOf(demoProviders[3])
            ).filterValues { it.isNotEmpty() }
        )
        return TitleDetails(
            title = title,
            genres = title.genreIds.map { Genre(it, Genres.name(it)) },
            runtimeMinutes = title.runtimeMinutes,
            cast = title.castIds.mapNotNull { DemoData.person(it) },
            directors = title.directorIds.mapNotNull { DemoData.person(it) },
            trailerUrl = null,
            seasons = seasons,
            providers = if ((title.year ?: 0) > DemoData.CURRENT_YEAR) null else providers,
            similar = sameGenre.take(10),
            recommended = (sameLanguage + sameGenre).distinctBy { it.key }.take(10)
        )
    }

    override suspend fun episodes(tvId: Long, season: Int): List<Episode> {
        val title = all.firstOrNull { it.id == tvId && it.type == MediaType.TV } ?: return emptyList()
        val count = if (title.isShortDrama) 60 else 8
        return (1..count).map { n ->
            Episode(
                number = n,
                name = if (title.isShortDrama) "Episode $n" else "Chapter $n",
                overview = "Sample episode description for demo mode.",
                stillUrl = null,
                runtimeMinutes = title.runtimeMinutes,
                airDate = "${title.year}-01-${(n % 28 + 1).toString().padStart(2, '0')}"
            )
        }
    }

    override suspend fun search(query: String, filters: CatalogFilters, page: Int): TitlePage {
        val q = query.trim()
        val matches = all.filter { title ->
            q.isEmpty() || title.name.contains(q, ignoreCase = true) ||
                title.castIds.any { DemoData.person(it)?.name?.contains(q, ignoreCase = true) == true }
        }
        return TitlePage(applyFilters(matches, filters), page = 1, totalPages = 1)
    }

    override suspend fun discover(filters: CatalogFilters, page: Int): TitlePage =
        TitlePage(applyFilters(released, filters), page = 1, totalPages = 1)

    override suspend fun searchPeople(query: String): List<Person> {
        val q = query.trim()
        if (q.isEmpty()) return emptyList()
        return (DemoData.actors + DemoData.directors).filter { it.name.contains(q, ignoreCase = true) }
    }

    override suspend fun popularActors(): List<Person> = DemoData.actors
    override suspend fun popularDirectors(): List<Person> = DemoData.directors
    override suspend fun providers(): List<Provider> = demoProviders
    override suspend fun onboardingTitles(): List<Title> = released.sortedByDescending { it.popularity }

    private fun applyFilters(list: List<Title>, f: CatalogFilters): List<Title> {
        val genreSet = f.genreId?.let { Genres.expand(listOf(it)) }
        val filtered = list.filter { t ->
            (f.type == null || t.type == f.type) &&
                (genreSet == null || t.genreIds.any { it in genreSet }) &&
                (f.language == null || t.language == f.language) &&
                (f.country == null || f.country in t.countries) &&
                (f.yearFrom == null || (t.year ?: 0) >= f.yearFrom) &&
                (f.yearTo == null || (t.year ?: 9999) <= f.yearTo) &&
                (f.minRating == null || t.rating >= f.minRating) &&
                (f.maxRuntime == null || (t.runtimeMinutes ?: 0) <= f.maxRuntime) &&
                (f.providerId == null || (t.id % 2).toInt() + 1 == f.providerId)
        }
        return when (f.sort) {
            SortOrder.POPULARITY -> filtered.sortedByDescending { it.popularity }
            SortOrder.RATING -> filtered.sortedByDescending { it.rating }
            SortOrder.NEWEST -> filtered.sortedByDescending { it.year ?: 0 }
        }
    }
}
