package com.reelhome.app.discovery

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.reelhome.app.core.model.FeedSection
import com.reelhome.app.core.model.Title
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

    private var sections: Map<FeedSection, List<Title>> = emptyMap()

    init {
        load()
    }

    fun load() {
        _state.update { it.copy(loading = true, error = null) }
        viewModelScope.launch {
            val results = catalog.supportedSections.map { section ->
                async { section to runCatching { catalog.section(section) } }
            }.awaitAll()
            val loaded = results.mapNotNull { (section, result) ->
                result.getOrNull()?.takeIf { it.isNotEmpty() }?.let { section to it }
            }.toMap()
            sections = loaded
            if (loaded.isEmpty()) {
                val message = results.firstNotNullOfOrNull { it.second.exceptionOrNull()?.message }
                _state.update { it.copy(loading = false, error = message ?: "Couldn't load movies. Check your connection.") }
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
        viewModelScope.launch {
            val profile = preferences.currentTasteProfile()
            val signals = library.signals()
            val shown = library.recentlyShown()
            val candidates = sections.filterKeys { it != FeedSection.UPCOMING }.values.flatten()
            val picks = RecommendationEngine.rank(candidates, profile, signals, shown, limit = 20)
            library.markShown(picks.take(10).map { it.title.key })
            val row = FeedRow(
                key = "recommended",
                label = "Recommended for you",
                titles = picks.map { it.title },
                reasons = picks.associate { it.title.key to it.reason }
            )
            _state.update { it.copy(rows = buildRows(sections, row)) }
        }
    }

    private fun buildRows(loaded: Map<FeedSection, List<Title>>, recommended: FeedRow?): List<FeedRow> {
        val ordered = FeedSection.entries.mapNotNull { section ->
            loaded[section]?.let { FeedRow(section.name, section.label, it) }
        }
        return if (recommended == null || recommended.titles.isEmpty()) ordered
        else listOf(ordered.first(), recommended) + ordered.drop(1)
    }
}
