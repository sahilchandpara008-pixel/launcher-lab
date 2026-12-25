package com.reelhome.app.search


import com.reelhome.app.analytics.Action as CampaignAction
import com.reelhome.app.analytics.Campaign

import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.reelhome.app.designsystem.theme.*
import com.reelhome.app.designsystem.components.*
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.TabRowDefaults.tabIndicatorOffset
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewModelScope
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.cachedIn
import androidx.paging.compose.collectAsLazyPagingItems
import com.reelhome.app.core.model.CatalogFilters
import com.reelhome.app.core.model.MediaType
import com.reelhome.app.core.model.Person
import com.reelhome.app.core.model.Provider
import com.reelhome.app.core.model.Title
import com.reelhome.app.data.catalog.CatalogRepository
import com.reelhome.app.data.library.LibraryRepository
import com.reelhome.app.designsystem.components.DemoBanner
import com.reelhome.app.designsystem.components.PersonAvatar
import com.reelhome.app.designsystem.theme.CineAccent
import com.reelhome.app.designsystem.theme.CineBackground
import com.reelhome.app.designsystem.theme.CineCard
import com.reelhome.app.designsystem.theme.CineTextPrimary
import com.reelhome.app.designsystem.theme.CineTextSecondary
import com.reelhome.app.discovery.pagedTitles
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class SearchTab(val label: String) { ALL("All"), MOVIES("Movies"), SERIES("Series"), PEOPLE("People") }

