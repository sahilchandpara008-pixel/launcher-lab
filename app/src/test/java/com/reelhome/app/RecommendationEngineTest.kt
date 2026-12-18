package com.reelhome.app

import com.reelhome.app.core.model.MediaType
import com.reelhome.app.core.model.Title
import com.reelhome.app.data.library.UserSignals
import com.reelhome.app.data.preferences.StepIds
import com.reelhome.app.data.preferences.TasteProfile
import com.reelhome.app.recommendations.RecommendationEngine
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RecommendationEngineTest {

    private fun title(id: Long, genres: List<Int>, language: String, year: Int = 2024, popularity: Double = 50.0, runtime: Int? = 120) =
        Title(id = id, type = MediaType.MOVIE, name = "T$id", year = year, genreIds = genres, language = language,
            popularity = popularity, runtimeMinutes = runtime)

    @Test
    fun weightsAddUpToOne() {
        val sum = RecommendationEngine.W_GENRE + RecommendationEngine.W_LANGUAGE + RecommendationEngine.W_ACTORS +
            RecommendationEngine.W_FAVOURITES + RecommendationEngine.W_MOOD + RecommendationEngine.W_ERA +
            RecommendationEngine.W_RUNTIME + RecommendationEngine.W_POPULARITY
        assertEquals(1.0, sum, 1e-9)
    }

    @Test
    fun preferredGenreAndLanguageRankFirst() {
        val action = title(1, listOf(28), "hi")
        val romance = title(2, listOf(10749), "en")
        val profile = TasteProfile(answers = mapOf(StepIds.GENRES to listOf("28"), StepIds.LANGUAGES to listOf("hi")))
        val ranked = RecommendationEngine.rank(listOf(romance, action), profile, UserSignals())
        assertEquals(1L, ranked.first().title.id)
        assertTrue(ranked.first().reason.startsWith("Because you like"))
    }

    @Test
    fun watchedAndDislikedAreExcluded() {
        val a = title(1, listOf(28), "hi")
        val b = title(2, listOf(28), "hi")
        val c = title(3, listOf(28), "hi")
        val ranked = RecommendationEngine.rank(listOf(a, b, c), TasteProfile(), UserSignals(watched = listOf(a), disliked = listOf(b)))
        assertEquals(listOf(3L), ranked.map { it.title.id })
    }

    @Test
    fun componentsAreNormalised() {
        val t = title(1, listOf(28, 12), "ta", year = 1995, popularity = 900.0, runtime = 200)
        val profile = TasteProfile(answers = mapOf(
            StepIds.GENRES to listOf("28"), StepIds.LANGUAGES to listOf("ta"), StepIds.MOOD to listOf("exciting"),
            StepIds.ERA to listOf("1990s"), StepIds.DURATION to listOf("over_150")))
        val c = RecommendationEngine.components(t, profile, maxPopularity = 1000.0)
        listOf(c.genre, c.language, c.actors, c.favourites, c.mood, c.era, c.runtime, c.popularity).forEach {
            assertTrue("component $it out of range", it in 0.0..1.0)
        }
        assertEquals(1.0, c.era, 0.0)
        assertEquals(1.0, c.runtime, 0.0)
    }

    @Test
    fun recentlyShownIsDeprioritised() {
        val a = title(1, listOf(28), "hi")
        val b = title(2, listOf(28), "hi")
        val ranked = RecommendationEngine.rank(listOf(a, b), TasteProfile(), UserSignals(), recentlyShown = setOf(a.key))
        assertEquals(2L, ranked.first().title.id)
        assertFalse(ranked.isEmpty())
    }
}
