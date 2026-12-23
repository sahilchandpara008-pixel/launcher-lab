package com.reelhome.app.discovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reelhome.app.core.model.FeedSection
import com.reelhome.app.core.model.Title
import com.reelhome.app.core.model.MediaType
import com.reelhome.app.data.preferences.StepIds
import com.reelhome.app.data.catalog.CatalogRepository
import com.reelhome.app.data.library.LibraryRepository
import com.reelhome.app.data.preferences.UserPreferencesRepository
import com.reelhome.app.monetization.AdPolicy
import com.reelhome.app.monetization.AdsManager
import com.reelhome.app.recommendations.RecommendationEngine
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class FeedRow(
    val key: String,
    val label: String,
    val titles: List<Title>,
    val reasons: Map<String, String> = emptyMap()
)

data class HomeFeedState(
    val loading: Boolean = true,
    val error: String? = null,
    val featured: List<Title> = emptyList(),
    val rows: List<FeedRow> = emptyList(),
    val isDemo: Boolean = false
)

@HiltViewModel
class HomeFeedViewModel @Inject constructor(
    private val catalog: CatalogRepository,
    private val library: LibraryRepository,
    private val preferences: UserPreferencesRepository,
    ads: AdsManager
) : ViewModel() {

    private val _state = MutableStateFlow(HomeFeedState(isDemo = catalog.isDemo))
    val state: StateFlow<HomeFeedState> = _state.asStateFlow()

    val recentlyViewed: StateFlow<List<Title>> = library.recentlyViewed()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val adsAllowed: StateFlow<Boolean> = ads.adsAllowed
    val adPolicy: StateFlow<AdPolicy> = ads.policy

    private var loadJob: kotlinx.coroutines.Job? = null
    private var rankingJob: kotlinx.coroutines.Job? = null
    private var sections: Map<FeedSection, List<Title>> = emptyMap()

    init {
        load()
    }

    fun load() {
        if (loadJob?.isActive == true) return
        rankingJob?.cancel()
        _state.update { it.copy(loading = true, error = null) }
        loadJob = viewModelScope.launch {
            val results = catalog.supportedSections.map { section ->
                async { section to runCatching { catalog.section(section) } }
            }.awaitAll()
            val loaded = results.mapNotNull { (section, result) ->
                result.getOrNull()?.takeIf { it.isNotEmpty() }?.let { section to it }
            }.toMap()
            sections = loaded
            if (loaded.isEmpty()) {
                _state.update { it.copy(loading = false, error = "Couldn’t refresh your picks. Check your connection and try again.") }
                return@launch
            }
            val featured = (loaded[FeedSection.TRENDING_TODAY] ?: loaded.values.first())
                .filter { it.backdropUrl != null || it.isDemo }
                .take(6)
            _state.update { it.copy(loading = false, featured = featured, rows = buildRows(loaded, recommended = null)) }
            refreshRecommendations()
        }
    }

    /** Re-ranks picks with the latest likes, watchlist and quiz answers. */
    fun refreshRecommendations() {
        if (sections.isEmpty()) return
        rankingJob?.cancel()
        rankingJob = viewModelScope.launch {
            val profile = preferences.currentTasteProfile()
            val signals = library.signals()
            val shown = library.recentlyShown()
            val format = profile.get(StepIds.FORMAT).firstOrNull()
            val preferred = when (format) {
                "movies" -> MediaType.MOVIE
                "series" -> MediaType.TV
                else -> null
            }
            val candidates = sections.filterKeys { it != FeedSection.UPCOMING }.values.flatten()
            val ranked = RecommendationEngine.rank(candidates, profile, signals, shown, limit = candidates.size)
            val picks = ranked.sortedByDescending { preferred != null && it.title.type == preferred }.take(20)
            library.markShown(picks.take(10).map { it.title.key })
            val row = FeedRow(
                key = "recommended",
                label = "Recommended for you",
                titles = picks.map { it.title },
                reasons = picks.associate { it.title.key to it.reason }
            )
            val hero = picks.map { it.title }.filter { it.isDemo || it.backdropUrl != null }.take(6)
            val personal = buildList {
                if (row.titles.isNotEmpty()) add(row)
                val titles = ranked.map { it.title }
                fun rail(key: String, title: String, filter: (Title) -> Boolean) {
                    val matches = titles.filter(filter).take(12)
                    if (matches.isNotEmpty()) add(FeedRow(key, title, matches))
                }
                profile.actorIds.take(4).forEach { id ->
                    profile.personNames[id.toString()]?.let { name ->
                        rail("actor_$id", "Starring $name") { id in it.castIds }
                    }
                }
                profile.directorIds.take(3).forEach { id ->
                    profile.personNames[id.toString()]?.let { name ->
                        rail("director_$id", "Directed by $name") { id in it.directorIds }
                    }
                }
                profile.eras.forEach { era ->
                    val range = RecommendationEngine.ERA_RANGES[era] ?: return@forEach
                    val label = if (era == "before_1980") "Classics before 1980" else "Best of the $era"
                    rail("era_$era", label) { (it.year ?: 0) in range }
                }
            }
            _state.update { it.copy(rows = personal + buildRows(sections, null), featured = hero.ifEmpty { it.featured }) }
        }
    }

    private fun buildRows(loaded: Map<FeedSection, List<Title>>, recommended: FeedRow?): List<FeedRow> {
        if (loaded.isEmpty()) return emptyList()
        val ordered = FeedSection.entries.mapNotNull { section ->
            loaded[section]?.let { FeedRow(section.name, section.label, it) }
        }
        return if (recommended == null || recommended.titles.isEmpty()) ordered
        else listOf(recommended) + ordered
    }
}
