package com.reelhome.app.onboarding

import com.reelhome.app.core.model.Countries
import com.reelhome.app.core.model.Genres
import com.reelhome.app.core.model.Languages
import com.reelhome.app.data.preferences.StepIds

enum class StepKind {
    POSTER_GRID,      // titles from the catalogue, 3 columns
    PERSON_GRID,      // circular portraits, 3 columns
    COMPARISON,       // two posters, pick one, several rounds
    ILLUSTRATED_GRID, // emoji cards, 2 columns
    OPTIONS,          // list of choices
    LANGUAGE_GRID,    // native script + English, 3 columns
    COUNTRY_GRID,     // flags, rounded cards
    NOTIFICATIONS     // choices that also need Android's permission
}

data class StepOption(
    val id: String,
    val label: String,
    val sub: String? = null,
    val emoji: String? = null
)

/** One quiz page. Everything the engine needs to render and validate it. */
data class OnboardingStep(
    val id: String,
    val section: String,
    val question: String,
    val supporting: String,
    val kind: StepKind,
    val options: List<StepOption> = emptyList(),
    val min: Int = 0,
    val max: Int = Int.MAX_VALUE,
    val inQuick: Boolean = false,
    /** For dynamic people grids: which list to load. */
    val source: String? = null
) {
    val single: Boolean get() = max == 1
}

object OnboardingSteps {

    const val COMPARISON_ROUNDS = 3

    private fun opts(vararg pairs: Pair<String, String>) = pairs.map { StepOption(it.first, it.second) }
    private fun emojiOpts(vararg items: Triple<String, String, String>) =
        items.map { StepOption(it.first, it.second, emoji = it.third) }

