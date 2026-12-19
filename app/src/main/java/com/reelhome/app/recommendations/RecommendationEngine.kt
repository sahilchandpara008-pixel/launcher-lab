package com.reelhome.app.recommendations

import com.reelhome.app.core.model.Genres
import com.reelhome.app.core.model.Languages
import com.reelhome.app.core.model.Title
import com.reelhome.app.data.library.UserSignals
import com.reelhome.app.data.preferences.TasteProfile
import com.reelhome.app.data.preferences.StepIds
import kotlin.math.ln

/** A title with its score and the main reason it was picked. */
data class Recommendation(val title: Title, val score: Double, val reason: String)

/**
 * Scores candidates against the taste profile with the agreed weights:
 * genres 25%, languages 20%, actors 15%, favourite titles 15%, mood 10%,
 * era 5%, runtime 5%, popularity 5%. Every component is normalised to 0..1
 * before weighting. When the person gave no answer for a component it scores
 * a neutral 0.5, so silence doesn't push titles up or down.
 */
object RecommendationEngine {

    const val W_GENRE = 0.25
    const val W_LANGUAGE = 0.20
    const val W_ACTORS = 0.15
    const val W_FAVOURITES = 0.15
    const val W_MOOD = 0.10
    const val W_ERA = 0.05
    const val W_RUNTIME = 0.05
    const val W_POPULARITY = 0.05

    private const val NEUTRAL = 0.5

    val MOOD_GENRES: Map<String, Set<Int>> = mapOf(
        "laugh" to setOf(35, 10751, 16),
        "cry" to setOf(18, 10749),
        "exciting" to setOf(28, 12, 53, 10759),
        "relaxing" to setOf(35, 10751, 16, 10749),
        "mystery" to setOf(9648, 80, 53),
        "inspiring" to setOf(36, 99, 18),
        "scare" to setOf(27, 53)
    )

    /** Era option id -> inclusive year range. */
    val ERA_RANGES: Map<String, IntRange> = mapOf(
        "before_1980" to 1900..1979,
        "1980s" to 1980..1989,
        "1990s" to 1990..1999,
        "2000s" to 2000..2009,
        "2010s" to 2010..2019,
        "2020s" to 2020..2029,
        "latest" to 2024..2100
    )

    val DURATION_RANGES: Map<String, IntRange> = mapOf(
        "under_90" to 0..89,
        "90_120" to 90..120,
        "120_150" to 121..150,
        "over_150" to 151..1000
    )

    fun rank(
        candidates: List<Title>,
        profile: TasteProfile,
        signals: UserSignals,
        recentlyShown: Set<String> = emptySet(),
        limit: Int = 20
    ): List<Recommendation> {
        val excluded = (signals.watched + signals.disliked).map { it.key }.toSet()
        val pool = candidates.distinctBy { it.key }.filter { it.key !in excluded }
        if (pool.isEmpty()) return emptyList()

        val maxPopularity = pool.maxOf { it.popularity }.coerceAtLeast(1.0)

        // Learned signals sharpen the stated profile.
        val likedGenres = (signals.liked + signals.watchlist).flatMap { it.genreIds }.toSet()
        val dislikedGenres = signals.disliked.flatMap { it.genreIds }.groupingBy { it }.eachCount()
        val viewedGenres = signals.viewed.flatMap { it.genreIds }.groupingBy { it }.eachCount()

        val scored = pool.map { title ->
            val parts = components(title, profile, maxPopularity)
            var score = parts.weighted()
            if (title.directorIds.any { it in profile.directorIds }) score += .06
            if (title.countries.any { it in profile.countries }) score += .035
            if (16 in title.genreIds) {
                val key = if (title.language == "ja") StepIds.ANIME else StepIds.ANIMATION
                score += when (profile.get(key).firstOrNull()) {
                    "love" -> .08
                    "no" -> -.10
                    else -> 0.0
                }
            }
            if (10764 in title.genreIds) {
                score += when (profile.get(StepIds.REALITY).firstOrNull()) {
                    "love" -> .08
                    "no" -> -.10
                    else -> 0.0
                }
            }
            if ("always" in profile.get(StepIds.RATINGS) && title.rating >= 7.5) score += .04
            if ("family" in profile.get(StepIds.CONTENT) && 10751 in title.genreIds) score += .05
            if ("short" in profile.get(StepIds.WATCH_KIND) && (title.runtimeMinutes ?: 100) < 100) score += .04

            if (title.genreIds.any { it in likedGenres }) score += 0.05
            val dislikeHits = title.genreIds.sumOf { dislikedGenres[it] ?: 0 }
            score -= (dislikeHits * 0.02).coerceAtMost(0.10)
            val viewHits = title.genreIds.sumOf { viewedGenres[it] ?: 0 }
            score += (viewHits * 0.005).coerceAtMost(0.03)
            if (title.key in recentlyShown) score -= 0.08   // avoid repeating the same picks

            Recommendation(title, score, reasonFor(title, parts, profile))
        }
        return scored.sortedByDescending { it.score }.take(limit)
    }

