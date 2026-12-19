package com.reelhome.app.core.model

/** The 16 genres used in onboarding, with TMDB movie and TV genre ids. */
data class GenreInfo(
    val movieId: Int,
    val tvIds: List<Int>,
    val name: String,
    val emoji: String
)

object Genres {
    val all: List<GenreInfo> = listOf(
        GenreInfo(28, listOf(10759), "Action", "💥"),
        GenreInfo(12, listOf(10759), "Adventure", "🧭"),
        GenreInfo(35, listOf(35), "Comedy", "😂"),
        GenreInfo(18, listOf(18), "Drama", "🎭"),
        GenreInfo(27, emptyList(), "Horror", "👻"),
        GenreInfo(53, listOf(80, 9648), "Thriller", "🔪"),
        GenreInfo(10749, emptyList(), "Romance", "💕"),
        GenreInfo(16, listOf(16), "Animation", "🎨"),
        GenreInfo(878, listOf(10765), "Science Fiction", "🚀"),
        GenreInfo(14, listOf(10765), "Fantasy", "🐉"),
        GenreInfo(9648, listOf(9648), "Mystery", "🕵️"),
        GenreInfo(80, listOf(80), "Crime", "🚔"),
        GenreInfo(99, listOf(99), "Documentary", "🎥"),
        GenreInfo(10751, listOf(10751, 10762), "Family", "👨‍👩‍👧"),
        GenreInfo(36, emptyList(), "History", "🏛️"),
        GenreInfo(10752, listOf(10768), "War", "🎖️")
    )

    private val extraNames = mapOf(
        10759 to "Action & Adventure",
        10765 to "Sci-Fi & Fantasy",
        10768 to "War & Politics",
        10762 to "Kids",
        10402 to "Music",
        10770 to "TV Movie",
        10763 to "News",
        10764 to "Reality",
        10766 to "Soap",
        10767 to "Talk",
        37 to "Western"
    )

    fun name(id: Int): String =
        all.firstOrNull { it.movieId == id }?.name ?: extraNames[id] ?: "Other"

    /** Expands a chosen movie genre to the matching TV genres too. */
    fun expand(movieGenreIds: Collection<Int>): Set<Int> =
        movieGenreIds.flatMap { id ->
            val info = all.firstOrNull { it.movieId == id }
            listOf(id) + (info?.tvIds ?: emptyList())
        }.toSet()
}

/** Languages for onboarding and filters: ISO 639-1 code, English name, native script. */
data class LanguageInfo(val code: String, val english: String, val native: String)

object Languages {
    val all: List<LanguageInfo> = listOf(
        LanguageInfo("hi", "Hindi", "हिन्दी"),
        LanguageInfo("ta", "Tamil", "தமிழ்"),
        LanguageInfo("te", "Telugu", "తెలుగు"),
        LanguageInfo("ml", "Malayalam", "മലയാളം"),
        LanguageInfo("kn", "Kannada", "ಕನ್ನಡ"),
        LanguageInfo("mr", "Marathi", "मराठी"),
        LanguageInfo("bn", "Bengali", "বাংলা"),
        LanguageInfo("pa", "Punjabi", "ਪੰਜਾਬੀ"),
        LanguageInfo("en", "English", "English"),
        LanguageInfo("gu", "Gujarati", "ગુજરાતી"),
        LanguageInfo("ko", "Korean", "한국어"),
        LanguageInfo("ja", "Japanese", "日本語"),
        LanguageInfo("es", "Spanish", "Español"),
        LanguageInfo("fr", "French", "Français"),
        LanguageInfo("de", "German", "Deutsch"),
        LanguageInfo("zh", "Mandarin", "普通话"),
        LanguageInfo("ar", "Arabic", "العربية"),
        LanguageInfo("it", "Italian", "Italiano"),
        LanguageInfo("ru", "Russian", "Русский"),
        LanguageInfo("pt", "Portuguese", "Português"),
        LanguageInfo("other", "Other languages", "🌐")
    )

    fun name(code: String): String = all.firstOrNull { it.code == code }?.english ?: code.uppercase()
}

data class CountryInfo(val code: String, val name: String, val flag: String)

object Countries {
    val all: List<CountryInfo> = listOf(
        CountryInfo("IN", "India", "🇮🇳"),
        CountryInfo("US", "United States", "🇺🇸"),
        CountryInfo("GB", "United Kingdom", "🇬🇧"),
        CountryInfo("KR", "South Korea", "🇰🇷"),
        CountryInfo("JP", "Japan", "🇯🇵"),
        CountryInfo("FR", "France", "🇫🇷"),
        CountryInfo("DE", "Germany", "🇩🇪"),
        CountryInfo("ES", "Spain", "🇪🇸"),
        CountryInfo("IT", "Italy", "🇮🇹"),
        CountryInfo("CN", "China", "🇨🇳"),
        CountryInfo("TR", "Turkey", "🇹🇷"),
        CountryInfo("BR", "Brazil", "🇧🇷"),
        CountryInfo("TH", "Thailand", "🇹🇭"),
        CountryInfo("RU", "Russia", "🇷🇺"),
        CountryInfo("MX", "Mexico", "🇲🇽"),
        CountryInfo("AU", "Australia", "🇦🇺"),
        CountryInfo("CA", "Canada", "🇨🇦"),
        CountryInfo("OTHER", "Other countries", "🌍")
    )

    fun name(code: String): String = all.firstOrNull { it.code == code }?.name ?: code
}