    /** Screens 1-27. Screen 28, the taste profile, is the summary shown afterwards. */
    val full: List<OnboardingStep> = listOf(
        OnboardingStep(StepIds.MOVIES, "Your taste", "Pick movies you love",
            "Choose at least 3. The more you pick, the better your picks get.",
            StepKind.POSTER_GRID, min = 3, inQuick = true),
        OnboardingStep(StepIds.ACTORS, "Your taste", "Who do you love watching?",
            "Select any actors you enjoy.", StepKind.PERSON_GRID, source = "actors"),
        OnboardingStep(StepIds.COMPARE_1, "This or that", "Which would you rather watch?",
            "Go with your gut. $COMPARISON_ROUNDS quick rounds.", StepKind.COMPARISON),
        OnboardingStep(StepIds.GENRES, "Your taste", "Favourite genres",
            "Pick at least 2.", StepKind.ILLUSTRATED_GRID,
            options = Genres.all.map { StepOption(it.movieId.toString(), it.name, emoji = it.emoji) },
            min = 2, inQuick = true),
        OnboardingStep(StepIds.COMPARE_2, "This or that", "One more round: which one?",
            "Picked from the genres you chose.", StepKind.COMPARISON),
        OnboardingStep(StepIds.FORMAT, "Your taste", "What do you like to watch?",
            "Choose one.", StepKind.ILLUSTRATED_GRID,
            options = emojiOpts(
                Triple("movies", "Movies", "🎬"), Triple("series", "Web series", "📺"),
                Triple("both", "Both", "🍿"), Triple("short_dramas", "Short dramas", "📱")
            ), min = 1, max = 1, inQuick = true),
        OnboardingStep(StepIds.DIRECTORS, "Your taste", "Favourite directors",
            "Optional. Select any you follow.", StepKind.PERSON_GRID, source = "directors"),
        OnboardingStep(StepIds.MORE_TITLES, "Your taste", "A few more you might love",
            "Based on your answers so far. Pick any you've enjoyed.", StepKind.POSTER_GRID),
        OnboardingStep(StepIds.LANGUAGES, "Languages", "Which languages do you watch in?",
            "Pick at least 1.", StepKind.LANGUAGE_GRID,
            options = Languages.all.map { StepOption(it.code, it.english, sub = it.native) },
            min = 1, inQuick = true),
        OnboardingStep(StepIds.COUNTRIES, "Languages", "Films from which countries?",
            "Optional.", StepKind.COUNTRY_GRID,
            options = Countries.all.map { StepOption(it.code, it.name, emoji = it.flag) }),
        OnboardingStep(StepIds.MOOD, "Mood", "What are you usually in the mood for?",
            "Pick any.", StepKind.OPTIONS,
            options = emojiOpts(
                Triple("laugh", "A good laugh", "😂"), Triple("cry", "A good cry", "😢"),
                Triple("exciting", "Something exciting", "⚡"), Triple("relaxing", "Something relaxing", "🛋️"),
                Triple("mystery", "A mystery", "🔍"), Triple("inspiring", "Something inspiring", "✨")
            ), min = 1, inQuick = true),
        OnboardingStep(StepIds.STORIES, "Stories", "What kind of stories?", "Pick any.", StepKind.OPTIONS,
            options = opts(
                "true" to "True stories", "fantasy" to "Fantasy worlds", "historical" to "Historical stories",
                "modern" to "Modern life", "futuristic" to "Futuristic stories", "supernatural" to "Supernatural stories"
            )),
        OnboardingStep(StepIds.COMPLEXITY, "Stories", "How do you like your plots?", "Choose one.", StepKind.OPTIONS,
            options = opts("simple" to "Simple stories", "complex" to "Complex stories",
                "twists" to "Unexpected twists", "none" to "No preference"), max = 1),
        OnboardingStep(StepIds.ENDINGS, "Stories", "Favourite kind of ending?", "Pick any.", StepKind.OPTIONS,
            options = opts("happy" to "Happy endings", "emotional" to "Emotional endings",
                "unexpected" to "Unexpected endings", "open" to "Open endings")),
        OnboardingStep(StepIds.DURATION, "Viewing", "Preferred movie length?", "Choose one.", StepKind.OPTIONS,
            options = opts("under_90" to "Under 90 minutes", "90_120" to "90 to 120 minutes",
                "120_150" to "120 to 150 minutes", "over_150" to "Above 150 minutes", "none" to "No preference"),
            max = 1),
        OnboardingStep(StepIds.ERA, "Viewing", "Favourite release era?", "Pick any.", StepKind.OPTIONS,
            options = opts("before_1980" to "Before 1980", "1980s" to "1980s", "1990s" to "1990s",
                "2000s" to "2000s", "2010s" to "2010s", "2020s" to "2020s", "latest" to "Latest releases")),
        OnboardingStep(StepIds.INTENSITY, "Mood", "How intense do you like it?", "Choose one.", StepKind.ILLUSTRATED_GRID,
            options = emojiOpts(
                Triple("light", "Light and easy", "🙂"), Triple("balanced", "Balanced", "😌"),
                Triple("intense", "Intense", "😮"), Triple("edge", "Edge of my seat", "😱")
            ), max = 1),
        OnboardingStep(StepIds.EPISODE_LENGTH, "Series", "Preferred episode length?", "Choose one.", StepKind.OPTIONS,
            options = opts("under_20" to "Under 20 minutes", "20_40" to "20 to 40 minutes",
                "40_60" to "40 to 60 minutes", "over_60" to "Over 60 minutes", "none" to "No preference"), max = 1),
        OnboardingStep(StepIds.HABITS, "Habits", "How do you watch series?", "Choose one.", StepKind.OPTIONS,
            options = opts("binge" to "Binge watching", "daily" to "One episode daily",
                "weekend" to "Weekend watching", "occasional" to "Occasional watching"), max = 1),
        OnboardingStep(StepIds.REWATCH, "Habits", "Do you rewatch favourites?", "Choose one.", StepKind.OPTIONS,
            options = opts("often" to "Frequently", "sometimes" to "Sometimes", "rarely" to "Rarely", "never" to "Never"),
            max = 1),
        OnboardingStep(StepIds.WEEKLY_HOURS, "Habits", "How much do you watch each week?", "Choose one.", StepKind.OPTIONS,
            options = opts("under_2" to "Under 2 hours", "2_5" to "2 to 5 hours", "5_10" to "5 to 10 hours",
                "over_10" to "Over 10 hours"), max = 1),
        OnboardingStep(StepIds.WATCH_TIME, "Habits", "When do you usually watch?", "Choose one.", StepKind.OPTIONS,
            options = opts("morning" to "Morning", "afternoon" to "Afternoon", "evening" to "Evening",
                "late_night" to "Late night", "flexible" to "Flexible"), max = 1),
        OnboardingStep(StepIds.DISCOVERY, "Discovery", "How do you find new things to watch?", "Pick any.", StepKind.OPTIONS,
            options = opts("friends" to "Friends", "social" to "Social media", "trailers" to "Trailers",
                "charts" to "Trending charts", "recommendations" to "Recommendations", "reviews" to "Reviews")),
        OnboardingStep(StepIds.TRAILERS, "Discovery", "Trailers?", "Choose one.", StepKind.OPTIONS,
            options = opts("always" to "Always watch trailers", "sometimes" to "Sometimes",
                "avoid" to "Prefer to avoid spoilers"), max = 1),
        OnboardingStep(StepIds.WATCHLIST, "Discovery", "Do you keep a watchlist?", "Choose one.", StepKind.OPTIONS,
            options = opts("always" to "Always maintain a watchlist", "sometimes" to "Sometimes save movies",
                "never" to "Never use a watchlist"), max = 1),
        OnboardingStep(StepIds.COMPANY, "Habits", "Who do you usually watch with?", "Pick any.", StepKind.OPTIONS,
            options = opts("alone" to "Alone", "friends" to "Friends", "family" to "Family", "partner" to "Partner")),
        OnboardingStep(StepIds.NOTIFICATIONS, "Alerts", "Want a heads-up?",
            "Optional. We only ask Android for notification permission if you pick something here.",
            StepKind.NOTIFICATIONS,
            options = opts("new_releases" to "New releases", "trending" to "Trending titles",
                "new_episodes" to "New episodes", "actors" to "Favourite actors",
                "personalized" to "Personalized recommendations"),
            inQuick = true)
    )

    val quick: List<OnboardingStep> = full.filter { it.inQuick }

    fun forMode(mode: String): List<OnboardingStep> = if (mode == MODE_QUICK) quick else full

    /** Human label for a stored answer, used on the taste profile screen. */
    fun labelFor(stepId: String, optionId: String): String =
        full.firstOrNull { it.id == stepId }?.options?.firstOrNull { it.id == optionId }?.label ?: optionId

    const val MODE_FULL = "full"
    const val MODE_QUICK = "quick"
}
