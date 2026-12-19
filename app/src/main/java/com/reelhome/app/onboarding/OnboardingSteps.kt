package com.reelhome.app.onboarding

import com.reelhome.app.core.model.Countries
import com.reelhome.app.core.model.Genres
import com.reelhome.app.core.model.Languages
import com.reelhome.app.data.preferences.StepIds

enum class StepKind {
    POSTER_GRID, PERSON_GRID, COMPARISON, ILLUSTRATED_GRID, OPTIONS,
    LANGUAGE_GRID, COUNTRY_GRID, NOTIFICATIONS, DECADES, TAGS
}

data class StepOption(
    val id: String,
    val label: String,
    val sub: String? = null,
    val emoji: String? = null,
    val art: Int? = null
)

data class OnboardingStep(
    val id: String,
    val chapter: Int,
    val question: String,
    val supporting: String,
    val kind: StepKind,
    val options: List<StepOption> = emptyList(),
    val min: Int = 1,
    val max: Int = Int.MAX_VALUE,
    val inQuick: Boolean = false,
    val source: String? = null
) {
    val single: Boolean get() = max == 1
}

object OnboardingSteps {
    val chapterNames = listOf("Your favourites", "Your world", "Your style", "Your routine")
    fun chapter(id: String): Int = full.firstOrNull { it.id == id }?.chapter ?: 0