@OptIn(FlowPreview::class, ExperimentalCoroutinesApi::class)
@HiltViewModel
class SearchViewModel @Inject constructor(
    private val catalog: CatalogRepository,
    val ads: com.reelhome.app.monetization.AdsManager,
    private val library: LibraryRepository
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _tab = MutableStateFlow(SearchTab.ALL)
    val tab: StateFlow<SearchTab> = _tab.asStateFlow()

    private val _filters = MutableStateFlow(CatalogFilters())
    val filters: StateFlow<CatalogFilters> = _filters.asStateFlow()

    private val _providers = MutableStateFlow<List<Provider>>(emptyList())
    val providers: StateFlow<List<Provider>> = _providers.asStateFlow()

    val history: StateFlow<List<String>> = library.searchHistory
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val isDemo = catalog.isDemo

    data class PeopleResult(
        val query: String = "",
        val items: List<Person> = emptyList(),
        val failed: Boolean = false
    )
    private val peopleRetry = MutableStateFlow(0)
    fun retryPeople() { peopleRetry.value++ }

    private val debouncedQuery = _query.debounce(350).distinctUntilChanged()

    val titleResults: Flow<PagingData<Title>> = combine(debouncedQuery, _tab, _filters) { q, tab, f ->
        Triple(q, tab, f)
    }.flatMapLatest { (q, tab, f) ->
        if (tab == SearchTab.PEOPLE) return@flatMapLatest kotlinx.coroutines.flow.flowOf(PagingData.empty<Title>())
        val type = when (tab) {
            SearchTab.MOVIES -> MediaType.MOVIE
            SearchTab.SERIES -> MediaType.TV
            else -> f.type
        }
        val filters = f.copy(type = type)
        Pager(PagingConfig(pageSize = 20, enablePlaceholders = false)) {
            CatalogPagingSource { page -> catalog.search(q, filters, page) }
        }.flow
    }.cachedIn(viewModelScope)

    val people = combine(debouncedQuery, _tab, peopleRetry) { q, tab, _ ->
        if (tab == SearchTab.PEOPLE) q.trim() else ""
    }.mapLatest { q ->
        if (q.isEmpty()) return@mapLatest PeopleResult()
        try {
            PeopleResult(q, catalog.searchPeople(q).distinctBy { it.id })
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (_: Exception) {
            PeopleResult(q, failed = true)
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), PeopleResult())

    init {
        // One collector per ViewModel, independent of paging or recomposition.
        viewModelScope.launch {
            debouncedQuery.collect { if (it.isNotBlank()) Campaign.record(CampaignAction.SEARCH) }
        }
        viewModelScope.launch { _providers.value = runCatching { catalog.providers() }.getOrDefault(emptyList()) }
    }

    fun setQuery(value: String) { _query.value = value }
    fun setTab(value: SearchTab) { _tab.value = value }
    fun setFilters(value: CatalogFilters) {
        if (_filters.value != value) Campaign.record(CampaignAction.FILTER)
        _filters.value = value
    }
    fun submit() { viewModelScope.launch { library.addSearch(_query.value) } }
    fun removeHistory(q: String) { viewModelScope.launch { library.removeSearch(q) } }
}

@Composable
fun SearchScreen(
    onOpenTitle: (Title) -> Unit,
    viewModel: SearchViewModel = hiltViewModel()
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val adsAllowed by viewModel.ads.adsAllowed.collectAsStateWithLifecycle()
    val policy by viewModel.ads.policy.collectAsStateWithLifecycle()
    val tab by viewModel.tab.collectAsStateWithLifecycle()
    val filters by viewModel.filters.collectAsStateWithLifecycle()
    val providers by viewModel.providers.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val people by viewModel.people.collectAsStateWithLifecycle()
    val items = viewModel.titleResults.collectAsLazyPagingItems()
    var showFilters by rememberSaveable { mutableStateOf(false) }

    val open: (Title) -> Unit = { title ->
        viewModel.submit()
        onOpenTitle(title)
    }

    Column(Modifier.fillMaxSize().statusBarsPadding()) {
        PageHeading("Search", Modifier.padding(horizontal = 18.dp),
            if (viewModel.isDemo) "Preview" else null)
        OutlinedTextField(
            value = query,
            onValueChange = viewModel::setQuery,
            placeholder = { Text("Movies, series, people", maxLines = 1, overflow = TextOverflow.Ellipsis) },
            leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
            trailingIcon = {
                Row {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.setQuery("") }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear")
                        }
                    }
                    IconButton(onClick = { showFilters = !showFilters }) {
                        Icon(Icons.Rounded.Tune, contentDescription = "Filters", tint = if (showFilters || !filters.isEmpty) CineAccent else CineTextSecondary)
                    }
                }
            },
            singleLine = true,
            shape = MaterialTheme.shapes.medium,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
            keyboardActions = KeyboardActions(onSearch = { viewModel.submit() }),
            colors = OutlinedTextFieldDefaults.colors(
                focusedBorderColor = CineAccent,
                unfocusedBorderColor = CineOutline,
                focusedContainerColor = CineCard,
                unfocusedContainerColor = CineCard,
                cursorColor = CineAccent
            ),
            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp)
        )

        TabRow(
            selectedTabIndex = tab.ordinal,
            containerColor = Color.Transparent,
            contentColor = CineTextPrimary,
            indicator = { positions ->
                TabRowDefaults.SecondaryIndicator(Modifier.tabIndicatorOffset(positions[tab.ordinal]), color = CineAccent)
            }
        ) {
            SearchTab.entries.forEach { t ->
                Tab(selected = t == tab, onClick = { viewModel.setTab(t) }, text = { Text(t.label) })
            }
        }

        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(bottom = 24.dp, top = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(0.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            if (query.isBlank() && tab != SearchTab.PEOPLE && !showFilters && history.isEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) { SectionHeader("Popular right now") }
            }
            if (showFilters && tab != SearchTab.PEOPLE) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    FilterPanel(filters = filters, providers = providers, onChange = viewModel::setFilters,
                        showType = tab == SearchTab.ALL)
                }
            }
            if (query.isBlank() && history.isNotEmpty()) {
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Text("Recent searches", style = MaterialTheme.typography.titleMedium, color = CineTextPrimary,
                        modifier = Modifier.padding(start = 20.dp, top = 8.dp))
                }
                history.forEach { past ->
                    item(span = { GridItemSpan(maxLineSpan) }, key = "h_$past") {
                        Row(
                            Modifier.fillMaxWidth().clickable { viewModel.setQuery(past) }.padding(horizontal = 20.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Rounded.History, contentDescription = null, tint = CineTextSecondary)
                            Spacer(Modifier.width(12.dp))
                            Text(past, color = CineTextPrimary, modifier = Modifier.weight(1f))
                            IconButton(onClick = { viewModel.removeHistory(past) }) {
                                Icon(Icons.Rounded.Close, contentDescription = "Remove $past", tint = CineTextSecondary)
                            }
                        }
                    }
                }
            }
            if (tab == SearchTab.PEOPLE) {
                if (query.isBlank()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("Type a name to find actors and directors.", color = CineTextSecondary, modifier = Modifier.padding(20.dp))
                    }
                } else if (people.query != query.trim()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("Searching…", color = CineTextSecondary, modifier = Modifier.padding(20.dp))
                    }
                } else if (people.failed) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        com.reelhome.app.designsystem.components.ErrorState(
                            message = "Couldn’t load people. Check your connection and try again.",
                            onRetry = viewModel::retryPeople
                        )
                    }
                } else if (people.items.isEmpty()) {
                    item(span = { GridItemSpan(maxLineSpan) }) {
                        Text("No people match \"$query\".", color = CineTextSecondary, modifier = Modifier.padding(20.dp))
                    }
                }
                if (people.query == query.trim()) people.items.forEach { person ->
                    item(key = "p_${person.id}") {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            modifier = Modifier.clickable { viewModel.setTab(SearchTab.ALL); viewModel.setQuery(person.name) }
                        ) {
                            PersonAvatar(person, size = 82.dp)
                            Spacer(Modifier.height(7.dp))
                            Text(person.name, style = MaterialTheme.typography.labelLarge, color = CineTextPrimary, maxLines = 2)
                            if (person.knownFor.isNotBlank()) {
                                Text(person.knownFor, style = MaterialTheme.typography.labelMedium, color = CineTextSecondary, maxLines = 1)
                            }
                        }
                    }
                }
            } else {
                val showAd = query.isNotBlank() && adsAllowed && policy.enabled && policy.searchEnabled
                pagedTitles(items, open, searchAdAfter = if (showAd) policy.searchAfterRows * 3 else null, emptyText = if (query.isBlank()) "Popular right now will appear here." else "No results for \"$query\".")
            }
        }
    }
}
