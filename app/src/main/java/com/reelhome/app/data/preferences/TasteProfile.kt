package com.reelhome.app.data.preferences

import com.reelhome.app.core.model.Title
import kotlinx.serialization.Serializable

/**
 * Everything the person told the onboarding quiz. [answers] maps a step id to
 * the option ids picked on that step; [favouriteTitles] keeps snapshots of
 * titles chosen on poster and comparison screens for recommendations.
 */
@Serializable
data class TasteProfile(
    val answers: Map<String, List<String>> = emptyMap(),
    val favouriteTitles: List<Title> = emptyList(),
    val personNames: Map<String, String> = emptyMap(),
    val updatedAt: Long = 0
) {
    fun get(stepId: String): List<String> = answers[stepId].orEmpty()

    val genreIds: List<Int> get() = get(StepIds.GENRES).mapNotNull { it.toIntOrNull() }
    val languages: List<String> get() = get(StepIds.LANGUAGES)
    val countries: List<String> get() = get(StepIds.COUNTRIES)
    val actorIds: List<Long> get() = get(StepIds.ACTORS).mapNotNull { it.toLongOrNull() }
    val directorIds: List<Long> get() = get(StepIds.DIRECTORS).mapNotNull { it.toLongOrNull() }
    val moods: List<String> get() = get(StepIds.MOOD)
    val eras: List<String> get() = get(StepIds.ERA)
    val duration: String? get() = get(StepIds.DURATION).firstOrNull()
    val notificationTopics: List<String> get() = get(StepIds.NOTIFICATIONS)
    val isEmpty: Boolean get() = answers.values.all { it.isEmpty() } && favouriteTitles.isEmpty()
}

/** Step ids shared by the quiz, the profile screen and the recommendation engine. */
object StepIds {
    const val MOVIES = "favourite_movies"
    const val ACTORS = "favourite_actors"
    const val COMPARE_1 = "comparison_1"
    const val GENRES = "genres"
    const val COMPARE_2 = "comparison_2"
    const val FORMAT = "content_format"
    const val DIRECTORS = "favourite_directors"
    const val MORE_TITLES = "more_titles"
    const val LANGUAGES = "languages"
    const val COUNTRIES = "countries"
    const val MOOD = "mood"
    const val STORIES = "stories"
    const val COMPLEXITY = "complexity"
    const val ENDINGS = "endings"
    const val DURATION = "duration"
    const val ERA = "era"
    const val INTENSITY = "intensity"
    const val EPISODE_LENGTH = "episode_length"
    const val HABITS = "habits"
    const val REWATCH = "rewatch"
    const val WEEKLY_HOURS = "weekly_hours"
    const val WATCH_TIME = "watch_time"
    const val DISCOVERY = "discovery"
    const val TRAILERS = "trailers"
    const val WATCHLIST = "watchlist_habit"
    const val COMPANY = "company"
    const val NOTIFICATIONS = "notifications"
    const val RELEASES = "releases"
    const val WATCH_KIND = "watch_kind"
    const val CONTENT = "content"
    const val ANIMATION = "animation"
    const val ANIME = "anime"
    const val REALITY = "reality"
    const val INTERNATIONAL = "international"
    const val AUDIO = "audio"
    const val CHARACTERS = "characters"
    const val SETTINGS = "settings"
    const val THEMES = "themes"
    const val RATINGS = "ratings"
    const val RELEASE_TIME = "release_time"
    const val PROFILE = "taste_profile"
}