    val full = listOf(
        OnboardingStep(StepIds.MOVIES, 0, "Tap the movies & shows you love",
            "Pick at least 2. Your home fills up with more like them.",
            StepKind.POSTER_GRID, min = 2, inQuick = true),
        OnboardingStep(StepIds.ACTORS, 0, "Who do you love on screen?",
            "Tap at least 2 stars. They get their own rail on your home screen.",
            StepKind.PERSON_GRID, min = 2, source = "actors"),
        OnboardingStep(StepIds.COMPARE_1, 0, "Friday night. One ticket.",
            "Which one are you seeing? Tap it.", StepKind.COMPARISON, max = 1),
        OnboardingStep(StepIds.GENRES, 0, "What gets you hooked?",
            "Tap at least 2 genres. These shape your first rails.", StepKind.ILLUSTRATED_GRID,
            Genres.all.sortedBy { listOf(28, 35, 18).indexOf(it.movieId).let { rank -> if (rank < 0) 3 else rank } }.mapIndexed { i, g ->
                StepOption(g.movieId.toString(), g.name, art = listOf(13, 2, 3, 6, 14, 5, 4, 18, 10, 25, 8, 1, 28, 35, 32, 27)[i % 16])
            }, min = 2, inQuick = true),
        OnboardingStep(StepIds.COMPARE_2, 0, "Last seat. One movie.",
            "Only one gets your ticket.", StepKind.COMPARISON, max = 1),
        OnboardingStep(StepIds.FORMAT, 0, "Films, series, or both?",
            "Pick what fills your home screen.", StepKind.OPTIONS, listOf(
                StepOption("movies", "Movies", "One story in one sitting", art = 13),
                StepOption("series", "TV shows", "One more episode", art = 23),
                StepOption("both", "Both", "A mix of films and shows", art = 36)
            ), max = 1, inQuick = true),
        OnboardingStep(StepIds.DIRECTORS, 0, "Pick directors you follow",
            "Choose at least 2. We keep a rail of their work on your home screen.",
            StepKind.PERSON_GRID, min = 2, source = "directors"),
        OnboardingStep(StepIds.MORE_TITLES, 0, "One series. All weekend.",
            "Which are you bingeing? No wrong answers.", StepKind.COMPARISON, max = 1),
        OnboardingStep(StepIds.LANGUAGES, 1, "Which languages do you watch in?",
            "Pick at least 2. We surface titles in their original language.", StepKind.LANGUAGE_GRID,
            Languages.all.map { StepOption(it.code, it.english, sub = it.native) }, min = 2, inQuick = true),
        OnboardingStep(StepIds.COUNTRIES, 1, "Which country are you watching from?",
            "Pick one. We tailor your home screen, actors, directors and picks to it.", StepKind.COUNTRY_GRID,
            Countries.all.map { StepOption(it.code, it.name, emoji = it.flag) }, max = 1),
        OnboardingStep(StepIds.MOOD, 1, "What are you usually in the mood for?",
            "Pick all that apply.", StepKind.ILLUSTRATED_GRID, listOf(
                StepOption("laugh", "A good laugh", "Comedy and fun", art = 2),
                StepOption("exciting", "Edge of my seat", "Thrillers and action", art = 1),
                StepOption("cry", "A good cry", "Moving, emotional stories", art = 3),
                StepOption("mystery", "Something to think about", "Smart, twisty stories", art = 5),
                StepOption("relaxing", "Just relax", "Easy, cosy watching", art = 7),
                StepOption("scare", "A proper scare", "Horror and suspense", art = 14)
            ), min = 1, inQuick = true),
        OnboardingStep(StepIds.STORIES, 1, "What kind of stories pull you in?",
            "Pick all that apply.", StepKind.ILLUSTRATED_GRID, listOf(
                StepOption("true", "True stories", "Based on real events", art = 27),
                StepOption("modern", "Everyday life", "People like us", art = 9),
                StepOption("fantasy", "Fantasy worlds", "Magic, myths and legends", art = 25),
                StepOption("futuristic", "The future", "Science and space", art = 10),
                StepOption("historical", "The past", "Period and historical drama", art = 32)
            ), min = 1),
        OnboardingStep(StepIds.COMPLEXITY, 1, "How do you like a story to move?",
            "We will match the pace you enjoy.", StepKind.OPTIONS, listOf(
                StepOption("fast", "Fast and gripping", "Straight into the action", art = 6),
                StepOption("balanced", "Balanced", "A steady build with payoff", art = 22),
                StepOption("slow", "Slow burn", "Take time, build tension", art = 11),
                StepOption("none", "Depends on the story", "Show me everything", art = 4)
            ), max = 1),
        OnboardingStep(StepIds.ENDINGS, 1, "Your favourite kind of ending?",
            "No spoilers, promise.", StepKind.ILLUSTRATED_GRID, listOf(
                StepOption("happy", "Happy endings", "Leave me smiling", art = 12),
                StepOption("unexpected", "A big twist", "Never saw it coming", art = 17),
                StepOption("open", "Open endings", "Leave me wondering", art = 8),
                StepOption("emotional", "Bittersweet", "A little happy, a little sad", art = 16),
                StepOption("none", "No preference", "Anything goes", art = 36)
            ), max = 1),
        OnboardingStep(StepIds.DURATION, 1, "How long do you like to watch?",
            "We will find titles that fit your time.", StepKind.OPTIONS, listOf(
                StepOption("under_90", "Quick watches", "Under 90 minutes or short episodes", art = 21),
                StepOption("90_120", "A regular film", "About 90 minutes to 2 hours", art = 15),
                StepOption("120_150", "The longer the better", "Epics and binge-worthy series", art = 13),
                StepOption("none", "Depends on the day", "Any length works", art = 35)
            ), max = 1),
        OnboardingStep(StepIds.ERA, 1, "Any era you keep coming back to?",
            "Pick at least 2. Each adds a “best of” rail to your home screen.", StepKind.DECADES, listOf(
                StepOption("2020s", "2020s", "2020 – 2029", art = 33),
                StepOption("2010s", "2010s", "2010 – 2019", art = 27),
                StepOption("2000s", "2000s", "2000 – 2009", art = 26),
                StepOption("1990s", "1990s", "1990 – 1999", art = 24),
                StepOption("1980s", "1980s", "1980 – 1989", art = 25),
                StepOption("before_1980", "Classic", "Before 1980", art = 32)
            ), min = 2),
        OnboardingStep(StepIds.RELEASES, 1, "New releases or classics?",
            "We will balance old and new for you.", StepKind.OPTIONS, listOf(
                StepOption("new", "The latest", "Fresh releases first", art = 34),
                StepOption("both", "A mix of both", "New hits and old favourites", art = 12),
                StepOption("old", "Classics", "Timeless films and shows", art = 24)
            ), max = 1),
        OnboardingStep(StepIds.WATCH_KIND, 1, "What kind of watch are you after?",
            "Pick at least 2 moods for us to keep an eye out for.", StepKind.TAGS, listOf(
                StepOption("big", "Blockbusters", "Big, loud and widely seen"),
                StepOption("hidden", "Hidden Gems", "Loved by few, deserved by many"),
                StepOption("critics", "Critically Acclaimed", "The ones critics agree on"),
                StepOption("trends", "Trending", "What everyone is watching now"),
                StepOption("awards", "Award Winners", "Prize picks and festival favourites"),
                StepOption("comfort", "Comfort watches", "Tried and true favourites"),
                StepOption("family", "Family", "Fun for every age"),
                StepOption("short", "Short & Fast", "Under 100 minutes, no filler")
            ), min = 2),
        OnboardingStep(StepIds.CONTENT, 2, "What suits your watching?",
            "We use ratings to help you find a fit.", StepKind.OPTIONS, listOf(
                StepOption("family", "Family-friendly", "Safe for all ages", art = 35),
                StepOption("teens", "Teens and up", "A little more edge", art = 21),
                StepOption("mature", "Mature", "Grown-up stories", art = 20),
                StepOption("any", "Anything goes", "Show me everything", art = 2)
            ), max = 1, inQuick = true),
        OnboardingStep(StepIds.ANIMATION, 2, "How about animated films?",
            "Cartoons, CGI and stop-motion.", StepKind.OPTIONS, listOf(
                StepOption("love", "Love them", "Animation is brilliant", art = 35),
                StepOption("sometimes", "Now and then", "When it looks good", art = 18),
                StepOption("kids", "With the kids", "Family movie nights", art = 25),
                StepOption("no", "Not really", "Live action for me", art = 4)
            ), max = 1),
        OnboardingStep(StepIds.ANIME, 2, "Are you into anime?",
            "Series and films from Japan.", StepKind.OPTIONS, listOf(
                StepOption("love", "Big fan", "I watch it all the time", art = 19),
                StepOption("sometimes", "Casual viewer", "The popular ones", art = 18),
                StepOption("curious", "Curious", "Happy to try some", art = 35),
                StepOption("no", "Not for me", "Skip it", art = 1)
            ), max = 1),
        OnboardingStep(StepIds.REALITY, 2, "Reality shows and competitions?",
            "Cooking, singing, talent and more.", StepKind.OPTIONS, listOf(
                StepOption("love", "Guilty pleasure", "Hooked every time", art = 36),
                StepOption("sometimes", "Sometimes", "If it looks good", art = 25),
                StepOption("no", "Not my thing", "Scripted only", art = 3)
            ), max = 1),
        OnboardingStep(StepIds.INTERNATIONAL, 2, "Titles from other countries?",
            "K-dramas, Spanish thrillers and more.", StepKind.OPTIONS, listOf(
                StepOption("love", "Love them", "Great stories from everywhere", art = 16),
                StepOption("sometimes", "Sometimes", "The big hits", art = 20),
                StepOption("dub", "Only dubbed", "In my language, please", art = 17),
                StepOption("no", "Rarely", "Mostly local films", art = 26)
            ), max = 1),
        OnboardingStep(StepIds.AUDIO, 2, "Subtitles or dubbed?",
            "How you like titles from other languages.", StepKind.OPTIONS, listOf(
                StepOption("subs", "Original with subtitles", "Hear the real voices", art = 15),
                StepOption("dub", "Dubbed in my language", "Listen, no reading", art = 9),
                StepOption("original", "Original, no subtitles", "I follow it as it is", art = 16),
                StepOption("none", "No preference", "Whatever works")
            ), max = 1),
        OnboardingStep(StepIds.CHARACTERS, 2, "Which characters do you root for?",
            "Pick all that apply.", StepKind.ILLUSTRATED_GRID, listOf(
                StepOption("heroes", "Heroes", "Saving the day", art = 6),
                StepOption("anti", "Antiheroes", "Playing by their own rules", art = 20),
                StepOption("villains", "Great villains", "The bad guys steal the show", art = 5),
                StepOption("underdogs", "Underdogs", "Against all odds", art = 34),
                StepOption("detectives", "Detectives", "Solving the case", art = 1),
                StepOption("cast", "Big ensembles", "A whole cast to love", art = 2)
            ), min = 1),
        OnboardingStep(StepIds.SETTINGS, 2, "Where do you like stories set?",
            "Pick all that apply.", StepKind.ILLUSTRATED_GRID, listOf(
                StepOption("cities", "Big cities", "Busy streets and skylines", art = 22),
                StepOption("towns", "Small towns", "Everyone knows everyone", art = 26),
                StepOption("space", "Outer space", "Ships, planets and stars", art = 10),
                StepOption("fantasy", "Fantasy realms", "Kingdoms and dragons", art = 32),
                StepOption("past", "Another era", "Days gone by", art = 24),
                StepOption("school", "School and college", "Growing up", art = 21)
            ), min = 1),
        OnboardingStep(StepIds.THEMES, 2, "Which themes move you?",
            "Pick all that apply.", StepKind.ILLUSTRATED_GRID, listOf(
                StepOption("love", "Love", "Romance and relationships", art = 7),
                StepOption("friends", "Friendship", "Bonds that last", art = 9),
                StepOption("revenge", "Revenge", "Settling the score", art = 30),
                StepOption("survival", "Survival", "Making it through", art = 13),
                StepOption("family", "Family", "Ties that bind", art = 2),
                StepOption("power", "Power", "Rising to the top", art = 22)
            ), min = 1),
        OnboardingStep(StepIds.EPISODE_LENGTH, 2, "Ideal episode length?",
            "Short bites or full hours.", StepKind.OPTIONS, listOf(
                StepOption("under_30", "Under 30 minutes", "Quick and easy", art = 21),
                StepOption("40_60", "About 45 minutes", "The classic episode", art = 23),
                StepOption("over_60", "An hour or more", "Like a mini movie", art = 17),
                StepOption("none", "No preference", "Any length works")
            ), max = 1),
        OnboardingStep(StepIds.HABITS, 2, "How do you watch a series?",
            "Binge it or take it slow.", StepKind.OPTIONS, listOf(
                StepOption("binge", "Whole season at once", "One more episode…", art = 23),
                StepOption("few", "A few episodes", "Two or three at a time", art = 29),
                StepOption("daily", "One at a time", "Make it last", art = 3),
                StepOption("occasional", "Depends on the show", "Mood decides", art = 2)
            ), max = 1),
        OnboardingStep(StepIds.REWATCH, 2, "Do you rewatch favourites?",
            "Comfort watches count.", StepKind.OPTIONS, listOf(
                StepOption("often", "All the time", "Comfort watches forever", art = 4),
                StepOption("sometimes", "Sometimes", "The really good ones", art = 18),
                StepOption("rarely", "Rarely", "Always something new", art = 11)
            ), max = 1),
        OnboardingStep(StepIds.COMPANY, 3, "Who do you usually watch with?",
            "Pick all that apply.", StepKind.ILLUSTRATED_GRID, listOf(
                StepOption("alone", "Just me", "My own picks, my own pace", art = 15),
                StepOption("partner", "My partner", "Movie nights together", art = 12),
                StepOption("family", "Family", "Something for everyone", art = 2),
                StepOption("friends", "Friends", "Group picks", art = 21)
            ), min = 1),
        OnboardingStep(StepIds.WATCH_TIME, 3, "When do you usually watch?",
            "Pick all that apply.", StepKind.ILLUSTRATED_GRID, listOf(
                StepOption("morning", "Mornings", "Before the day starts", art = 6),
                StepOption("commute", "On the go", "Commutes and breaks", art = 9),
                StepOption("evening", "Evenings", "After work or school", art = 24),
                StepOption("late_night", "Late nights", "One more episode…", art = 7),
                StepOption("weekend", "Weekends", "Long sessions", art = 25),
                StepOption("flexible", "Depends on the day", "Whenever I can", art = 10)
            ), min = 1),
        OnboardingStep(StepIds.DISCOVERY, 3, "How do you find something to watch?",
            "Pick all that apply.", StepKind.ILLUSTRATED_GRID, listOf(
                StepOption("trailers", "Trailers", "A great trailer sells it", art = 13),
                StepOption("friends", "Friends and family", "Word of mouth", art = 9),
                StepOption("social", "Social media", "Trending right now", art = 21),
                StepOption("reviews", "Reviews and ratings", "I check the scores", art = 3),
                StepOption("browse", "Just browsing", "Whatever catches my eye", art = 12),
                StepOption("recommendations", "Recommendations", "Picked for me", art = 4)
            ), min = 1),
        OnboardingStep(StepIds.RATINGS, 3, "Do ratings affect your picks?",
            "Scores from critics and viewers.", StepKind.OPTIONS, listOf(
                StepOption("always", "Always check", "Only the well-rated ones", art = 11),
                StepOption("sometimes", "Sometimes", "For a second opinion", art = 34),
                StepOption("never", "Never", "I decide for myself", art = 6)
            ), max = 1),
        OnboardingStep(StepIds.WATCHLIST, 3, "Do you keep a watchlist?",
            "Titles saved for later.", StepKind.OPTIONS, listOf(
                StepOption("always", "A long one", "Always adding more", art = 15),
                StepOption("sometimes", "A few saved", "Just the must-sees", art = 9),
                StepOption("never", "No list", "I pick in the moment", art = 1)
            ), max = 1),
        OnboardingStep(StepIds.RELEASE_TIME, 3, "How soon do you watch new releases?",
            "We will time new release picks for you.", StepKind.OPTIONS, listOf(
                StepOption("day", "On day one", "First in line", art = 19),
                StepOption("week", "Within a week", "After the first reviews", art = 25),
                StepOption("later", "Once the buzz settles", "When everyone has seen it", art = 22),
                StepOption("any", "Whenever", "No rush", art = 7)
            ), max = 1),
        OnboardingStep(StepIds.NOTIFICATIONS, 3, "What should we tell you about?",
            "Pick at least 2. You can change these any time.", StepKind.NOTIFICATIONS, listOf(
                StepOption("new_releases", "New releases"),
                StepOption("trending", "Trending titles"),
                StepOption("new_episodes", "New episodes of shows you follow"),
                StepOption("personalized", "Personalised recommendations")
            ), min = 2, inQuick = true),
    )

    val quick = full.filter { it.inQuick }

    fun forMode(mode: String): List<OnboardingStep> = if (mode == MODE_QUICK) quick else full

    /** Human label for a stored answer, used on the taste profile screen. */
    fun labelFor(stepId: String, optionId: String): String =
        full.firstOrNull { it.id == stepId }?.options?.firstOrNull { it.id == optionId }?.label ?: optionId

    const val MODE_FULL = "full"
    const val MODE_QUICK = "quick"
}
