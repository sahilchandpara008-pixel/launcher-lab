package com.reelhome.app.data.catalog

import com.reelhome.app.core.model.MediaType
import com.reelhome.app.core.model.Person
import com.reelhome.app.core.model.Title

/**
 * Original sample content for demo mode (no TMDB key). Every title, person and
 * synopsis here is invented, so the app runs without any third-party data.
 */
internal object DemoData {

    val actors: List<Person> = listOf(
        Person(1001, "Aarav Mehra", "Actor"),
        Person(1002, "Kavya Iyer", "Actor"),
        Person(1003, "Rohan Kapoor", "Actor"),
        Person(1004, "Meera Nair", "Actor"),
        Person(1005, "Vikram Rao", "Actor"),
        Person(1006, "Ananya Sen", "Actor"),
        Person(1007, "Daniel Brooks", "Actor"),
        Person(1008, "Sofia Marin", "Actor"),
        Person(1009, "Jae-won Park", "Actor"),
        Person(1010, "Hana Mori", "Actor"),
        Person(1011, "Ishaan Gill", "Actor"),
        Person(1012, "Tara Joshi", "Actor"),
        Person(1013, "Leo Hart", "Actor"),
        Person(1014, "Priya Varma", "Actor"),
        Person(1015, "Karthik Reddy", "Actor"),
        Person(1016, "Nisha Patel", "Actor"),
        Person(1017, "Min-seo Choi", "Actor"),
        Person(1018, "Elena Duarte", "Actor")
    ).mapIndexed { i, p -> p.copy(photoUrl = "file:///android_asset/reel/person${i + 1}.webp") }

    val directors: List<Person> = listOf(
        Person(2001, "Sameer Khanna", "Director"),
        Person(2002, "Lakshmi Menon", "Director"),
        Person(2003, "Arjun Bhatt", "Director"),
        Person(2004, "Grace Holloway", "Director"),
        Person(2005, "Seo-yeon Lim", "Director"),
        Person(2006, "Ravi Shankar Das", "Director"),
        Person(2007, "Marco Bellini", "Director"),
        Person(2008, "Aditi Rao", "Director")
    ).mapIndexed { i, p -> p.copy(photoUrl = "file:///android_asset/reel/person${i + 19}.webp") }

    private var nextPalette = 0

    private fun title(
        id: Long,
        name: String,
        year: Int,
        language: String,
        genres: List<Int>,
        rating: Double,
        overview: String,
        type: MediaType = MediaType.MOVIE,
        runtime: Int? = 125,
        country: String = "IN",
        cast: List<Long> = emptyList(),
        director: Long? = null,
        popularity: Double = 50.0,
        short: Boolean = false
    ) = Title(
        id = id,
        posterUrl = "file:///android_asset/reel/poster$id.webp",
        type = type,
        name = name,
        year = year,
        overview = overview,
        rating = rating,
        voteCount = (rating * 120).toInt(),
        popularity = popularity,
        genreIds = genres,
        language = language,
        countries = listOf(country),
        runtimeMinutes = runtime,
        castIds = cast,
        directorIds = listOfNotNull(director),
        isShortDrama = short,
        demoPalette = nextPalette++ % 8
    )