    data class Components(
        val genre: Double,
        val language: Double,
        val actors: Double,
        val favourites: Double,
        val mood: Double,
        val era: Double,
        val runtime: Double,
        val popularity: Double
    ) {
        fun weighted(): Double =
            genre * W_GENRE + language * W_LANGUAGE + actors * W_ACTORS + favourites * W_FAVOURITES +
                mood * W_MOOD + era * W_ERA + runtime * W_RUNTIME + popularity * W_POPULARITY
    }

    fun components(title: Title, profile: TasteProfile, maxPopularity: Double): Components {
        val wantedGenres = Genres.expand(profile.genreIds)
        val genre = if (wantedGenres.isEmpty()) NEUTRAL else {
            val hits = title.genreIds.count { it in wantedGenres }
            (hits.toDouble() / minOf(title.genreIds.size.coerceAtLeast(1), 2)).coerceIn(0.0, 1.0)
        }

        val languages = profile.languages.filter { it != "other" }
        val language = when {
            languages.isEmpty() -> NEUTRAL
            title.language in languages -> 1.0
            "other" in profile.languages && Languages.all.none { it.code == title.language } -> 1.0
            else -> 0.0
        }

        val actorIds = profile.actorIds.toSet()
        val actors = when {
            actorIds.isEmpty() -> NEUTRAL
            title.castIds.isEmpty() -> NEUTRAL * 0.6 // cast unknown for list items
            title.castIds.any { it in actorIds } -> 1.0
            else -> 0.0
        }

        val favourites = if (profile.favouriteTitles.isEmpty()) NEUTRAL else {
            profile.favouriteTitles.maxOf { fav -> similarity(title, fav) }
        }

        val moodGenres = profile.moods.flatMap { MOOD_GENRES[it].orEmpty() }.toSet()
        val mood = when {
            moodGenres.isEmpty() -> NEUTRAL
            title.genreIds.any { it in moodGenres } -> 1.0
            else -> 0.0
        }

        val ranges = profile.eras.mapNotNull { ERA_RANGES[it] }
        val year = title.year
        val era = when {
            ranges.isEmpty() -> NEUTRAL
            year == null -> NEUTRAL
            ranges.any { year in it } -> 1.0
            else -> 0.0
        }

        val durationRange = profile.duration?.let { DURATION_RANGES[it] }
        val runtimeMinutes = title.runtimeMinutes
        val runtime = when {
            durationRange == null -> NEUTRAL
            runtimeMinutes == null -> NEUTRAL
            runtimeMinutes in durationRange -> 1.0
            else -> 0.0
        }

        val popularity = (ln(1 + title.popularity) / ln(1 + maxPopularity)).coerceIn(0.0, 1.0)

        return Components(genre, language, actors, favourites, mood, era, runtime, popularity)
    }

    /** 0..1 likeness: shared genres (Jaccard) plus a bonus for the same language. */
    fun similarity(a: Title, b: Title): Double {
        if (a.key == b.key) return 0.0
        val ga = a.genreIds.toSet()
        val gb = b.genreIds.toSet()
        val union = (ga + gb).size
        val jaccard = if (union == 0) 0.0 else (ga intersect gb).size.toDouble() / union
        val sameLanguage = if (a.language.isNotEmpty() && a.language == b.language) 0.3 else 0.0
        val sharedCast = if (a.castIds.any { it in b.castIds }) 0.2 else 0.0
        return (jaccard * 0.7 + sameLanguage + sharedCast).coerceIn(0.0, 1.0)
    }

    private fun reasonFor(title: Title, parts: Components, profile: TasteProfile): String {
        val contributions = listOf(
            "genre" to parts.genre * W_GENRE,
            "language" to parts.language * W_LANGUAGE,
            "actors" to parts.actors * W_ACTORS,
            "favourites" to parts.favourites * W_FAVOURITES,
            "mood" to parts.mood * W_MOOD
        ).filter { (name, value) ->
            // Only explain with things the person actually told us.
            value > 0 && when (name) {
                "genre" -> profile.genreIds.isNotEmpty() && parts.genre >= 0.5
                "language" -> profile.languages.isNotEmpty() && parts.language == 1.0
                "actors" -> profile.actorIds.isNotEmpty() && parts.actors == 1.0
                "favourites" -> profile.favouriteTitles.isNotEmpty() && parts.favourites >= 0.4
                "mood" -> profile.moods.isNotEmpty() && parts.mood == 1.0
                else -> false
            }
        }
        return when (contributions.maxByOrNull { it.second }?.first) {
            "genre" -> {
                val wanted = Genres.expand(profile.genreIds)
                val match = title.genreIds.firstOrNull { it in wanted }
                "Because you like ${Genres.name(match ?: profile.genreIds.first()).lowercase()} ${if (title.type.path == "tv") "shows" else "movies"}"
            }
            "language" -> "Popular in your preferred languages"
            "actors" -> "Featuring your favourite actors"
            "favourites" -> "Similar to titles you love"
            "mood" -> "Matches your mood"
            else -> "Trending right now"
        }
    }
}