    val titles: List<Title> = listOf(
        // Hindi
        title(1, "Monsoon Express", 2025, "hi", listOf(28, 53), 7.6,
            "A railway inspector has one night to stop a heist planned aboard the fastest train in the country.",
            cast = listOf(1001, 1002), director = 2001, popularity = 95.0),
        title(2, "Chai & Chaos", 2024, "hi", listOf(35, 10751), 7.1,
            "Three cousins inherit a crumbling tea stall and a family feud that refuses to die.",
            runtime = 118, cast = listOf(1003, 1012), director = 2003, popularity = 80.0),
        title(3, "The Last Platform", 2023, "hi", listOf(18), 8.2,
            "An ageing station master and a runaway girl change each other's lives over one winter.",
            runtime = 142, cast = listOf(1004, 1011), director = 2008, popularity = 70.0),
        title(4, "Kites Over Kutch", 2026, "hi", listOf(10749, 18), 7.4,
            "Rival kite makers fall for each other during the festival that could ruin them both.",
            runtime = 131, cast = listOf(1006, 1003), director = 2001, popularity = 88.0),
        title(5, "Shadow Ledger", 2025, "hi", listOf(80, 53), 7.9,
            "An honest accountant discovers the books he keeps belong to the city's most feared family.",
            runtime = 149, cast = listOf(1001, 1016), director = 2003, popularity = 76.0),
        // South Indian
        title(6, "Kaatru Veli", 2024, "ta", listOf(28, 12), 7.8,
            "A forest ranger tracks poachers across the Western Ghats with an unlikely partner.",
            runtime = 156, cast = listOf(1015, 1014), director = 2006, popularity = 90.0),
        title(7, "Godavari Nights", 2025, "te", listOf(18, 10749), 7.3,
            "Two families, one river and a wedding nobody agreed to.",
            runtime = 161, cast = listOf(1015, 1002), director = 2006, popularity = 84.0),
        title(8, "Backwater Signal", 2023, "ml", listOf(9648, 53), 8.4,
            "A small-town radio host receives calls predicting crimes before they happen.",
            runtime = 128, cast = listOf(1014, 1005), director = 2002, popularity = 72.0),
        title(9, "Mysuru Diaries", 2022, "kn", listOf(35, 18), 7.0,
            "A retired professor turns his house into a hostel for exam-season chaos.",
            runtime = 122, cast = listOf(1005, 1012), director = 2002, popularity = 55.0),
        // English
        title(10, "Orbit Nine", 2025, "en", listOf(878, 12), 7.7,
            "The crew of a mining station must decide who gets the last seat home.",
            runtime = 138, country = "US", cast = listOf(1007, 1008), director = 2004, popularity = 98.0),
        title(11, "The Quiet Harbour", 2024, "en", listOf(18, 9648), 7.5,
            "A lighthouse keeper's diary reveals a decades-old disappearance.",
            runtime = 112, country = "GB", cast = listOf(1013, 1008), director = 2004, popularity = 66.0),
        title(12, "Paper Crowns", 2023, "en", listOf(35, 10749), 6.9,
            "Two rival wedding planners are hired for the same wedding.",
            runtime = 104, country = "US", cast = listOf(1007, 1018), director = 2007, popularity = 60.0),
        title(13, "Iron Meridian", 2026, "en", listOf(28, 878), 7.2,
            "A disgraced pilot is recalled for one impossible mission at the edge of the atmosphere.",
            runtime = 147, country = "US", cast = listOf(1013, 1007), director = 2004, popularity = 99.0),
        title(14, "Hollow Pines", 2024, "en", listOf(27, 53), 6.8,
            "A family's dream cabin hides a door that wasn't there yesterday.",
            runtime = 96, country = "US", cast = listOf(1018), director = 2007, popularity = 64.0),
        title(15, "Letters From Lisbon", 2021, "pt", listOf(10749, 18), 7.6,
            "A translator falls in love with the author of the letters she's paid to translate.",
            runtime = 116, country = "PT", cast = listOf(1008), director = 2007, popularity = 40.0),
        // Korean / Japanese / Spanish
        title(16, "Seoul After Rain", 2025, "ko", listOf(18, 10749), 8.1,
            "A webtoon artist and a café owner keep meeting on the same rainy corner.",
            type = MediaType.TV, runtime = 60, country = "KR", cast = listOf(1009, 1017), director = 2005, popularity = 93.0),
        title(17, "The Seventh Floor", 2024, "ko", listOf(80, 9648), 8.3,
            "A detective investigates an apartment block where every resident has an alibi.",
            type = MediaType.TV, runtime = 65, country = "KR", cast = listOf(1009, 1017), director = 2005, popularity = 87.0),
        title(18, "Lantern Spirits", 2023, "ja", listOf(16, 14), 8.5,
            "A girl who can see lantern spirits must guide them home before the festival ends.",
            runtime = 101, country = "JP", cast = listOf(1010), popularity = 89.0),
        title(19, "Blade of Kagura", 2025, "ja", listOf(16, 28), 8.0,
            "A young swordsmith forges a blade that remembers every battle it has fought.",
            type = MediaType.TV, runtime = 24, country = "JP", cast = listOf(1010), popularity = 91.0),
        title(20, "Sol de Medianoche", 2024, "es", listOf(53, 80), 7.4,
            "A night-shift taxi driver becomes the only witness to a city-wide conspiracy.",
            runtime = 119, country = "ES", cast = listOf(1018, 1008), director = 2007, popularity = 58.0),
        // Indian web series
        title(21, "Campus 404", 2025, "hi", listOf(35, 18), 7.8,
            "Engineering students build an app that accidentally exposes their whole college.",
            type = MediaType.TV, runtime = 35, cast = listOf(1011, 1016), director = 2008, popularity = 86.0),
        title(22, "Dalal Street Diaries", 2024, "hi", listOf(18, 80), 8.0,
            "A young trader rises fast on Mumbai's stock exchange, and falls faster.",
            type = MediaType.TV, runtime = 45, cast = listOf(1001, 1006), director = 2003, popularity = 82.0),
        title(23, "Chennai Code", 2023, "ta", listOf(53, 9648), 7.6,
            "A cyber-crime unit races a hacker who leaves riddles in Tamil poetry.",
            type = MediaType.TV, runtime = 48, cast = listOf(1015, 1014), director = 2006, popularity = 74.0),
        // Classics and earlier eras
        title(24, "Dusk Over Benaras", 1994, "hi", listOf(18, 10749), 8.6,
            "A boatman and a musician's daughter share one summer on the ghats.",
            runtime = 152, cast = listOf(1004, 1005), director = 2001, popularity = 45.0),
        title(25, "Midnight Circus", 1987, "en", listOf(14, 10751), 7.9,
            "A travelling circus only appears to children who have lost something important.",
            runtime = 99, country = "GB", cast = listOf(1013), director = 2004, popularity = 35.0),
        title(26, "The Long Monsoon", 2008, "ml", listOf(18, 36), 8.2,
            "Three generations of a fishing family weather a century of change.",
            runtime = 165, cast = listOf(1014), director = 2002, popularity = 42.0),
        title(27, "Frontline 1971", 2016, "hi", listOf(10752, 36), 8.0,
            "A field nurse keeps a battalion alive in the final weeks of a war.",
            runtime = 158, cast = listOf(1002, 1011), director = 2008, popularity = 61.0),
        title(28, "Wild Ganga", 2019, "hi", listOf(99), 8.4,
            "A year following the river from glacier to sea.",
            runtime = 88, cast = emptyList(), director = 2003, popularity = 38.0),
        // Short dramas (vertical, short episodes)
        title(29, "Contract Bride", 2026, "hi", listOf(10749, 18), 7.2,
            "A CEO needs a fake wife for 30 days. She needs the money. Neither expected this.",
            type = MediaType.TV, runtime = 2, cast = listOf(1006, 1003), popularity = 97.0, short = true),
        title(30, "Revenge Heiress", 2026, "hi", listOf(18, 53), 7.0,
            "Thrown out of her family, she returns five years later to buy their company.",
            type = MediaType.TV, runtime = 2, cast = listOf(1012, 1001), popularity = 94.0, short = true),
        title(31, "Secret Billionaire Son", 2025, "hi", listOf(18, 35), 6.9,
            "The quiet delivery boy everyone mocks owns the building they work in.",
            type = MediaType.TV, runtime = 2, cast = listOf(1011), popularity = 92.0, short = true),
        // Upcoming (future dates relative to demo)
        title(32, "Kingdom of Salt", 2027, "hi", listOf(12, 36), 0.0,
            "Coming soon: an epic about the salt marches, told through a forgotten courier.",
            runtime = 170, cast = listOf(1001, 1004), director = 2001, popularity = 85.0),
        title(33, "Neon Tide", 2027, "en", listOf(878, 53), 0.0,
            "Coming soon: a coastal city where the sea glows the night before every disaster.",
            runtime = 128, country = "US", cast = listOf(1007), director = 2004, popularity = 83.0),
        title(34, "Thunder Village", 2027, "te", listOf(28, 35), 0.0,
            "Coming soon: a village cricket team takes on a corporate giant.",
            runtime = 150, cast = listOf(1015), director = 2006, popularity = 81.0),
        title(35, "Little Rocket", 2024, "en", listOf(16, 10751), 7.3,
            "A toy rocket sets off to find the boy who lost it.",
            runtime = 92, country = "US", popularity = 68.0),
        title(36, "Garba Nights", 2025, "gu", listOf(35, 10749), 7.1,
            "Nine nights of Navratri, one dance partner, and a very nosy aunty.",
            runtime = 124, cast = listOf(1016, 1011), director = 2008, popularity = 63.0)
    )

    const val CURRENT_YEAR = 2026

    fun byKey(key: String): Title? = titles.firstOrNull { it.key == key }
    fun person(id: Long): Person? = (actors + directors).firstOrNull { it.id == id }
}
